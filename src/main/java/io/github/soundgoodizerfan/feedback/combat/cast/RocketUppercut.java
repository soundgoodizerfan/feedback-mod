// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.grab.GrabTuning;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryTuning;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.combat.state.CombatTicker;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Rocket Uppercut, held: an {@link Uppercut}, and once it lands the suit's lifting thrusters carry the body and the fighter up for as long as
 * the key is down, slower the heavier the pair. Nothing forgives the fighter the fall. Too heavy a pair, or a key let go before the blow lands,
 * leaves a plain Uppercut.
 */
final class RocketUppercut {

    /** Ticks the hold waits on a blow that never comes. */
    private static final int WAIT_TICKS = 20;

    private RocketUppercut() {
    }

    static final Casts.Hold HOLD = new Casts.Hold(0f, RocketUppercut::tick, RocketUppercut::letGo);

    /** One fighter's climb: no body until the blow lands. */
    private static final class Climb {
        LivingEntity body;
        double startY;
        int waited, ticks;
    }

    private static final Map<UUID, Climb> CLIMBS = new HashMap<>();

    static boolean act(ServerPlayer p) {
        if (!SuitServer.live(p))
            return Casts.refuse(p, "rocket_uppercut_power");
        if (!SuitServer.burns(p))
            return Casts.refuse(p, "rocket_uppercut_fuel");
        Climb c = new Climb();
        CLIMBS.put(p.getUUID(), c);
        Consumer<LivingEntity> plain = Uppercut.rising(p);
        Uppercut.strike(p, t -> {
            if (CLIMBS.get(p.getUUID()) != c) {
                plain.accept(t); // the key is up
                return;
            }
            c.body = t;
            c.startY = p.getY();
            String why = step(p, c);
            if (why != null) {
                CLIMBS.remove(p.getUUID());
                Feedback.LOGGER.info("[rocket] {} stays down under {}: {}", p.getScoreboardName(), t.getScoreboardName(), why);
                plain.accept(t);
                return;
            }
            credit(p, t);
        }, () -> CLIMBS.remove(p.getUUID(), c));
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Climb c = CLIMBS.get(p.getUUID());
        if (c == null)
            return false;
        if (c.body == null) {
            if (++c.waited <= WAIT_TICKS)
                return true;
            CLIMBS.remove(p.getUUID());
            return false;
        }
        String why = step(p, c);
        if (why == null)
            return true;
        end(p, why);
        return false;
    }

    private static void letGo(ServerPlayer p) {
        end(p, !p.isAlive() ? "death" : p.hasDisconnected() ? "logout" : "let go or interrupted");
    }

    /** Another cast of {@code p}'s has happened: the climb gives both bodies up to it. */
    static void giveWay(ServerPlayer p, String cast) {
        Climb c = CLIMBS.get(p.getUUID());
        if (c != null && c.body != null)
            end(p, "into " + cast);
    }

    /** Ends {@code p}'s climb, if one is on: the body falls on their account. */
    private static void end(ServerPlayer p, String why) {
        Climb c = CLIMBS.remove(p.getUUID());
        if (c == null || c.body == null)
            return;
        if (c.body.isAlive()) {
            credit(p, c.body);
            if (c.body instanceof Player)
                Grabbing.markLetGo(c.body);
            CombatTicker.steady(c.body);
        }
        Feedback.LOGGER.info("[rocket] {} climb over after {} t, {} blocks up: {}", p.getScoreboardName(), c.ticks,
                String.format("%.1f", p.getY() - c.startY), why);
    }

    private static void credit(ServerPlayer p, LivingEntity t) {
        t.setLastHurtByPlayer(p);
        t.setLastHurtByMob(p);
    }

    /** Whether something is just over {@code e}'s head. A player's own collision flags are the client's to know, so the room is asked for. */
    private static boolean roofed(Entity e) {
        return !e.level().noCollision(e, e.getBoundingBox().move(0, 0.1, 0));
    }

    private static float mass(LivingEntity e) {
        return BodyMass.of(e) + BodyMass.worn(e);
    }

    /** One tick of climbing. @return why it cannot go on, or null. */
    private static String step(ServerPlayer p, Climb c) {
        LivingEntity t = c.body;
        if (!p.isAlive() || p.isSpectator())
            return "death";
        if (CombatState.of(p).phase() == CombatPhase.STAGGER)
            return "staggered";
        if (p.isPassenger())
            return "riding";
        if (p.isInWater() || p.isInLava())
            return "in fluid";
        if (!t.isAlive() || t.isRemoved() || t.level() != p.level())
            return "body dead or gone";
        if (Unmoved.on(t))
            return "body unmoved";
        if (t instanceof Player && c.ticks == 0 && Grabbing.justLetGo(t))
            return "player let go lately";
        if (t instanceof Player && c.ticks >= GrabTuning.PLAYER_TICKS)
            return "player slipped free";
        Vec3 ahead = Vec3.directionFromRotation(0f, p.getYRot()).scale((p.getBbWidth() + t.getBbWidth()) / 2);
        Vec3 pull = p.position().add(ahead).add(0, HeavyTuning.ROCKET_ABOVE, 0).subtract(t.position());
        if (pull.length() > HeavyTuning.ROCKET_BREAK)
            return "body too far";
        if (roofed(p) || roofed(t))
            return "ceiling";
        if (!SuitServer.live(p))
            return "no charge or cut out";
        float lift = SuitServer.lift(p);
        if (lift <= 0f)
            return "nothing to burn";
        float own = mass(p), theirs = mass(t);
        double speed = HeavyTuning.ROCKET_SPEED * lift * HeavyTuning.ROCKET_PAIR.value() / (own + theirs);
        if (speed < HeavyTuning.ROCKET_LEAST)
            return "too heavy";
        if (!Stamina.spend(p, HeavyTuning.ROCKET_DRAIN))
            return "no stamina";

        // the fighter: straight up, leaning the way they look
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * HeavyTuning.ROCKET_STEER, speed, look.z * HeavyTuning.ROCKET_STEER);
        p.hurtMarked = true;
        p.resetFallDistance();
        // the body: by velocity, so walls still stop it
        t.setDeltaMovement(pull.length() > HeavyTuning.ROCKET_PULL ? pull.normalize().scale(HeavyTuning.ROCKET_PULL) : pull);
        t.hurtMarked = true;
        t.resetFallDistance();
        CombatTicker.hold(t, 3, ParryTuning.STAGGER_SLOW);
        FightStates.put(p, FightState.AIRBORNE, FightStates.DEFAULT_TICKS, p);
        FightStates.put(t, FightState.AIRBORNE, FightStates.DEFAULT_TICKS, p);

        if (c.ticks == 0)
            Feedback.LOGGER.info("[rocket] {} lifts {}: lift {}, masses {} and {}, speed {}", p.getScoreboardName(), t.getScoreboardName(),
                    lift, own, theirs, speed);
        if (c.ticks % 10 == 0) {
            CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.2, 0), CastFx.EMBER, 0.16f, 12);
            CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 0.6f, 0.6f);
        }
        c.ticks++;
        return null;
    }
}

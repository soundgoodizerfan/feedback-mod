// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.Allies;
import io.github.soundgoodizerfan.feedback.combat.grab.Grabbing;
import io.github.soundgoodizerfan.feedback.combat.skill.SkillKey;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Afterburner, held: a {@link Barge} on the suit's thrusters that goes on until a wall. The body in the fighter's hands comes along, or the
 * first one met that they can lift; a heavier one is struck as Barge strikes, and ends it. The wall hurts the carried body by the speed.
 */
final class Afterburner {

    private Afterburner() {
    }

    static final Casts.Hold HOLD = new Casts.Hold(DefenceTuning.AFTER_DRAIN, Afterburner::tick, p -> end(p, "let go or interrupted"));

    /** One charge: which way, whom it carries, whether it took them itself, and who has been knocked aside. */
    private static final class Charge {
        Vec3 way;
        LivingEntity body;
        boolean took;
        int ticks;
        double speed;
        final Set<UUID> met = new HashSet<>();
    }

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();

    static boolean act(ServerPlayer p) {
        if (!Exhaust.carries(p, SkillKey.AFTERBURNER))
            return false;
        Charge c = new Charge();
        c.way = Vec3.directionFromRotation(0f, p.getYRot());
        c.body = Grabbing.held(p);
        CHARGES.put(p.getUUID(), c);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 0.5f);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Charge c = CHARGES.get(p.getUUID());
        if (c == null)
            return false;
        String why = step(p, c);
        if (why == null)
            return true;
        end(p, why);
        return false;
    }

    /** One tick of the charge. @return why it is over, or null. */
    private static String step(ServerPlayer p, Charge c) {
        if (Exhaust.broken(p))
            return "broken off";
        if (c.body == null)
            c.body = Grabbing.held(p); // grabbed on the way
        if (c.body != null && Grabbing.held(p) != c.body)
            return "body slipped free";
        if (c.ticks > 1 && (p.horizontalCollision || walled(p, c.way) || c.body != null && walled(c.body, c.way))) {
            wall(p, c);
            return "wall";
        }
        float lift = SuitServer.lift(p);
        if (lift <= 0f)
            return "no thrust";
        float mass = BodyMass.of(p) + BodyMass.worn(p) + (c.body == null ? 0f : BodyMass.of(c.body) + BodyMass.worn(c.body));
        double top = Math.min(DefenceTuning.AFTER_TOP, DefenceTuning.AFTER_SPEED * lift * DefenceTuning.THRUST_BODY.value() / mass);
        c.speed = Math.min(top, c.speed + DefenceTuning.AFTER_GAIN);

        Vec3 look = Vec3.directionFromRotation(0f, p.getYRot());
        c.way = c.way.scale(1 - DefenceTuning.AFTER_TURN).add(look.scale(DefenceTuning.AFTER_TURN)).normalize();
        // Off an edge the thrust nearly holds the height.
        p.setDeltaMovement(c.way.x * c.speed, p.onGround() ? 0 : -DefenceTuning.AFTER_SINK, c.way.z * c.speed);
        p.hurtMarked = true;
        p.resetFallDistance();
        if (c.body != null)
            carry(p, c);
        String met = meet(p, c);
        if (met != null)
            return met;
        if (c.ticks++ % 10 == 0) {
            CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.8, 0), CastFx.EMBER, 0.2f, 12);
            CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 0.6f, 0.6f);
        }
        return null;
    }

    private static void carry(ServerPlayer p, Charge c) {
        Barge.ram(p);
        Grabbing.keep(p);
        Vec3 to = p.position().add(c.way.scale(1.2)).subtract(c.body.position());
        c.body.setDeltaMovement(c.way.x * c.speed + to.x * 0.5, to.y * 0.5, c.way.z * c.speed + to.z * 0.5);
        c.body.hurtMarked = true;
        c.body.resetFallDistance();
    }

    /** Takes the first body met along, or strikes it. @return why the charge ends on it, or null. */
    private static String meet(ServerPlayer p, Charge c) {
        Vec3 front = p.position().add(c.way.scale(c.body == null ? 1 : 2)).add(0, 0.9, 0);
        for (LivingEntity e : Casts.near(p, front, Barge.REACH)) {
            if (e == c.body || !c.met.add(e.getUUID()))
                continue;
            if (c.body != null) {
                Barge.strike(p, e, c.body, c.way);
                continue;
            }
            if (e instanceof ServerPlayer catcher && Catching.take(catcher, p, c.way.scale(c.speed)))
                return "caught";
            if (Unmoved.on(e) || Grabbing.justLetGo(e) || !Grabbing.canLift(p, e)) {
                Barge.strike(p, e, null, c.way);
                return "met somebody too heavy or fast on their feet";
            }
            if (e.distanceTo(p) > DefenceTuning.AFTER_ARMS) {
                c.met.remove(e.getUUID()); // not in arm's reach yet
                continue;
            }
            Grabbing.hold(p, e, SkillKey.AFTERBURNER);
            c.body = e;
            c.took = true;
            CastFx.sound(p.serverLevel(), e.position(), FSounds.CAST_PUNCH.get(), 0.8f, 0.8f);
        }
        return null;
    }

    /** Whether a wall, and not a step or a slab, is right in front of {@code e}. */
    private static boolean walled(LivingEntity e, Vec3 way) {
        AABB b = e.getBoundingBox();
        double low = Math.min(DefenceTuning.AFTER_STEP, b.getYsize() / 2);
        AABB ahead = new AABB(b.minX, b.minY + low, b.minZ, b.maxX, b.maxY - 0.05, b.maxZ).move(way.scale(0.4));
        return !e.level().noBlockCollision(e, ahead);
    }

    private static void wall(ServerPlayer p, Charge c) {
        p.setDeltaMovement(0, 0, 0);
        p.hurtMarked = true;
        LivingEntity t = c.body;
        Vec3 at = (t == null ? p : t).getBoundingBox().getCenter();
        CastFx.pulse(p.serverLevel(), at, c.way, CastFx.EMBER, 2f, 9);
        CastFx.debris(p.serverLevel(), at, 14, 0.6);
        CastFx.sound(p.serverLevel(), at, FSounds.CAST_PUNCH.get(), 1f, 0.5f);
        if (t == null)
            return;
        t.setDeltaMovement(0, 0, 0);
        t.hurtMarked = true;
        if (Allies.of(p, t) || t instanceof Player other && !p.canHarmPlayer(other))
            return; // carried, not rammed
        Casts.stagger(p, t, new Work((BodyMass.of(p) + BodyMass.worn(p)) * FTuning.GRAVITY_BLOCKS_PER_S2));
        Casts.ownWeight(p, t, (float) (c.speed * DefenceTuning.AFTER_WALL));
    }

    private static void end(ServerPlayer p, String why) {
        Charge c = CHARGES.remove(p.getUUID());
        if (c == null)
            return;
        // Whom the charge took it lets go; whom the fighter held before it they still hold, but at a wall.
        if (c.body != null && Grabbing.held(p) == c.body && (c.took || why.equals("wall")))
            Grabbing.drop(p);
        Feedback.LOGGER.debug("[afterburner] {} over after {} t at {}: {}", p.getScoreboardName(), c.ticks, c.speed, why);
    }
}

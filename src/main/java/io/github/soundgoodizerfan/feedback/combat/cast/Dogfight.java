// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.DamageResolver;
import io.github.soundgoodizerfan.feedback.combat.state.FightState;
import io.github.soundgoodizerfan.feedback.combat.state.FightStates;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.registry.FSounds;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Dogfight: a Chase into the air. The thrusters carry you to the body and hang you beside it while your blows keep landing, and it stays up. */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Dogfight {

    private static final class Fight {
        final LivingEntity body;
        final long since;
        /** The tick of the last blow that landed on it (or of the flight there), whether one has, and ticks it has been held up. */
        long blow;
        boolean struck;
        int held;

        Fight(LivingEntity body, long now) {
            this.body = body;
            since = blow = now;
        }
    }

    private static final Transient<Fight> FIGHTS = Transient.create(FightTuning.DOGFIGHT_TICKS * 2);

    private Dogfight() {
    }

    static boolean act(ServerPlayer p) {
        LivingEntity t = Casts.ahead(p, FightTuning.DOGFIGHT_REACH, 0.8);
        if (t == null || !p.hasLineOfSight(t) || t.onGround() && t.getY() < p.getY() + FightTuning.DOGFIGHT_ABOVE)
            return Casts.refuse(p, "dogfight");
        if (!SuitServer.live(p) || !SuitServer.burns(p))
            return Casts.refuse(p, "thrust");
        Fight f = new Fight(t, p.level().getGameTime());
        FIGHTS.put(p.getUUID(), f);
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 1f, 1.2f);
        Feedback.LOGGER.info("[dogfight] {} goes up after {}", p.getScoreboardName(), t.getScoreboardName());
        run(p, f);
        return true;
    }

    private static void run(ServerPlayer p, Fight f) {
        if (FIGHTS.get(p.getUUID()) != f)
            return;
        LivingEntity t = f.body;
        long now = p.level().getGameTime();
        if (p.isRemoved() || p.isPassenger() || !t.isAlive() || t.level() != p.level() || t.distanceTo(p) > FightTuning.DOGFIGHT_REACH * 1.5
                || now - f.since >= Casts.span(p, FightTuning.DOGFIGHT_TICKS) || now - f.blow > FightTuning.DOGFIGHT_BEAT
                || SuitServer.lift(p) <= 0f) {
            FIGHTS.remove(p.getUUID());
            return;
        }
        Vec3 gap = t.position().subtract(p.position());
        Vec3 flat = gap.multiply(1, 0, 1).normalize();
        Vec3 spot = t.position().subtract(flat.scale(FightTuning.DOGFIGHT_BESIDE));
        Vec3 way = spot.subtract(p.position());
        p.setDeltaMovement(way.length() > FightTuning.DOGFIGHT_SPEED ? way.normalize().scale(FightTuning.DOGFIGHT_SPEED) : way.scale(0.5));
        p.hurtMarked = true;
        p.fallDistance = 0f;
        Combo.breathe(p);
        // the time between blows starts when you get there
        if (!f.struck && way.length() > 1.5)
            f.blow = now;
        if (f.struck && (!(t instanceof Player) || f.held++ < FightTuning.DOGFIGHT_PLAYER)) {
            Vec3 v = t.getDeltaMovement();
            Casts.fling(t, v.x * 0.5, 0.06, v.z * 0.5);
            t.resetFallDistance();
        }
        CastFx.trail(p.serverLevel(), p, new Vec3(0, 0.2, 0), CastFx.EMBER, 0.12f, 4);
        Casts.later(p, 1, () -> run(p, f));
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (FIGHTS.size() == 0 || event.getNewDamage() <= 0f || DamageResolver.bullet()
                || !(event.getSource().getEntity() instanceof ServerPlayer p) || event.getSource().getDirectEntity() != p
                || !event.getSource().is(DamageTypes.PLAYER_ATTACK))
            return;
        Fight f = FIGHTS.get(p.getUUID());
        if (f != null && f.body == event.getEntity()) {
            f.blow = p.level().getGameTime();
            f.struck = true;
            FightStates.put(f.body, FightState.AIRBORNE, FightStates.DEFAULT_TICKS, p);
        }
    }
}

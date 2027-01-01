// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.tether.BodyMass;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.Transient;
import io.github.soundgoodizerfan.feedback.core.unit.Work;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/**
 * Pogo, held: every landing throws you up again. The beat is letting sneak go within a few ticks of the landing, which the server is told of
 * itself (a jump key it only sees as the jump, and a held one would jump on every landing). On the beat the bounce grows; a miss shrinks it, and
 * a second miss running ends it.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Pogo {

    static final Casts.Hold HOLD = new Casts.Hold(FightTuning.POGO_DRAIN, Pogo::tick, Pogo::letGo);

    private static final class Bounce {
        final Level level;
        /** Steps of height the beat has built, and whether the last landing missed it. */
        int height;
        boolean missed, air, sneaking;
        /** The tick of a landing not yet answered, and of the last time sneak was let go; -1 for none. */
        long landed = -1, released = -1;
        /** The highest point since the last throw. */
        double top;

        Bounce(ServerPlayer p) {
            level = p.level();
            sneaking = p.isShiftKeyDown();
            top = p.getY();
        }
    }

    private static final Transient<Bounce> UP = Transient.create();

    private Pogo() {
    }

    static boolean act(ServerPlayer p) {
        if (p.isPassenger() || p.isInWater())
            return Casts.refuse(p, "pogo");
        Bounce b = new Bounce(p);
        UP.put(p.getUUID(), b);
        if (p.onGround())
            bounce(p, b);
        else
            b.air = true;
        Feedback.LOGGER.info("[pogo] {} starts", p.getScoreboardName());
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        Bounce b = UP.get(p.getUUID());
        if (b == null || b.level != p.level() || !p.isAlive() || p.isPassenger() || p.isInWater() || p.isInLava() || p.isSpectator()
                || !Features.has(p, "spring_legs")) {
            letGo(p);
            return false;
        }
        long now = p.level().getGameTime();
        p.fallDistance = 0f;
        boolean sneak = p.isShiftKeyDown();
        if (b.sneaking && !sneak)
            b.released = now;
        b.sneaking = sneak;
        if (!p.onGround()) {
            b.air = true;
            b.landed = -1; // jumped or walked off before the beat was judged
            b.top = Math.max(b.top, p.getY());
            return true;
        }
        if (b.air) {
            b.air = false;
            b.landed = now;
            knock(p, Math.max(0.5, b.top - p.getY()));
        }
        if (b.landed < 0)
            return true;
        if (b.released >= 0 && now - b.released <= FightTuning.POGO_BEAT) {
            b.height = Math.min(FightTuning.POGO_MOST, b.height + 1);
            b.missed = false;
            b.released = -1;
            CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_LOCK.get(), 0.8f, 1f + 0.15f * b.height);
            bounce(p, b);
        } else if (now - b.landed >= FightTuning.POGO_BEAT) {
            if (b.missed) {
                letGo(p);
                return false;
            }
            b.missed = true;
            b.height = Math.max(-1, b.height - 1);
            bounce(p, b);
        }
        return true;
    }

    private static void bounce(ServerPlayer p, Bounce b) {
        Vec3 v = p.getKnownMovement();
        p.setDeltaMovement(v.x, FightTuning.POGO_UP + b.height * FightTuning.POGO_STEP, v.z);
        p.hurtMarked = true;
        b.landed = -1;
        b.top = p.getY();
        CastFx.sound(p.serverLevel(), p.position(), FSounds.CAST_WHOOSH.get(), 0.7f, 1.1f + 0.1f * b.height);
    }

    /** A landing shakes those close by, by the mass that came down and how far. */
    private static void knock(ServerPlayer p, double fall) {
        float work = (float) ((BodyMass.of(p) + BodyMass.worn(p)) * FTuning.GRAVITY_BLOCKS_PER_S2 * fall);
        for (LivingEntity e : Casts.near(p, p.position(), FightTuning.POGO_REACH)) {
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            Casts.push(e, away.x * FightTuning.POGO_KNOCK, 0.25, away.z * FightTuning.POGO_KNOCK);
            Casts.stagger(p, e, new Work(work));
        }
        CastFx.pulse(p.serverLevel(), p.position().add(0, 0.1, 0), Vec3.ZERO, CastFx.STEEL, 2f, 7);
        CastFx.debris(p.serverLevel(), p.position().add(0, 0.1, 0), 12, 0.4);
    }

    private static void letGo(ServerPlayer p) {
        if (UP.get(p.getUUID()) == null)
            return;
        UP.remove(p.getUUID());
        p.fallDistance = 0f;
        Feedback.LOGGER.info("[pogo] {} stops", p.getScoreboardName());
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (UP.size() > 0 && event.getEntity() instanceof ServerPlayer p && UP.get(p.getUUID()) != null)
            event.setCanceled(true);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import io.github.soundgoodizerfan.feedback.registry.FSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Vanish: true invisibility, held. It holds only while you stand still or walk crouched and the light is low; striking or moving faster breaks it.
 * In the world it is an uncanny stillness, a stealthiness indistinguishable from invisibility in the dark, never magic.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
final class Vanish {

    private Vanish() {
    }

    static final Casts.Hold HOLD = new Casts.Hold(CastTuning.VANISH_DRAIN, Vanish::tick, Vanish::stop);

    private static final Set<UUID> ACTIVE = new HashSet<>();
    private static final io.github.soundgoodizerfan.feedback.core.Transient<Vec3> LAST = io.github.soundgoodizerfan.feedback.core.Transient.create();

    /** Whether {@code p} is dark enough and still (or crouch-walking) to be unseen. */
    private static boolean hidden(ServerPlayer p) {
        Vec3 last = LAST.get(p.getUUID());
        LAST.put(p.getUUID(), p.position());
        double moved = last == null ? 0 : p.position().subtract(last).multiply(1, 0, 1).lengthSqr();
        boolean slow = moved <= CastTuning.VANISH_STILL
                || p.isCrouching() && moved <= CastTuning.VANISH_CROUCH_WALK;
        return slow && !p.isSprinting() && p.level().getMaxLocalRawBrightness(p.blockPosition()) <= CastTuning.VANISH_DARK;
    }

    /** Vanish: starts the hold if you are still and in the dark. */
    static boolean act(ServerPlayer p) {
        LAST.remove(p.getUUID());
        if (!hidden(p) || p.isPassenger())
            return false;
        ACTIVE.add(p.getUUID());
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false));
        Vec3 c = p.position().add(0, 1, 0);
        CastFx.pulse(p.serverLevel(), c, Vec3.ZERO, CastFx.SHADOW, 1.2f, 8);
        CastFx.column(p.serverLevel(), p.position(), CastFx.SHADOW, 2f, 10);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_VEIL.get(), 0.7f, 1.2f);
        return true;
    }

    private static boolean tick(ServerPlayer p) {
        if (!ACTIVE.contains(p.getUUID()))
            return false;
        if (!hidden(p) || p.isPassenger()) {
            stop(p);
            return false;
        }
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 10, 0, false, false));
        return true;
    }

    private static void stop(ServerPlayer p) {
        if (ACTIVE.remove(p.getUUID()))
            p.removeEffect(MobEffects.INVISIBILITY);
        LAST.remove(p.getUUID());
    }

    /** A blow landed gives you away at once, unless it is a Quiet kill. */
    @SubscribeEvent
    public static void onStrike(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && event.getSource().getDirectEntity() == p
                && ACTIVE.contains(p.getUUID()) && !Finishers.quiet) {
            stop(p);
            Vec3 c = p.position().add(0, 1, 0);
            CastFx.shards(p.serverLevel(), c, CastFx.SHADOW, 1.2f, 6);
            CastFx.sound(p.serverLevel(), c, FSounds.CAST_VEIL.get(), 0.7f, 0.8f);
        }
    }
}

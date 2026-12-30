// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Shake It Off (cast): fire, frost, poison, slowness ({@code #feedback:shaken_off}) and whatever holds your legs go at once. */
final class ShakeItOff {

    /** The effects it throws off. */
    private static final TagKey<MobEffect> SHAKEN = TagKey.create(Registries.MOB_EFFECT, Feedback.id("shaken_off"));

    private ShakeItOff() {
    }

    static boolean act(ServerPlayer p) {
        boolean any = p.getRemainingFireTicks() > 0 || p.getTicksFrozen() > 0;
        any |= Hobble.shake(p);
        for (MobEffectInstance i : List.copyOf(p.getActiveEffects()))
            if (i.getEffect().is(SHAKEN))
                any |= p.removeEffect(i.getEffect());
        if (!any)
            return Casts.refuse(p, "shake_it_off");
        p.clearFire();
        p.setTicksFrozen(0);
        Vec3 c = p.getBoundingBox().getCenter();
        CastFx.shards(p.serverLevel(), c, 0xFFFFFF, 1.6f, 8);
        CastFx.pulse(p.serverLevel(), c, Vec3.ZERO, CastFx.STEEL, 1.4f, 8);
        CastFx.sound(p.serverLevel(), c, FSounds.CAST_WHOOSH.get(), 1f, 0.9f);
        return true;
    }
}

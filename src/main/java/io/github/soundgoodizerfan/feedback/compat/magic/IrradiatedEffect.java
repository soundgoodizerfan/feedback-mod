// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** A spell's radiation on a body that keeps no running dose: green motes and a slow wasting for as long as it lasts. */
public final class IrradiatedEffect extends MobEffect {

    public IrradiatedEffect() {
        super(MobEffectCategory.HARMFUL, 0x7CFF4A);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % MagicTuning.SICK_BEAT == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(new Vector3f(0.45f, 1f, 0.3f), 1f), entity.getX(), entity.getY(0.5), entity.getZ(),
                    10, 0.3, 0.5, 0.3, 0);
            entity.hurt(entity.damageSources().magic(), 1f + amplifier);
        }
        return true;
    }
}

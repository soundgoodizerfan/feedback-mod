// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import com.mojang.serialization.MapCodec;

import net.neoforged.neoforge.common.conditions.ICondition;

/** The load condition {@code feedback:energy_mod}: some other mod uses Forge Energy ({@link Interop#energyModPresent}). */
public record EnergyModCondition() implements ICondition {

    public static final MapCodec<EnergyModCondition> CODEC = MapCodec.unit(new EnergyModCondition());

    @Override
    public boolean test(IContext context) {
        return Interop.energyModPresent();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.aether;

import io.github.soundgoodizerfan.feedback.compat.ForeignHeat;
import io.github.soundgoodizerfan.feedback.compat.ForeignHeatTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * An Aether icestone block holds a cold below the room for ever. It is a {@link HeatSource} at {@link ForeignHeatTuning#ICESTONE_TU}, the cold
 * {@link HeatSource#coldAt} reads beside it; the freezing it does is gated on that cold in {@link FreezingGateMixin}.
 *
 * <p>Taken from the Aether: the {@code IcestoneBlockEntity} class name. Rejected: freezing whatever the block's own recipes name, at any
 * temperature.
 */
@Pseudo
@Mixin(targets = "com.aetherteam.aether.blockentity.IcestoneBlockEntity", remap = false)
public abstract class IcestoneColdMixin implements HeatSource {

    @Override
    public Tu getFireTu() {
        ForeignHeat.took("Aether icestone");
        return ForeignHeatTuning.ICESTONE_TU;
    }
}

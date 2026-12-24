// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import io.github.soundgoodizerfan.feedback.core.hazard.Radiation;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Turns the radiation falling on its block into Source. The dose is the one a Geiger counter reads there, so nearness, walls and lead
 * decide the output, and there is no switch but shielding. Shortcut: the dose is read once every {@link #LOOK} ticks.
 */
final class RadiantSourcelinkBlockEntity extends CrystalSourcelinkBlockEntity {

    /** Source a tick for each Ru through a whole crystal. */
    private static final float SOURCE_PER_RU = 0.02f;
    private static final int LOOK = 40;

    private float dose;

    RadiantSourcelinkBlockEntity(BlockPos pos, BlockState state) {
        super(Sourcelinks.RADIANT_ENTITY.get(), pos, state);
    }

    @Override
    void drive() {
        if (crystal().isEmpty())
            return;
        if ((level.getGameTime() + worldPosition.asLong()) % LOOK == 0) {
            dose = Radiation.rateAt(level, worldPosition, MaterialTable.get().materials());
            show(dose > 0f && share() > 0f);
        }
        give(Math.min(MOST, SOURCE_PER_RU * dose * share()));
    }
}

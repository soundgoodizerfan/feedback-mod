// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.source;

import io.github.soundgoodizerfan.feedback.compat.ars.SourceAccess;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Burns Source drawn from the Ars Nouveau store beside it (a Source Jar, a relay, a Sourcelink's own buffer) and gives the heat to the vessel
 * on the face it points at: a {@link HeatSource} at {@link SourceTuning#HEARTH_TU}. It takes Source only while that vessel is below the flame, one
 * {@link SourceTuning#HEARTH_SOURCE_PER_BURN} draw at a time, so a vessel already at heat costs nothing and an empty jar simply lets it go out. It
 * moves no Source into rotation or electricity, and it never wears: a flame fed by a jar is only as steady as the jar. Shortcut: no catch-up
 * across unloaded time.
 */
public class SourceHearthBlockEntity extends BlockEntity implements HeatSource {

    private int burning;

    public SourceHearthBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SOURCE_HEARTH.get(), pos, state);
    }

    public boolean lit() {
        return burning > 0;
    }

    public void tickServer() {
        if (level == null)
            return;
        boolean was = burning > 0;
        if (burning <= 0 && wantsHeat()) {
            Object store = SourceAccess.around(level, worldPosition);
            if (store != null && SourceAccess.draw(store, SourceTuning.HEARTH_SOURCE_PER_BURN) >= SourceTuning.HEARTH_SOURCE_PER_BURN) {
                burning = SourceTuning.HEARTH_BURN_TICKS;
                setChanged();
            }
        }
        if (burning > 0) {
            burning--;
            HeatSource.radiate(this);
        }
        if (was != (burning > 0) && getBlockState().hasProperty(BlockStateProperties.LIT))
            level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.LIT, burning > 0), 3);
    }

    /** Whether the thing on the heated face is a body still under the flame. */
    private boolean wantsHeat() {
        return io.github.soundgoodizerfan.feedback.core.thermal.ThermalPorts.of(level.getBlockEntity(worldPosition.relative(heatFacing()))) instanceof io.github.soundgoodizerfan.feedback.core.thermal.ThermalPort body
                && body.getTemperature().value() < SourceTuning.HEARTH_TU.value() - SourceTuning.HEARTH_MARGIN_TU;
    }

    @Override
    public Tu getFireTu() {
        return burning > 0 ? SourceTuning.HEARTH_TU : AmbientTable.at(level, worldPosition);
    }

    @Override
    public Direction heatFacing() {
        return HeatSource.facingOf(getBlockState());
    }

    /** A Source flame is a clean jet: it reaches every side of the face it points at, as a star or an arc does. */
    @Override
    public float sideShare() {
        return 1f;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Burning", burning);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        burning = tag.getInt("Burning");
    }
}

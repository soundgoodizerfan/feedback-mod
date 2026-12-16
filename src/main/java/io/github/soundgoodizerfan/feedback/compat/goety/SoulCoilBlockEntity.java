// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.FireSpan;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A heating element that burns souls: every {@link GoetyTuning#SOUL_COIL_BEAT} ticks it draws {@link GoetyTuning#SOUL_COIL_DRAW}
 * souls from the Goety Cursed Cage directly below and, for as long as a draw has been paid, burns at {@link GoetyTuning#SOUL_COIL_TU}
 * above (a vessel, or a Witch's Cauldron, which asks {@link #lit}). No rotation, no electricity: heat only. How it stops: the cage runs
 * dry, the totem is taken out, or (for a linked Arca) its owner is away. Draws through Goety's own cage call, so no robe discounts it.
 * Not a machine that wears: running it dry only stops it.
 */
public class SoulCoilBlockEntity extends BlockEntity implements HeatSource {

    private long litUntil;

    public SoulCoilBlockEntity(BlockPos pos, BlockState state) {
        super(GoetyRegistry.SOUL_COIL_BE.get(), pos, state);
    }

    /** Whether the coil is burning now. */
    public boolean lit() {
        return level != null && level.getGameTime() < litUntil;
    }

    void tickServer() {
        if (level == null)
            return;
        if (level.getGameTime() % GoetyTuning.SOUL_COIL_BEAT == 0L) {
            BlockEntity cage = level.getBlockEntity(worldPosition.below());
            if (GoetyLink.cageSouls(cage) >= GoetyTuning.SOUL_COIL_DRAW) {
                GoetyLink.cageDraw(cage, GoetyTuning.SOUL_COIL_DRAW);
                litUntil = level.getGameTime() + GoetyTuning.SOUL_COIL_LIT_TICKS;
                setChanged();
            }
        }
        HeatSource.radiate(this);
    }

    @Override
    public Tu getFireTu() {
        return lit() ? new Tu(GoetyTuning.SOUL_COIL_TU) : AmbientTable.at(level, worldPosition);
    }

    @Override
    public FireSpan catchUp(long gap) {
        // A coil that was away burned nothing: its cage was away too and nobody drew from it.
        return FireSpan.NONE;
    }

    @Override
    public Direction heatFacing() {
        return Direction.UP;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("LitUntil", litUntil);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        litUntil = tag.getLong("LitUntil");
    }
}

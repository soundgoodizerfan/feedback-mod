// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.port;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where a port stands, in any domain: the world around it, the block it is in, and whether it still stands there. A block entity's
 * own block, or (for a machine hosted in a micro cell, or a cell's rotor) a voxel of the cell, which says so through its own place.
 */
public interface Place {

    @Nullable
    Level level();

    BlockState state();

    /** False once the port is no longer what stands in the world (broken, replaced by a reload, taken out of its cell). */
    boolean live();

    /** A block entity standing in its own block. */
    static Place of(BlockEntity be) {
        return new Place() {
            @Override
            public Level level() {
                return be.getLevel();
            }

            @Override
            public BlockState state() {
                return be.getBlockState();
            }

            @Override
            public boolean live() {
                return be.getLevel() != null && be.getLevel().getBlockEntity(be.getBlockPos()) == be;
            }
        };
    }
}

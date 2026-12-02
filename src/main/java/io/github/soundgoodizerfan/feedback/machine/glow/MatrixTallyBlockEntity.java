// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.glow;

import io.github.soundgoodizerfan.feedback.compat.occultism.OccultismStorage;
import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Listens to an Occultism storage actuator touching it and gives a controller how full its matrix is: channel 0 is the share of item types
 * used (0 to 1), channel 1 the share of the total item capacity used, and channels 2 to 15 switch on as the type share climbs past each
 * fourteenth. Counts only, never which item. Without Occultism, or with no actuator beside it, every channel reads 0. Measurement only.
 */
public class MatrixTallyBlockEntity extends BlockEntity implements DataNode, ChannelSource {

    public MatrixTallyBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.MATRIX_TALLY.get(), pos, state);
    }

    @Override
    public float read(int channel) {
        if (level == null)
            return 0f;
        if (channel <= 0)
            return OccultismStorage.typeShare(level, worldPosition);
        if (channel == 1)
            return OccultismStorage.countShare(level, worldPosition);
        return OccultismStorage.typeShare(level, worldPosition) * 14f >= channel - 1 ? 1f : 0f;
    }

    // --- DataNode -----------------------------------------------------------------------------

    @Override
    public BlockPos getNodePos() {
        return worldPosition;
    }

    @Override
    public Direction getNodeSide() {
        return null;
    }

    @Override
    public Level getNodeLevel() {
        return level;
    }

    @Override
    public BlockEntity getNodeOwner() {
        return this;
    }
}

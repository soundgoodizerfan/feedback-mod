// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.mana;

import io.github.soundgoodizerfan.feedback.compat.botania.BotaniaMana;
import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reads the mana pool touching it and gives a controller its fill: channel 0 is the share of the pool's capacity that is mana (0 to 1),
 * channel 1 is 1 while the pool is full, and channels 2 to 15 switch on as the fill climbs past each fourteenth. Without Botania, or with no
 * pool beside it, every channel reads 0. Measurement only: it draws nothing and controls nothing.
 */
public class ManaGaugeBlockEntity extends BlockEntity implements DataNode, ChannelSource {

    public ManaGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.MANA_GAUGE.get(), pos, state);
    }

    @Override
    public float read(int channel) {
        BlockEntity pool = BotaniaMana.adjacentPool(level, worldPosition);
        if (pool == null)
            return 0f;
        float fill = BotaniaMana.fill(pool);
        if (channel <= 0)
            return fill;
        if (channel == 1)
            return fill >= 0.999f ? 1f : 0f;
        return fill * 14f >= channel - 1 ? 1f : 0f;
    }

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

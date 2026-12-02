// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reads the Cursed Cage it touches and gives a controller its souls: channel 0 is the cage's souls as a share of what its totem holds
 * (0 to 1; against {@link GoetyTuning#GAUGE_FULL_SOULS} when the cage has no ceiling), channel 1 is 1 while any soul is there, and channels
 * 2 to 15 switch on as the share passes each fourteenth. Measurement only: it draws nothing and controls nothing. Without Goety every
 * channel reads 0.
 */
public class SoulGaugeBlockEntity extends BlockEntity implements DataNode, ChannelSource {

    public SoulGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(GoetyRegistry.SOUL_GAUGE_BE.get(), pos, state);
    }

    private float share() {
        if (level == null)
            return 0f;
        for (Direction d : Direction.values()) {
            BlockEntity side = level.getBlockEntity(worldPosition.relative(d));
            if (GoetyLink.isCage(side)) {
                int souls = GoetyLink.cageSouls(side);
                int ceiling = GoetyLink.cageMax(side);
                return Math.min(1f, souls / (float) (ceiling > 0 ? ceiling : GoetyTuning.GAUGE_FULL_SOULS));
            }
        }
        return 0f;
    }

    @Override
    public float read(int channel) {
        float share = share();
        if (channel <= 0)
            return share;
        if (channel == 1)
            return share > 0f ? 1f : 0f;
        return share * 14f >= channel - 1 ? 1f : 0f;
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

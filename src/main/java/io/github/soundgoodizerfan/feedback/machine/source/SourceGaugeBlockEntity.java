// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.source;

import io.github.soundgoodizerfan.feedback.compat.ars.SourceAccess;
import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reads the Source store it touches and gives a controller the fill: channel 0 is the share of its capacity held, in {@link #STEPS} coarse
 * steps (a source gem is a poor probe: the world resolves on truth, the gauge only on what its gem can tell apart), channel 1 is 1 while the
 * store gains, 0 while it loses and 0.5 while it holds still between two samples. Without Ars Nouveau, or with no Source store beside it, every
 * channel reads 0. Measurement only: it never draws Source and controls nothing.
 */
public class SourceGaugeBlockEntity extends BlockEntity implements DataNode, ChannelSource {

    /** Fill resolves to this many equal steps. */
    public static final int STEPS = 8;
    /** Ticks between samples of the store (the trend is the change between two). */
    public static final int SAMPLE_TICKS = 10;

    private float fill;
    private float trend = 0.5f;
    private int last = -1;

    public SourceGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.SOURCE_GAUGE.get(), pos, state);
    }

    public void tickServer() {
        if (level == null || level.getGameTime() % SAMPLE_TICKS != 0)
            return;
        Object store = SourceAccess.around(level, worldPosition);
        if (store == null) {
            fill = 0f;
            trend = 0.5f;
            last = -1;
            return;
        }
        int held = SourceAccess.stored(store);
        int cap = SourceAccess.capacity(store);
        fill = cap <= 0 ? 0f : Math.round(Math.min(1f, (float) held / cap) * STEPS) / (float) STEPS;
        trend = last < 0 || held == last ? 0.5f : held > last ? 1f : 0f;
        last = held;
    }

    @Override
    public float read(int channel) {
        return channel <= 0 ? fill : channel == 1 ? trend : 0f;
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

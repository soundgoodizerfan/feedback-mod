// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.ward;

import io.github.soundgoodizerfan.feedback.compat.irons.IronsCompat;
import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reads the mana pool of the nearest player within {@link #REACH} blocks, by the pool that is real in the mana unification in force
 * ({@code IronsCompat.fill}), and gives a controller: channel 0 the share of the pool that is full (in {@link #STEPS} coarse steps), channel 1 is 1
 * while a caster stands within reach. Server side only (the pool is not on the client). Measurement only: it draws no mana and controls nothing.
 * Without Iron's Spells every channel reads 0.
 */
public class WardGaugeBlockEntity extends BlockEntity implements DataNode, ChannelSource {

    public static final double REACH = 6;
    public static final int STEPS = 10;
    public static final int SAMPLE_TICKS = 10;

    private float fill;
    private boolean present;

    public WardGaugeBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.WARD_GAUGE.get(), pos, state);
    }

    public void tickServer() {
        if (level == null || level.getGameTime() % SAMPLE_TICKS != 0)
            return;
        Player near = level.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, REACH, false);
        present = near != null;
        fill = near == null ? 0f : Math.round(IronsCompat.fill(near) * STEPS) / (float) STEPS;
    }

    @Override
    public float read(int channel) {
        return channel <= 0 ? fill : channel == 1 && present ? 1f : 0f;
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

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.malum;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import io.github.soundgoodizerfan.feedback.control.ChannelSource;
import io.github.soundgoodizerfan.feedback.control.data.DataNode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Channel 0 reads 1 for {@link #PULSE_TICKS} after a soul shatters within {@link #REACH_BLOCKS} (the dying creature's soul was exposed and not
 * yet spent), else 0. It measures one event and controls nothing. {@link MalumCompat} posts the pulse from its death listener.
 */
public class SoulTriggerBlockEntity extends BlockEntity implements DataNode, ChannelSource {

    /** How far from the block a shattering soul is heard, STAND-IN. */
    public static final int REACH_BLOCKS = 16;
    public static final int PULSE_TICKS = 10;

    private static final Set<SoulTriggerBlockEntity> LIVE = Collections.newSetFromMap(new WeakHashMap<>());

    private long until;

    public SoulTriggerBlockEntity(BlockPos pos, BlockState state) {
        super(MalumRegistry.SOUL_TRIGGER_BE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        synchronized (LIVE) {
            LIVE.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        synchronized (LIVE) {
            LIVE.remove(this);
        }
    }

    /** A soul shattered at {@code at}: every trigger of that level in reach pulses. */
    public static void pulse(Level level, BlockPos at) {
        synchronized (LIVE) {
            for (SoulTriggerBlockEntity t : LIVE)
                if (t.level == level && t.worldPosition.distSqr(at) <= REACH_BLOCKS * REACH_BLOCKS)
                    t.until = level.getGameTime() + PULSE_TICKS;
        }
    }

    @Override
    public float read(int channel) {
        return channel == 0 && level != null && level.getGameTime() < until ? 1f : 0f;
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

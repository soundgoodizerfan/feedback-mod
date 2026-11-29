// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.bellows;

import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Only so the hand bellows can be drawn moving. It saves and syncs nothing: the {@code squeezed} block state is the whole memory, and the
 * client notes when it saw the state turn.
 */
public class HandBellowsBlockEntity extends BlockEntity {

    /** Ticks the boards take to come together after a squeeze; the rest of the recovery they spend opening. */
    private static final float CLOSE_TICKS = 3f;

    /** Client only: the game time the bag was seen to be squeezed, or -1 (it arrived already squeezed). */
    private long squeezedAt = -1;

    public HandBellowsBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.HAND_BELLOWS.get(), pos, state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState state) {
        boolean was = getBlockState().getValue(HandBellowsBlock.SQUEEZED);
        super.setBlockState(state);
        if (level != null && !was && state.getValue(HandBellowsBlock.SQUEEZED))
            squeezedAt = level.getGameTime();
    }

    /** How far the bag stands open, 1 full to 0 pressed shut, reaching full again as it is ready for the next squeeze. */
    public float openness(float partialTick) {
        if (!getBlockState().getValue(HandBellowsBlock.SQUEEZED))
            return 1f;
        if (level == null || squeezedAt < 0)
            return 0f;
        float since = level.getGameTime() - squeezedAt + partialTick;
        if (since < CLOSE_TICKS)
            return 1f - since / CLOSE_TICKS;
        return Math.min(1f, (since - CLOSE_TICKS) / (VesselTuning.HAND_BELLOWS_RECOVER_TICKS - CLOSE_TICKS));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.bellows;

import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A bellows worked by hand: right-click squeezes it once, and it blows into whatever touches it
 * exactly as the powered one does ({@link BellowsBlockEntity#blowAround}).
 *
 * <h2>No shaft, so no load to fail</h2>
 * The powered bellows asks 40 Su of a shaft, which a hand crank cannot give. This one asks a
 * person. The bag takes {@link VesselTuning#HAND_BELLOWS_RECOVER_TICKS} to refill, shown by the
 * {@link #SQUEEZED} state, so a player pumping as fast as they can moves half the air a full
 * fire burns. It has no block entity: the state is the whole memory, and a scheduled tick reopens it.
 */
public class HandBellowsBlock extends Block {

    public static final BooleanProperty SQUEEZED = BooleanProperty.create("squeezed");

    public HandBellowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SQUEEZED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SQUEEZED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (state.getValue(SQUEEZED))
            return InteractionResult.sidedSuccess(level.isClientSide);
        if (!level.isClientSide) {
            boolean blew = BellowsBlockEntity.blowAround(level, pos, VesselTuning.HAND_BELLOWS_AIR);
            level.setBlock(pos, state.setValue(SQUEEZED, true), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, VesselTuning.HAND_BELLOWS_RECOVER_TICKS);
            player.causeFoodExhaustion(VesselTuning.HAND_BELLOWS_EXHAUSTION);
            // Same as the powered one: it cannot know it is pointed at a wall, so it sounds either way.
            level.playSound(null, pos, SoundEvents.BIG_DRIPLEAF_TILT_DOWN, SoundSource.BLOCKS,
                    blew ? 0.5f : 0.35f, 0.7f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SQUEEZED))
            level.setBlock(pos, state.setValue(SQUEEZED, false), Block.UPDATE_ALL);
    }
}

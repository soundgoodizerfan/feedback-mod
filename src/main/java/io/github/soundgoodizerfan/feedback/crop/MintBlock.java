// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.crop;

import java.util.function.Supplier;

import io.github.soundgoodizerfan.feedback.process.CropClimate;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Mint: picked by hand and regrown, on any dirt, and it spreads by runners. A sown plant's {@link #RUNNERS} is how many plants on from it the
 * bed may still grow; each new plant has one fewer, so a bed ends {@value #REACH} blocks out and no count of neighbours is needed.
 * A wild one has none: patches the world made stay as they are.
 */
public class MintBlock extends FeedbackCropBlock {

    private static final int REACH = 3;
    /** One in this many random ticks of a grown plant puts out a runner, in weather it likes. */
    private static final int RUNNER_CHANCE = 5;
    private static final int PICKED_AGE = 1;

    public static final IntegerProperty RUNNERS = IntegerProperty.create("runners", 0, REACH);

    public MintBlock(Properties properties, Supplier<? extends Item> seed) {
        super(properties, seed);
        registerDefaultState(defaultBlockState().setValue(RUNNERS, REACH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RUNNERS);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState soil = level.getBlockState(pos.below());
        return level.getRawBrightness(pos, 0) >= 8 && (soil.is(BlockTags.DIRT) || soil.getBlock() instanceof FarmBlock);
    }

    /** {@code CropBlock} grows a plant by setting a fresh default state, which would hand every plant in the bed its runners back. */
    private void keepRunners(BlockState was, Level level, BlockPos pos) {
        BlockState now = level.getBlockState(pos);
        if (now != was && now.is(this))
            level.setBlock(pos, now.setValue(RUNNERS, was.getValue(RUNNERS)).setValue(WILD, was.getValue(WILD)), 2);
    }

    @Override
    public void growCrops(Level level, BlockPos pos, BlockState state) {
        super.growCrops(level, pos, state);
        keepRunners(state, level, pos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return super.isRandomlyTicking(state) || state.getValue(RUNNERS) > 0;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!isMaxAge(state)) {
            super.randomTick(state, level, pos, random);
            keepRunners(state, level, pos);
            return;
        }
        if (state.getValue(RUNNERS) == 0 || !level.isAreaLoaded(pos, 1) || random.nextInt(RUNNER_CHANCE) != 0 || random.nextFloat() >= CropClimate.rate(level, pos, state))
            return;
        BlockPos to = pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
        BlockState young = defaultBlockState().setValue(RUNNERS, state.getValue(RUNNERS) - 1);
        if (level.isEmptyBlock(to) && young.canSurvive(level, to))
            level.setBlockAndUpdate(to, young);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!isMaxAge(state))
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            popResource(level, pos, new ItemStack(FItems.MINT.get(), 1 + level.random.nextInt(2)));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1f, 0.8f + level.random.nextFloat() * 0.4f);
            BlockState picked = state.setValue(AGE, PICKED_AGE);
            level.setBlock(pos, picked, 2);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

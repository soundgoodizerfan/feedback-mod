// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.churn;

import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.Tags;

/**
 * A butter churn: a wooden barrel with a dasher. Pour a bucket of milk in, then work the dasher by hand; the fat in milk clumps when it is
 * beaten, and enough strokes bring butter to the top. The block keeps its state in two block state properties and holds no block entity: one
 * bucket of milk in ({@link #FILLED}), the strokes so far ({@link #STROKES}). The buttermilk left is not kept.
 */
public class ChurnBlock extends Block {

    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final IntegerProperty STROKES = IntegerProperty.create("strokes", 0, 7);
    /** Butter one bucket of milk makes: milk is a few percent fat, so a bucket (1 Mu per mB) holds a couple of ingots' worth of it. Invented figure. */
    public static final int BUTTER_PER_BUCKET = 2;

    public ChurnBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILLED, false).setValue(STROKES, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILLED, STROKES);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!held.is(Tags.Items.BUCKETS_MILK) || state.getValue(FILLED))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(FILLED, true).setValue(STROKES, 0), 3);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS);
            if (!player.getAbilities().instabuild)
                player.setItemInHand(hand, new ItemStack(Items.BUCKET));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(FILLED))
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            int strokes = state.getValue(STROKES) + 1;
            level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.8f, 0.7f + 0.05f * strokes);
            if (strokes <= STROKES.getPossibleValues().size() - 1) {
                level.setBlock(pos, state.setValue(STROKES, strokes), 3);
            } else {
                level.setBlock(pos, state.setValue(FILLED, false).setValue(STROKES, 0), 3);
                ItemStack butter = new ItemStack(FItems.BUTTER.get(), BUTTER_PER_BUCKET);
                if (!player.getInventory().add(butter))
                    player.drop(butter, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

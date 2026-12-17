// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.xp;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.core.FacingShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The Crystal Bank: one XP container a block; use with a container to seat it in the first free block of the bank, with an empty hand to take the last one out. */
public class CrystalBankBlock extends Block implements EntityBlock {

    public CrystalBankBlock(Properties properties) {
        super(properties);
    }

    /** The boxes of {@code models/block/crystal_bank.json} in sixteenths ({x1, y1, z1, x2, y2, z2}); keep the two in step. */
    private static final int[][] BOXES = {{0, 0, 0, 16, 4, 16}, {2, 4, 2, 7, 10, 7}, {9, 4, 2, 14, 10, 7}, {2, 4, 9, 7, 10, 14}, {9, 4, 9, 14, 10, 14}, {7, 5, 3, 9, 7, 6}, {7, 5, 10, 9, 7, 13}};
    private static final VoxelShape SHAPE = FacingShapes.boxes(BOXES);

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CrystalBankBlockEntity bank && XpItems.store(stack) != null) {
            if (!level.isClientSide && bank.seat(stack) && !player.getAbilities().instabuild)
                stack.shrink(1);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CrystalBankBlockEntity bank && bank.anySeated()) {
            if (!level.isClientSide)
                player.getInventory().placeItemBackInInventory(bank.take());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof CrystalBankBlockEntity bank)
            for (ItemStack s = bank.takeOwn(); !s.isEmpty(); s = bank.takeOwn())
                Block.popResource(level, pos, s);
        super.onRemove(state, level, pos, next, moving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrystalBankBlockEntity(pos, state);
    }
}

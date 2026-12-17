// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.shaftfurnace;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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

import org.jetbrains.annotations.Nullable;

/** The hearth of a shaft furnace. Ore, fuel and lining go in by hand (each to the slot that takes it); an empty hand takes the metal, a sneak the lining. */
public class HearthBlock extends Block implements EntityBlock {

    public HearthBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HearthBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HearthBlockEntity hearth) || stack.isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        for (int slot : new int[]{0, 1, 3}) {
            if (!hearth.items().isItemValid(slot, stack))
                continue;
            if (slot == 3 && !hearth.items().getStackInSlot(3).isEmpty())
                continue;
            if (!level.isClientSide) {
                ItemStack left = hearth.items().insertItem(slot, stack.copy(), false);
                if (!player.getAbilities().instabuild)
                    stack.setCount(left.getCount());
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HearthBlockEntity hearth) {
            if (player.isShiftKeyDown() && !hearth.items().getStackInSlot(3).isEmpty()) {
                player.getInventory().placeItemBackInInventory(hearth.items().extractItem(3, 64, false));
            } else {
                ItemStack out = hearth.items().extractItem(2, 64, false);
                if (!out.isEmpty())
                    player.getInventory().placeItemBackInInventory(out);
                else
                    io.github.soundgoodizerfan.feedback.net.AimPayloads.report(player, pos, Component.translatable("message.feedback.hearth",
                            hearth.courses(), hearth.tuyeres(), Math.round(hearth.lining() * 100f), hearth.blasting() ? 1 : 0));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}

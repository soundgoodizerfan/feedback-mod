// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.press;

import java.util.List;

import io.github.soundgoodizerfan.feedback.net.HudReadoutPayload;
import io.github.soundgoodizerfan.feedback.core.rotation.Rotatable;
import io.github.soundgoodizerfan.feedback.process.Operation;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A stamping press, sitting directly on the network like a Gearbox. Same interaction as the
 * Hammer and the Rolling Mill: right click with an item to insert or swap the workpiece,
 * empty-handed to take it back out. A machine head seats as the head and sneaking with an empty hand pulls it.
 */
public class MechanicalPressBlock extends Block implements EntityBlock, Rotatable {

    public MechanicalPressBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || player.isShiftKeyDown())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(pos) instanceof MechanicalPressBlockEntity press))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        // A bottle or bucket takes the oil before anything is put on the press.
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.item.SauceBottleItem) {
            if (!level.isClientSide && !press.fillBottle(player, hand, stack) && player instanceof ServerPlayer sp)
                HudReadoutPayload.send(sp, Component.translatable("message.feedback.press.no_oil"), 60);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection()))
            return ItemInteractionResult.sidedSuccess(false);

        if (press.tryDie(player, stack))
            return ItemInteractionResult.sidedSuccess(level.isClientSide);

        if (io.github.soundgoodizerfan.feedback.machine.HeadSlot.takes(stack)) {
            if (!level.isClientSide)
                give(player, press.seatHead(stack));
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide) {
            if (press.getWorkpiece().isEmpty()) {
                press.insert(stack);
                if (press.getHead().isEmpty() && player instanceof ServerPlayer sp)
                    HudReadoutPayload.send(sp, Component.translatable("message.feedback.machine.no_head"), 60);
            } else
                give(player, press.removeWorkpiece());
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MechanicalPressBlockEntity press))
            return InteractionResult.PASS;
        if (!level.isClientSide)
            give(player, player.isShiftKeyDown() ? (press.getDie().isEmpty() ? press.removeHead() : press.removeDie()) : press.removeWorkpiece());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void give(Player player, ItemStack stack) {
        if (stack.isEmpty())
            return;
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MechanicalPressBlockEntity press) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), press.getWorkpiece());
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), press.getHead().part());
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), press.getDie());
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("feedback.tooltip.performs", Component.translatable(Operation.BLOW.translationKey())));
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelAccessor level, BlockPos pos, BlockState state, Direction face) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MechanicalPressBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((MechanicalPressBlockEntity) be).tickServer();
    }
}

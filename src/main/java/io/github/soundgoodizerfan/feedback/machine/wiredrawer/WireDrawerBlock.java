// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.wiredrawer;

import java.util.List;

import io.github.soundgoodizerfan.feedback.core.rotation.Rotatable;
import io.github.soundgoodizerfan.feedback.process.Operation;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Draws stock through a die, continuously, for as long as it is driven -- sits directly on the
 * network like a Gearbox rather than behind a crank linkage, coupling on every face since a die
 * has no meaningful "front" a shaft cares about.
 * <p>
 * Right click with an item to insert or swap the workpiece, exactly {@code MechanicalHammerBlock}'s
 * own interaction. Sneak right click with an empty hand swaps the draw speed; a plain empty-hand
 * click takes the workpiece back out.
 */
public class WireDrawerBlock extends Block implements EntityBlock, Rotatable {

    public static final BooleanProperty FAST = BooleanProperty.create("fast");

    public WireDrawerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FAST, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FAST);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || player.isShiftKeyDown())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(pos) instanceof WireDrawerBlockEntity drawer))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (drawer.tryHead(player, stack))
            return ItemInteractionResult.sidedSuccess(level.isClientSide);

        if (!level.isClientSide) {
            if (drawer.getWorkpiece().isEmpty())
                drawer.insert(stack);
            else
                give(player, drawer.removeWorkpiece());
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WireDrawerBlockEntity drawer))
            return InteractionResult.PASS;

        if (!level.isClientSide) {
            if (player.isShiftKeyDown())
                level.setBlockAndUpdate(pos, state.setValue(FAST, !state.getValue(FAST)));
            else if (!drawer.getWorkpiece().isEmpty())
                give(player, drawer.removeWorkpiece());
            else
                drawer.giveHead(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void give(Player player, ItemStack stack) {
        if (stack.isEmpty())
            return;
        net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WireDrawerBlockEntity drawer) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), drawer.getHead().get());
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), drawer.getDie());
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), drawer.circuit().take());
            ItemStack held = drawer.getWorkpiece();
            if (!held.isEmpty())
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), held);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("feedback.tooltip.performs", Component.translatable(Operation.DRAW.translationKey())));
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
        return new WireDrawerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? (l, p, s, be) -> ((WireDrawerBlockEntity) be).tickClient()
                : (l, p, s, be) -> ((WireDrawerBlockEntity) be).tickServer();
    }
}

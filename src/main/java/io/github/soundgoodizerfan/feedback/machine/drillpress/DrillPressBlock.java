// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.drillpress;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A rotating bit over a stationary workpiece, sitting directly on the network like a Gearbox.
 * Right click with an item to insert a workpiece, or -- on an occupied press -- to take the
 * current one back out (the Hammer's own convention, unchanged). Empty-handed: a plain click
 * feeds the bit one push (§3.2's hand feed); a sneaking click swaps between the two feed speeds.
 */
public class DrillPressBlock extends Block implements EntityBlock, Rotatable {

    public static final BooleanProperty FAST = BooleanProperty.create("fast");

    /** Mirrors models/block/drill_press.json (scripts/shop_models.py): base, upright, head, bearing, quill, four shaft stubs. */
    private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            Block.box(2, 0, 2, 14, 4, 14), Block.box(6, 4, 12, 10, 16, 14), Block.box(4, 10, 4, 12, 14, 14),
            Block.box(6, 8, 6, 10, 10, 10), Block.box(7, 6, 7, 9, 8, 9),
            Block.box(6, 1, 0, 10, 3, 2), Block.box(6, 1, 14, 10, 3, 16), Block.box(0, 1, 6, 2, 3, 10), Block.box(14, 1, 6, 16, 3, 10));

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return SHAPE;
    }

    public DrillPressBlock(Properties properties) {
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
        if (!(level.getBlockEntity(pos) instanceof DrillPressBlockEntity press))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (press.tryHead(player, stack))
            return ItemInteractionResult.sidedSuccess(level.isClientSide);

        if (!level.isClientSide) {
            if (press.getWorkpiece().isEmpty())
                press.insert(stack);
            else
                give(player, press.removeWorkpiece());
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DrillPressBlockEntity press))
            return InteractionResult.PASS;

        if (!level.isClientSide) {
            if (player.isShiftKeyDown())
                level.setBlockAndUpdate(pos, state.setValue(FAST, !state.getValue(FAST)));
            else if (press.getWorkpiece().isEmpty())
                press.giveHead(player);
            else
                press.push();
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
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DrillPressBlockEntity press) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), press.getHead().get());
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), press.getDie());
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), press.circuit().take());
            ItemStack held = press.getWorkpiece();
            if (!held.isEmpty())
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), held);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("feedback.tooltip.performs", Component.translatable(Operation.DRILL.translationKey())));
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
        return new DrillPressBlockEntity(pos, state);
    }
}

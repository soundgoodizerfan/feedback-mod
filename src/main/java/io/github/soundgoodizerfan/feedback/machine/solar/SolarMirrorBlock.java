// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.solar;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A swivel mount for a plate that reflects the sun ({@link SolarMirrorBlockEntity}). Right-click with a metal plate or a mirror pane seats it;
 * crouch and right-click with an empty hand sends the light at your eyes and on past them; a plain empty-hand click turns the face away or back.
 */
public class SolarMirrorBlock extends Block implements EntityBlock {

    /** The mount only: the plate over it is drawn by the renderer and stands in no neighbour's light. */
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);

    public SolarMirrorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SolarMirrorBlockEntity mirror) || SolarMirrorBlockEntity.reflects(stack, level) <= 0f)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            ItemStack old = mirror.seat(stack);
            if (!old.isEmpty())
                ItemHandlerHelper.giveItemToPlayer(player, old);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SolarMirrorBlockEntity mirror) {
            if (player.isSecondaryUseActive()) {
                mirror.aimAt(player.getEyePosition());
                BlockPos at = mirror.lookAlong();
                player.displayClientMessage(at == null ? Component.translatable("message.feedback.solar_mirror.nothing")
                        : Component.translatable("message.feedback.solar_mirror.aimed", level.getBlockState(at).getBlock().getName()), true);
            } else
                mirror.setEngaged(!mirror.isEngaged());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SolarMirrorBlockEntity mirror)
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), mirror.plate());
        super.onRemove(state, level, pos, newState, moved);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SolarMirrorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != FBlockEntities.SOLAR_MIRROR.get() ? null
                : (l, p, s, be) -> ((SolarMirrorBlockEntity) be).tickServer();
    }
}

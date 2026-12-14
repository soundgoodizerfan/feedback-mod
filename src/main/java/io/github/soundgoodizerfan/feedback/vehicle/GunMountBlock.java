// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle;

import io.github.soundgoodizerfan.feedback.suit.SuitMounts;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A gun mount (guns spec section 3, fixed forward): a block that holds one gun built with a mount grip and fires it along {@link #FACING}. It is a
 * {@link io.github.soundgoodizerfan.feedback.control.Switchable}, so redstone, a Timer and a Controller's actuator card pull its trigger; the
 * container behind it feeds it rounds. A gun goes in by using it on the block and comes out with an empty hand while sneaking.
 */
public class GunMountBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public GunMountBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The muzzle points away from the face it is placed against. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player p && level.getBlockEntity(pos) instanceof GunMountBlockEntity mount)
            mount.setOwner(p.getGameProfile());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof GunMountBlockEntity mount) || !SuitMounts.gripped(stack))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        if (!mount.gun().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.feedback.gun_mount.full"), true);
            return ItemInteractionResult.CONSUME;
        }
        mount.setGun(stack.copyWithCount(1));
        if (!player.getAbilities().instabuild)
            stack.shrink(1);
        player.displayClientMessage(Component.translatable("message.feedback.gun_mount.loaded"), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof GunMountBlockEntity mount))
            return InteractionResult.PASS;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown() && !mount.gun().isEmpty()) {
            ItemStack out = mount.takeGun();
            if (!player.getInventory().add(out))
                player.drop(out, false);
            player.displayClientMessage(Component.translatable("message.feedback.gun_mount.emptied"), true);
        } else
            player.displayClientMessage(Component.translatable(mount.gun().isEmpty() ? "message.feedback.gun_mount.empty"
                    : mount.isEngaged() ? "message.feedback.gun_mount.firing" : "message.feedback.gun_mount.ready"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof GunMountBlockEntity mount && !mount.gun().isEmpty())
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, mount.takeGun());
        super.onRemove(state, level, pos, next, moved);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GunMountBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((GunMountBlockEntity) be).tickServer();
    }
}

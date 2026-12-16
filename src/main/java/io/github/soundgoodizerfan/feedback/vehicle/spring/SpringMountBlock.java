// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.spring;

import com.mojang.serialization.MapCodec;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A plate a suspension spring ends on. Use a metal coil spring on one mount, then on another; use a mount with an empty
 * hand to take the spring back. The design (two ends, then the spring between) is Create Simulated's; the code is not.
 */
public class SpringMountBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final MapCodec<SpringMountBlock> CODEC = simpleCodec(SpringMountBlock::new);
    public SpringMountBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> box(2, 0, 2, 14, 4, 14);
            case DOWN -> box(2, 12, 2, 14, 16, 14);
            case NORTH -> box(2, 2, 12, 14, 14, 16);
            case SOUTH -> box(2, 2, 0, 14, 14, 4);
            case WEST -> box(12, 2, 2, 16, 14, 14);
            case EAST -> box(0, 2, 2, 4, 14, 14);
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpringMountBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, FBlockEntities.SPRING_MOUNT.get(), SpringMountBlockEntity::tick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (SpringEnd.metalOf(stack) == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel server)
            SpringPairing.use(player, server, io.github.soundgoodizerfan.feedback.core.port.PortAddress.block(pos), stack, SpringPairing.Kind.SPRING);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SpringMountBlockEntity mount) || mount.free())
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            SpringPairing.takeBack(player, mount.end());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Broken by hand: the spring falls from whichever end went. A move between world and body does not come here. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SpringMountBlockEntity mount && !mount.free()) {
            ItemStack spring = mount.end().unfit();
            if (!spring.isEmpty() && !player.isCreative())
                popResource(level, pos, spring);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}

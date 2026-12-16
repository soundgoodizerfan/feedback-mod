// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.driveshaft;

import com.mojang.serialization.MapCodec;
import io.github.soundgoodizerfan.feedback.core.rotation.Rotatable;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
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

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One end of a drive shaft: a universal joint with its yoke out on {@code FACING} and a shaft port on the back. Use a metal
 * rod on one joint, then on another, to fit the shaft; an empty hand takes it back. Picking works as the Spring Mount's does.
 */
public class DriveJointBlock extends BaseEntityBlock implements io.github.soundgoodizerfan.feedback.core.rotation.MicroRotation {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final MapCodec<DriveJointBlock> CODEC = simpleCodec(DriveJointBlock::new);

    public DriveJointBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public boolean hosted() {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> box(6, 0, 6, 10, 4, 10);
            case DOWN -> box(6, 12, 6, 10, 16, 10);
            case NORTH -> box(6, 6, 12, 10, 10, 16);
            case SOUTH -> box(6, 6, 0, 10, 10, 4);
            case WEST -> box(12, 6, 6, 16, 10, 10);
            case EAST -> box(0, 6, 6, 4, 10, 10);
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    /** As a micro voxel (a shaft's own drag and inertia, scaled by the voxel). */
    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Drag getDragSuPerRpm() {
        return io.github.soundgoodizerfan.feedback.machine.MachineTuning.SHAFT_DRAG_SU_PER_RPM;
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Inertia getInertia() {
        return io.github.soundgoodizerfan.feedback.core.rotation.RotationTuning.SHAFT_INERTIA;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelAccessor level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DriveJointBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != FBlockEntities.DRIVE_JOINT.get())
            return null;
        return level.isClientSide ? (l, p, s, be) -> ((DriveJointBlockEntity) be).tickClient() : (l, p, s, be) -> ((DriveJointBlockEntity) be).tickServer();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (DriveJointBlockEntity.rodMetal(stack) == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof DriveJointBlockEntity here)
            io.github.soundgoodizerfan.feedback.vehicle.spring.SpringPairing.use(player, server, here.address(), stack,
                    io.github.soundgoodizerfan.feedback.vehicle.spring.SpringPairing.Kind.ROD);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DriveJointBlockEntity joint) || joint.free())
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            io.github.soundgoodizerfan.feedback.vehicle.spring.SpringPairing.takeBack(player, joint.end());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Broken by hand: the rod falls from whichever end went. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof DriveJointBlockEntity joint && !joint.free()) {
            ItemStack rod = joint.end().unfit();
            if (!rod.isEmpty() && !player.isCreative())
                popResource(level, pos, rod);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}

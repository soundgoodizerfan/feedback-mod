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
    /** Longest a spring is fitted, anchor to anchor, in blocks. */
    private static final double REACH = 8;

    /** The first mount each player has picked. */
    private static final Map<UUID, GlobalPos> PENDING = new HashMap<>();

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
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof SpringMountBlockEntity here)
            player.displayClientMessage(Component.translatable("message.feedback.spring." + pick(server, here, stack, player)), true);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static String pick(ServerLevel level, SpringMountBlockEntity here, ItemStack coil, Player player) {
        if (!here.free())
            return "taken";
        GlobalPos first = PENDING.remove(player.getUUID());
        if (first == null || first.dimension() != level.dimension() || first.pos().equals(here.getBlockPos())
                || !(level.getBlockEntity(first.pos()) instanceof SpringMountBlockEntity start) || !start.free()) {
            PENDING.put(player.getUUID(), GlobalPos.of(level.dimension(), here.getBlockPos()));
            return "first";
        }
        double length = world(level, start).distance(world(level, here));
        if (length > REACH)
            return "too_far";
        start.end().fit(here.end(), coil, length);
        if (!player.isCreative())
            coil.shrink(1);
        return "fitted";
    }

    private static Vector3d world(ServerLevel level, SpringMountBlockEntity mount) {
        Vector3d a = mount.anchor();
        var body = io.github.soundgoodizerfan.feedback.machine.bearing.Joint.parentOf(level, mount.getBlockPos());
        return body == null ? a : body.logicalPose().transformPosition(a);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SpringMountBlockEntity mount) || mount.free())
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            ItemStack spring = mount.end().unfit();
            if (!spring.isEmpty() && !player.isCreative() && !player.getInventory().add(spring))
                player.drop(spring, false);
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

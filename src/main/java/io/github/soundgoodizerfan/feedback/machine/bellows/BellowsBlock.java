// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.bellows;

import io.github.soundgoodizerfan.feedback.core.FacingShapes;
import io.github.soundgoodizerfan.feedback.machine.linkage.CrankLinkageBlockEntity;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Blows into whatever is touching it.
 *
 * <h2>Contact for the air, a facing only for the picture</h2>
 * The air goes to every touching face, the same choice the Timer made about what it switches: a player sees what a bellows feeds by
 * looking at what it is bolted to. {@link #FACING} decides nothing but which side the push board is drawn on, and it turns itself to
 * whichever crank linkage points at the bellows, so the ram and the board meet. A linkage on any other side still drives it.
 */
public class BellowsBlock extends Block implements EntityBlock {

    /** The push board's side: toward the drive. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /** Mirrors the models {@code scripts/early_tlc_models.py} writes, facing north. */
    private static final VoxelShape[] SHAPES = FacingShapes.all(new int[][]{{1, 0, 0, 15, 15, 15}, {6, 6, 15, 10, 10, 16}});

    public BellowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction drive = drive(context.getLevel(), context.getClickedPos());
        return defaultBlockState().setValue(FACING, drive != null ? drive : context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
                                   BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        if (level.isClientSide || drives(level, pos, state.getValue(FACING)))
            return;
        Direction drive = drive(level, pos);
        if (drive != null)
            level.setBlock(pos, state.setValue(FACING, drive), Block.UPDATE_ALL);
    }

    /** The first side with a linkage pointing in, or null. */
    @Nullable
    private static Direction drive(Level level, BlockPos pos) {
        for (Direction side : Direction.values())
            if (drives(level, pos, side))
                return side;
        return null;
    }

    private static boolean drives(Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos.relative(side)) instanceof CrankLinkageBlockEntity linkage
                && linkage.getFacing() == side.getOpposite();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BellowsBlockEntity(pos, state);
    }
}

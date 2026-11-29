// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.valve;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A manual or controller-driven cutoff on an air line or a fluid line (steam included) -- one
 * block for both, since a cutoff is the same shape either way. See {@code ValveBlockEntity}.
 */
public class ValveBlock extends Block implements EntityBlock, io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.Routed {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    /** Mirrors models/block/valve_open.json and valve_closed.json drawn facing north: pipe, body, stem, then the T handle (open: along the pipe, closed: across). */
    private static final int[][] BOXES = {{6, 6, 0, 10, 10, 16}, {4, 4, 5, 12, 12, 11}, {7, 12, 7, 9, 14, 9}};
    private static final int[][] HANDLE_OPEN = {{7, 14, 3, 9, 16, 13}}, HANDLE_CLOSED = {{3, 14, 7, 13, 16, 9}};

    /** Index: facing data value times two, plus one when open. Turned like the blockstate (north none, y 90 east, y 180 south, y 270 west, x 270 up, x 90 down). */
    private static final net.minecraft.world.phys.shapes.VoxelShape[] SHAPES = shapes(BOXES, HANDLE_OPEN, HANDLE_CLOSED);

    static net.minecraft.world.phys.shapes.VoxelShape[] shapes(int[][] base, int[][] open, int[][] closed) {
        net.minecraft.world.phys.shapes.VoxelShape[] out = new net.minecraft.world.phys.shapes.VoxelShape[12];
        for (Direction d : Direction.values())
            for (int o = 0; o < 2; o++) {
                net.minecraft.world.phys.shapes.VoxelShape s = net.minecraft.world.phys.shapes.Shapes.empty();
                java.util.List<int[]> all = new java.util.ArrayList<>(java.util.Arrays.asList(base));
                all.addAll(java.util.Arrays.asList(o == 1 ? open : closed));
                for (int[] b : all) {
                    double[] p = turn(d, b[0], b[1], b[2]), q = turn(d, b[3], b[4], b[5]);
                    s = net.minecraft.world.phys.shapes.Shapes.or(s, Block.box(Math.min(p[0], q[0]), Math.min(p[1], q[1]), Math.min(p[2], q[2]),
                            Math.max(p[0], q[0]), Math.max(p[1], q[1]), Math.max(p[2], q[2])));
                }
                out[d.get3DDataValue() * 2 + o] = s;
            }
        return out;
    }

    protected net.minecraft.world.phys.shapes.VoxelShape[] shapeTable() {
        return SHAPES;
    }

    private static double[] turn(Direction d, int x, int y, int z) {
        return switch (d) {
            case SOUTH -> new double[]{16 - x, y, 16 - z};
            case EAST -> new double[]{16 - z, y, x};
            case WEST -> new double[]{z, y, 16 - x};
            case UP -> new double[]{x, 16 - z, y};
            case DOWN -> new double[]{x, z, 16 - y};
            default -> new double[]{x, y, z};
        };
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,
            net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return shapeTable()[state.getValue(FACING).get3DDataValue() * 2 + (state.getValue(OPEN) ? 1 : 0)];
    }

    public ValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    /** A player is a perfectly good controller (§13) -- same as throwing a clutch by hand. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ValveBlockEntity valve)
            valve.setEngaged(!valve.isEngaged());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block block, BlockPos from, boolean moved) {
        io.github.soundgoodizerfan.feedback.fitting.RedstoneAnalogFitting.apply(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ValveBlockEntity valve)
            io.github.soundgoodizerfan.feedback.fitting.Fittable.dropAll(valve, level, pos);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ValveBlockEntity(pos, state);
    }
}

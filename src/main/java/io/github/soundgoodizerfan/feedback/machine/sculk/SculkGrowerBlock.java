// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.sculk;

import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The Sculk Grower: a node on the XP run that harvests a ripe Culture Dish beside it. See {@link SculkGrowerBlockEntity}. */
public class SculkGrowerBlock extends Block implements EntityBlock {

    public SculkGrowerBlock(Properties properties) {
        super(properties);
    }

    /** The boxes of {@code models/block/sculk_grower.json} in sixteenths ({x1, y1, z1, x2, y2, z2}); keep the two in step. */
    private static final int[][] BOXES = {{2, 0, 2, 14, 10, 14}, {4, 10, 4, 12, 12, 12}, {4, 12, 4, 6, 16, 6}, {10, 12, 4, 12, 16, 6}, {4, 12, 10, 6, 16, 12}, {10, 12, 10, 12, 16, 12}, {0, 4, 6, 2, 6, 10}, {14, 4, 6, 16, 6, 10}};
    private static final VoxelShape SHAPE = box(BOXES);

    private static VoxelShape box(int[][] boxes) {
        VoxelShape s = Shapes.empty();
        for (int[] b : boxes)
            s = Shapes.or(s, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        return s;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SculkGrowerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != FBlockEntities.SCULK_GROWER.get() ? null
                : (l, p, s, be) -> ((SculkGrowerBlockEntity) be).tickServer();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.FacingShapes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A faucet set against a {@link SmelteryDrainBlock}, spout turned out: open, it reads the melt through the drain behind it and pours at a
 * fixed rate into whatever takes a melt in the cell directly below it (a casting basin or table, or any fluid handler). A switch, not a dial:
 * a click, or a redstone signal, opens or shuts it.
 */
public class SmelteryFaucetBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    /** The model's boxes facing north ({@code scripts/smeltery_faucet_model.py}): the trough, and the gate shut or lifted. */
    private static final VoxelShape[] SHUT_SHAPES = FacingShapes.horizontal(new int[][] {{4, 4, 10, 12, 10, 16}});
    private static final VoxelShape[] OPEN_SHAPES = FacingShapes.horizontal(new int[][] {{4, 4, 10, 12, 10, 16}, {6, 10, 12, 10, 12, 14}});

    public SmelteryFaucetBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(OPEN) ? OPEN_SHAPES : SHUT_SHAPES)[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Set against a drain it faces out of the clicked wall; anywhere else, towards the player.
        Direction face = context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace() : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, face)
                .setValue(OPEN, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        level.setBlockAndUpdate(pos, state.cycle(OPEN));
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.LEVER_CLICK, net.minecraft.sounds.SoundSource.BLOCKS, 0.4f, state.getValue(OPEN) ? 0.5f : 0.6f);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moved) {
        if (!level.isClientSide && !state.getValue(OPEN) && level.hasNeighborSignal(pos))
            level.setBlockAndUpdate(pos, state.setValue(OPEN, true));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmelteryFaucetBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || !state.getValue(OPEN) ? null : (l, p, s, be) -> ((SmelteryFaucetBlockEntity) be).tickServer();
    }
}

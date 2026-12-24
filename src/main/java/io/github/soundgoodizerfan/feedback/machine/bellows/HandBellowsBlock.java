// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.bellows;

import io.github.soundgoodizerfan.feedback.core.FacingShapes;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A bellows worked by hand: right-click squeezes it once, and it blows into whatever touches it
 * exactly as the powered one does ({@link BellowsBlockEntity#blowAround}).
 *
 * <h2>No shaft, so no load to fail</h2>
 * The powered bellows asks 24 Su of a shaft, which a hand crank cannot give. This one asks a
 * person. The bag takes {@link VesselTuning#HAND_BELLOWS_RECOVER_TICKS} to refill, shown by the
 * {@link #SQUEEZED} state, so a player pumping as fast as they can moves half the air a full
 * fire burns. The state is the whole memory and a scheduled tick reopens it; the block entity is
 * there only to draw the boards moving.
 */
public class HandBellowsBlock extends Block implements EntityBlock {

    public static final BooleanProperty SQUEEZED = BooleanProperty.create("squeezed");

    /** The side the handle is on; the nozzle and hinge are opposite. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Mirrors the models {@code scripts/early_tlc_models.py} writes, facing north. */
    private static final VoxelShape[] SHAPES = FacingShapes.horizontal(new int[][]{{2, 0, 0, 14, 8, 14}, {6, 0, 14, 10, 3, 16}});

    public HandBellowsBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SQUEEZED, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SQUEEZED, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (state.getValue(SQUEEZED))
            return InteractionResult.sidedSuccess(level.isClientSide);
        if (!level.isClientSide && squeeze(level, pos, state))
            player.causeFoodExhaustion(VesselTuning.HAND_BELLOWS_EXHAUSTION);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** One squeeze of the bag, by whoever's hand: a player's use and a villager's pump are this same call. False while the bag is still refilling. */
    public boolean squeeze(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide || state.getValue(SQUEEZED))
            return false;
        boolean blew = BellowsBlockEntity.blowAround(level, pos, VesselTuning.HAND_BELLOWS_AIR);
        level.setBlock(pos, state.setValue(SQUEEZED, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, this, VesselTuning.HAND_BELLOWS_RECOVER_TICKS);
        // Same as the powered one: it cannot know it is pointed at a wall, so it sounds either way.
        level.playSound(null, pos, SoundEvents.BIG_DRIPLEAF_TILT_DOWN, SoundSource.BLOCKS,
                blew ? 0.5f : 0.35f, 0.7f);
        return true;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(SQUEEZED))
            level.setBlock(pos, state.setValue(SQUEEZED, false), Block.UPDATE_ALL);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HandBellowsBlockEntity(pos, state);
    }
}

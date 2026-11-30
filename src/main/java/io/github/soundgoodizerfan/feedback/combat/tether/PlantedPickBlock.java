// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.tether;

import com.mojang.serialization.MapCodec;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A war pick driven into a wall: a piton that is also a step. Its block keeps the tool ({@link PlantedPickBlockEntity})
 * and drops it however it goes; a use pulls it back out. A line ties to it as to any piton.
 */
public class PlantedPickBlock extends PitonBlock {

    public static final MapCodec<PitonBlock> CODEC = simpleCodec(PlantedPickBlock::new);

    /** The haft standing out of the wall, a ledge to stand on: by the face it points away from. */
    private static final VoxelShape NORTH = Block.box(6, 6, 6, 10, 9, 16), SOUTH = Block.box(6, 6, 0, 10, 9, 10),
            WEST = Block.box(6, 6, 6, 16, 9, 10), EAST = Block.box(0, 6, 6, 10, 9, 10);

    public PlantedPickBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PitonBlock> codec() {
        return CODEC;
    }

    /** Drives the used pick into the clicked wall face, if there is room and the wall will hold it. */
    public static InteractionResult plant(UseOnContext context) {
        Direction face = context.getClickedFace();
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos at = context.getClickedPos().relative(face);
        if (player == null || face.getAxis() == Direction.Axis.Y || !level.getBlockState(at).canBeReplaced() || !player.mayInteract(level, at))
            return InteractionResult.PASS;
        BlockState state = FBlocks.PLANTED_PICK.get().defaultBlockState().setValue(FACING, face);
        if (!state.canSurvive(level, at))
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(at, state);
            if (!(level.getBlockEntity(at) instanceof PlantedPickBlockEntity planted))
                return InteractionResult.FAIL;
            planted.setTool(context.getItemInHand().copy());
            player.setItemInHand(context.getHand(), ItemStack.EMPTY);
            level.playSound(null, at, state.getSoundType().getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1f, 0.8f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide)
            level.removeBlock(pos, false);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PlantedPickBlockEntity planted)
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), planted.takeTool());
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlantedPickBlockEntity(pos, state);
    }
}

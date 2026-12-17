// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.core.thermal.Incandescence;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The smeltery's controller: set into any wall, face turned out; the cavity is the open air behind it. Empty-handed it opens the vessel
 * screen; an item in hand is put in, a fluid container is poured in, as at a crucible.
 */
public class SmelteryControllerBlock extends Block implements EntityBlock, SmelteryWalls.Fitting {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public SmelteryControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(Incandescence.GLOW, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, Incandescence.GLOW);
    }

    /** Turned out toward the player who sets it, so the cavity is what they are looking into. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof SmelteryControllerBlockEntity smeltery))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        var probe = stack.copyWithCount(1).getCapability(Capabilities.FluidHandler.ITEM);
        if (probe != null) {
            if (level.isClientSide)
                return ItemInteractionResult.SUCCESS;
            var held = stack.copyWithCount(1);
            var handler = held.getCapability(Capabilities.FluidHandler.ITEM);
            var offered = handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
            int room = Math.min(offered.getAmount(), smeltery.freeSpace());
            if (offered.isEmpty() || room <= 0)
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            var moved = handler.drain(offered.copyWithAmount(room), IFluidHandler.FluidAction.EXECUTE);
            smeltery.addMolten(moved);
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
            if (!player.hasInfiniteMaterials())
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(stack, player, handler.getContainer()));
            return ItemInteractionResult.CONSUME;
        }
        if (level.isClientSide)
            return ItemInteractionResult.SUCCESS;
        return smeltery.insert(stack) ? ItemInteractionResult.sidedSuccess(false) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SmelteryControllerBlockEntity smeltery))
            return InteractionResult.PASS;
        if (!level.isClientSide)
            player.openMenu(smeltery, buf -> {
                buf.writeVarInt(smeltery.getContents().size());
                buf.writeVarInt(smeltery.getTank().getCapacity());
            });
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SmelteryControllerBlockEntity smeltery)
            for (int slot = 0; slot < smeltery.getContents().size(); slot++) {
                ItemStack held = smeltery.removeItem(slot);
                if (!held.isEmpty())
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), held);
            }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmelteryControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? (l, p, s, be) -> ((SmelteryControllerBlockEntity) be).tickClient()
                : (l, p, s, be) -> ((SmelteryControllerBlockEntity) be).tickServer();
    }
}

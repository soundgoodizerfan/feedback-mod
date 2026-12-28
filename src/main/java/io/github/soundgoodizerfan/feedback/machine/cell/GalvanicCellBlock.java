// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.cell;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A galvanic cell: two different metals and something between them, and a potential between the
 * metals. The block is given the two electrodes it is built from and nothing else; the voltage is
 * read from their material files ({@code electrical.electrode_potential}), so no cell names a
 * figure and a different pair is one more registration line (chemical to
 * {@code Eu} at one block you can point at). Cells touching join into one bank
 * ({@link GalvanicCellBlockEntity}): stacked is series, side by side parallel.
 */
public class GalvanicCellBlock extends Block implements EntityBlock {

    /** Set at placing: placed looking up, the cell stands upside down (its terminal post points down) and works against the stack it is in. Visible on the model. */
    public static final BooleanProperty REVERSED = BooleanProperty.create("reversed");

    private final ResourceLocation anode;
    private final ResourceLocation cathode;

    public GalvanicCellBlock(Properties properties, ResourceLocation anode, ResourceLocation cathode) {
        super(properties);
        this.anode = anode;
        this.cathode = cathode;
        registerDefaultState(stateDefinition.any().setValue(io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeLook.PROTOTYPE, false).setValue(REVERSED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(REVERSED, io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeLook.PROTOTYPE);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(REVERSED, context.getNearestLookingVerticalDirection() == Direction.UP);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((GalvanicCellBlockEntity) be).tickServer();
    }

    public ResourceLocation anode() {
        return anode;
    }

    public ResourceLocation cathode() {
        return cathode;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GalvanicCellBlockEntity(pos, state);
    }

    /** An ingot of the anode metal restores part of the anode. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        boolean anodeIngot = Material.find(MaterialTable.get().materials(), stack.getItem())
                .filter(l -> l.id().equals(anode) && l.form().equals("ingot")).isPresent();
        if (!anodeIngot)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GalvanicCellBlockEntity cell && cell.refill() && !player.isCreative())
            stack.shrink(1);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}

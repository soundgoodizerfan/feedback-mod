// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A crystal is set in by hand and taken out with an empty one; a cracked crystal crumbles on the way out. */
public class CrystalSourcelinkBlock extends BaseEntityBlock {

    public enum Crystal implements StringRepresentable {
        NONE, WHOLE, CRACKED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final EnumProperty<Crystal> CRYSTAL = EnumProperty.create("crystal", Crystal.class);
    private final BlockEntityType.BlockEntitySupplier<? extends CrystalSourcelinkBlockEntity> entity;
    private final MapCodec<CrystalSourcelinkBlock> codec;

    public CrystalSourcelinkBlock(Properties properties, BlockEntityType.BlockEntitySupplier<? extends CrystalSourcelinkBlockEntity> entity) {
        super(properties);
        this.entity = entity;
        this.codec = simpleCodec(p -> new CrystalSourcelinkBlock(p, entity));
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(CRYSTAL, Crystal.NONE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, CRYSTAL);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return entity.create(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, p, s, be) -> ((CrystalSourcelinkBlockEntity) be).tick();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrystalSourcelinkBlockEntity link) || !link.crystal().isEmpty()
                || CrystalSourcelinkBlockEntity.asCrystal(stack) == null)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide)
            link.setCrystal(stack.consumeAndReturn(1, player));
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrystalSourcelinkBlockEntity link) || link.crystal().isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (link.cracked())
                player.displayClientMessage(Component.translatable("message.feedback.thermal_sourcelink.crumbled"), true);
            else
                player.getInventory().placeItemBackInInventory(link.crystal().copy());
            link.setCrystal(ItemStack.EMPTY);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CrystalSourcelinkBlockEntity link && !link.cracked())
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), link.crystal());
        super.onRemove(state, level, pos, newState, moved);
    }
}

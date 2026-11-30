// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.bimetallic;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Bolt it to a crucible, bolt a clutch to it, and the loop is closed. */
public class BimetallicStripBlock extends Block implements EntityBlock {

    /** True once it has snapped over -- which means <em>stop heating</em>, not <em>heat</em>. */
    public static final BooleanProperty TRIPPED = BooleanProperty.create("tripped");

    /** Only which way it bows is drawn from this; it senses and switches on every side. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public BimetallicStripBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TRIPPED, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TRIPPED, FACING);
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

    /** The metals and the trip point are the strip's spec, printed on the part. */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Bimetal metals = stack.getOrDefault(FDataComponents.BIMETAL.get(), Bimetal.DEFAULT);
        tooltip.add(Component.translatable("tooltip.feedback.bimetal", name(metals.first()), name(metals.second()))
                .withStyle(ChatFormatting.GRAY));
        metals.tripTu(MaterialIngredient.materialsNow()).ifPresent(tu -> tooltip.add(Component.translatable("feedback.spec.trip",
                String.valueOf(Math.round(tu))).withStyle(ChatFormatting.DARK_GRAY)));
    }

    private static Component name(ResourceLocation material) {
        return Component.translatable("material." + material.getNamespace() + "." + material.getPath());
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BimetallicStripBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((BimetallicStripBlockEntity) be).tickServer();
    }
}

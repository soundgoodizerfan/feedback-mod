// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead;

import io.github.soundgoodizerfan.feedback.control.data.Signals;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The Order Reader: set against an order sheet, it tells a controller what the sheet asks for and how much of it the village holds (Townstead present; inert without). */
public class OrderReaderBlock extends Block implements EntityBlock {

    public OrderReaderBlock(Properties properties) {
        super(properties);
        Signals.declareBoolean(OrderReaderBlockEntity.PAUSED);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OrderReaderBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != FBlockEntities.ORDER_READER.get() ? null : (l, p, s, be) -> ((OrderReaderBlockEntity) be).tickServer();
    }
}

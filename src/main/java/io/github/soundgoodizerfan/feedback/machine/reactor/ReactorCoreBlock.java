// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.reactor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/** The reactor core: top centre of its shell. Empty hand reads power, temperature, fuel and whether the shell is sealed. */
public class ReactorCoreBlock extends Block implements EntityBlock {

    public ReactorCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeLook.PROTOTYPE, false));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeLook.PROTOTYPE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorCoreBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (l, p, s, be) -> ((ReactorCoreBlockEntity) be).tickServer();
    }

}

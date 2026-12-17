// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A wall block that offers the smeltery's melt at its outer face. It counts as a wall and never limits one. It pours nothing itself: a
 * {@link SmelteryFaucetBlock} set against it reads the melt through it ({@link SmelteryDrainBlockEntity}).
 */
public class SmelteryDrainBlock extends Block implements EntityBlock, SmelteryWalls.Fitting {

    public SmelteryDrainBlock(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmelteryDrainBlockEntity(pos, state);
    }
}

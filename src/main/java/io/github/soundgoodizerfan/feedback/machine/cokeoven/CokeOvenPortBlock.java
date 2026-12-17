// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.cokeoven;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryWalls;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A wall block of the coke oven that opens it to the outside: the hatch gives hoppers and belts the charge, the tap gives pipes what the
 * charge gave off. Both count as wall and never limit it; the controller links them on every scan.
 */
public class CokeOvenPortBlock extends Block implements EntityBlock, SmelteryWalls.Fitting {

    private final boolean tap;

    public CokeOvenPortBlock(Properties properties, boolean tap) {
        super(properties);
        this.tap = tap;
    }

    /** True for the fluid tap, false for the item hatch. */
    public boolean isTap() {
        return tap;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CokeOvenPortBlockEntity(pos, state);
    }
}

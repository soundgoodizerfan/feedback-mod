// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.stackpart;

import java.util.function.Supplier;

import io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/**
 * A stack part that carries no state of its own (an extraction stage, a penstock length, a furnace course, a tuyere): the role it
 * plays and the rule it joins under are the whole block, and the structure it joins does the work. A satellite hangs on the side of any
 * member of its stack ({@link RoleRule#satellite}); any other part joins along the rule's axis only.
 */
public class StackPartBlock extends Block implements EntityBlock {

    private final String role;
    private final Supplier<RoleRule> rule;
    private final boolean satellite;

    public StackPartBlock(Properties properties, String role, Supplier<RoleRule> rule, boolean satellite) {
        super(properties);
        this.role = role;
        this.rule = rule;
        this.satellite = satellite;
    }

    public String role() {
        return role;
    }

    public RoleRule rule() {
        return rule.get();
    }

    public boolean connects(Direction face) {
        return satellite || face.getAxis() == rule.get().up.getAxis();
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StackPartBlockEntity(pos, state);
    }
}

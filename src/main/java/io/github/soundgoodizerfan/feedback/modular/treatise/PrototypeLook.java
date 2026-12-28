// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The block state that draws a placed prototype as one: every block a proof can be built from has it, and its blockstate file may name another
 * model for it. Only the look: whether a block is a prototype is its mark's to say ({@link Prototypes#is}), which sets this.
 */
public final class PrototypeLook {

    public static final BooleanProperty PROTOTYPE = BooleanProperty.create("prototype");

    private PrototypeLook() {
    }

    /** A plain block that can be a prototype. */
    public static class Plain extends Block {

        public Plain(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(PROTOTYPE, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PROTOTYPE);
        }
    }
}

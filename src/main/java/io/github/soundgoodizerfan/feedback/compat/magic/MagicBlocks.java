// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks spells leave in the world. None has an item. */
public final class MagicBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);

    public static final DeferredBlock<PhantomRungBlock> PHANTOM_RUNG = BLOCKS.register("phantom_rung", () -> new PhantomRungBlock(
            BlockBehaviour.Properties.of().noLootTable().strength(0.2f).sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> 7)
                    .pushReaction(PushReaction.DESTROY)));

    private MagicBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}

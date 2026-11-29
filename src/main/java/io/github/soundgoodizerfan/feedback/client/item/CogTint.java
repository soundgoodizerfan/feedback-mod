// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.cog.CogBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.cog.CogSpec;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.registry.FBlocks;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Tints a cog by the metal it was cut from: its disc and teeth are drawn grey with tint index 0 (models/block/small_cog_t*.json,
 * large_cog_t*.json). A cog with no metal is the plain wooden cog and takes {@link #WOOD}.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CogTint {

    /** The plain cog's wood, the average of planks. */
    private static final int WOOD = 0xFF9C7F4E;

    private CogTint() {
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) ->
                level != null && pos != null && level.getBlockEntity(pos) instanceof CogBlockEntity cog && cog.metal() != null
                        ? 0xFF000000 | MaterialColors.of(cog.metal()) : WOOD, FBlocks.SMALL_COG.get(), FBlocks.LARGE_COG.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            CogSpec spec = stack.get(FDataComponents.COG.get());
            return spec == null ? WOOD : 0xFF000000 | MaterialColors.of(spec.metal());
        }, FItems.SMALL_COG.get(), FItems.LARGE_COG.get());
    }
}

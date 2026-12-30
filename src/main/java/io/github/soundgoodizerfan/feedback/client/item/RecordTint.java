// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.process.RecordGroove;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Tints a record stamper by the metal it was grown in and a blank music disc by its PVC: both are drawn grey on layer 0. */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RecordTint {

    private RecordTint() {
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            RecordGroove groove = stack.get(FDataComponents.RECORD_GROOVE.get());
            return groove == null || layer != 0 ? 0xFFFFFFFF : 0xFF000000 | MaterialColors.of(groove.metal());
        }, FItems.RECORD_STAMPER.get());
        event.register((stack, layer) -> layer != 0 ? 0xFFFFFFFF : 0xFF000000 | MaterialColors.of(Feedback.id("pvc")), FItems.BLANK_MUSIC_DISC.get());
    }
}

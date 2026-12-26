// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** How thick a ladled sauce is, in one word: runny, clings, or too thick to pour. Ctrl says where the word starts. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class SauceTooltip {

    private SauceTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Meal meal = event.getItemStack().get(FDataComponents.MEAL.get());
        if (meal == null || meal.sauce().isEmpty())
            return;
        float hold = meal.sauce().get().hold();
        String word = hold > VesselTuning.POT_DIP_HOLD ? "thick" : hold >= VesselTuning.POT_SAUCE_HOLD ? "clings" : "runny";
        float edge = word.equals("thick") ? VesselTuning.POT_DIP_HOLD : VesselTuning.POT_SAUCE_HOLD;
        event.getToolTip().add(Readout.gloss(Component.translatable("tooltip.feedback.sauce." + word), "feedback.gloss.sauce." + word,
                io.github.soundgoodizerfan.feedback.instrument.Instruments.format(edge, io.github.soundgoodizerfan.feedback.instrument.Instrument.TRUTH))
                .copy().withStyle(ChatFormatting.GRAY));
    }
}

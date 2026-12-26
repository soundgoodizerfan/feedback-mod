// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.item.Meal;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** How thick a ladled sauce, or a stew that clings, is, in one word: runny, clings, or too thick to pour. Ctrl says where the word starts. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class SauceTooltip {

    private SauceTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        // The sauce itself, or the one inside a bottle or a jar.
        var bottle = stack.get(FDataComponents.SAUCE_BOTTLE.get());
        var jar = stack.get(FDataComponents.CANNED.get());
        Meal meal = (bottle != null ? bottle.sauce() : jar != null ? jar.food() : stack).get(FDataComponents.MEAL.get());
        if (meal == null || meal.coating().isEmpty())
            return;
        float hold = meal.coating().get().hold();
        boolean split = meal.coating().get().loose() > ModularTuning.SAUCE_SPLIT_LOOSE;
        String word = split ? "split" : hold > VesselTuning.POT_DIP_HOLD ? "thick" : hold >= VesselTuning.POT_SAUCE_HOLD ? "clings" : "runny";
        float edge = split ? ModularTuning.SAUCE_SPLIT_LOOSE : word.equals("thick") ? VesselTuning.POT_DIP_HOLD : VesselTuning.POT_SAUCE_HOLD;
        event.getToolTip().add(Readout.gloss(Component.translatable("tooltip.feedback.sauce." + word), "feedback.gloss.sauce." + word,
                io.github.soundgoodizerfan.feedback.instrument.Instruments.format(edge, io.github.soundgoodizerfan.feedback.instrument.Instrument.TRUTH))
                .copy().withStyle(ChatFormatting.GRAY));
    }
}

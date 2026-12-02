// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * How worn a catalyst bed item is, in words: a seed or bed that has worked carries fouling, sintering or poison on the stack
 * ({@code bed_coke}, {@code bed_poison}, {@code bed_sinter}), and anyone can see whether a piece is fresh or spent, so it is a free sense.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class BedTooltip {

    private BedTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        float lost = stack.getOrDefault(FDataComponents.BED_COKE.get(), 0f) + stack.getOrDefault(FDataComponents.BED_POISON.get(), 0f)
                + stack.getOrDefault(FDataComponents.BED_SINTER.get(), 0f);
        if (lost <= 0f)
            return;
        float activity = Math.max(0f, 1f - lost);
        String word = activity > 0.8f ? "fresh" : activity > 0.55f ? "working" : activity > 0.3f ? "worn" : "spent";
        event.getToolTip().add(Component.translatable("tooltip.feedback.bed." + word).withStyle(ChatFormatting.GRAY));
    }
}

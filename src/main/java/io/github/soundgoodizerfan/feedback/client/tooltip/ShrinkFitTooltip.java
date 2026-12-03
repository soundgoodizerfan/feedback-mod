// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.item.ShrinkFits;
import io.github.soundgoodizerfan.feedback.process.ShrinkFit;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** The hoop on a piece, in words: its metal, and whether it has come loose in the heat. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public class ShrinkFitTooltip {

    /** The share come loose at which the hoop is said to be slack. */
    private static final float SAYS_LOOSE = 0.05f;

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ShrinkFit fit = event.getItemStack().get(FDataComponents.SHRINK_FIT.get());
        if (fit == null)
            return;
        var level = Minecraft.getInstance().level;
        boolean loose = level != null && ShrinkFits.looseness(event.getItemStack(), level) > SAYS_LOOSE;
        event.getToolTip().add(Readout.gloss(Component.translatable(loose ? "shrink_fit.feedback.loose" : "shrink_fit.feedback.tight",
                Component.translatable("material." + fit.ring().getNamespace() + "." + fit.ring().getPath()))
                .withStyle(loose ? ChatFormatting.YELLOW : ChatFormatting.GRAY), "feedback.gloss.shrink_fit"));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * What a powder stack says of what went into it: words always (fast or slow, strong or weak against the stock powder), figures only
 * through an instrument: the pressure gauge reads the charge's peak pressure, the truth tier its burn rate.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class PowderTooltip {

    private PowderTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var powder = event.getItemStack().get(FDataComponents.POWDER.get());
        if (powder == null || Minecraft.getInstance().level == null)
            return;
        var stock = ClientMaterials.on(Minecraft.getInstance().level).get(ResourceLocation.fromNamespaceAndPath("feedback", "gunpowder"));
        if (stock == null || stock.propellant().isEmpty())
            return;
        var p = stock.propellant().get();
        event.getToolTip().add(Component.translatable("feedback.powder.words",
                Component.translatable("feedback.powder.speed." + powder.speedWord(p.burnRate())),
                Component.translatable("feedback.powder.strength." + powder.strengthWord(p.peakPressure().value()))).withStyle(ChatFormatting.GRAY));
        if (Readout.instrumented(Quantity.PRESSURE))
            event.getToolTip().add(Readout.reading(Quantity.PRESSURE, "feedback.powder.peak",
                    Readout.figure(Quantity.PRESSURE, powder.pressure().value())).copy().withStyle(ChatFormatting.GRAY));
        if (Readout.instrumented(Quantity.FIGURE))
            event.getToolTip().add(Readout.reading(Quantity.FIGURE, "feedback.powder.burn",
                    Readout.figure(Quantity.FIGURE, powder.burnRate())).copy().withStyle(ChatFormatting.GRAY));
    }
}

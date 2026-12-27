// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import com.mojang.datafixers.util.Either;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

/** A prototype's tooltip is its name, the word Prototype and nothing it could be judged by. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class PrototypeTooltip {

    private PrototypeTooltip() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGather(RenderTooltipEvent.GatherComponents event) {
        var lines = event.getTooltipElements();
        if (!Prototypes.is(event.getItemStack()) || lines.isEmpty())
            return;
        lines.subList(1, lines.size()).clear();
        lines.add(Either.left(Component.translatable("feedback.prototype").withStyle(ChatFormatting.GOLD)));
        lines.add(Either.left(Component.translatable("feedback.prototype.figures").withStyle(ChatFormatting.GRAY)));
    }
}

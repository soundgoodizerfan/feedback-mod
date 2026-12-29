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

/** A prototype's tooltip is its name, the word Prototype, its state and nothing it could be judged by. A first die adds only its state. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class PrototypeTooltip {

    private PrototypeTooltip() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGather(RenderTooltipEvent.GatherComponents event) {
        var lines = event.getTooltipElements();
        var stack = event.getItemStack();
        if (!Prototypes.isProvable(stack) || lines.isEmpty())
            return;
        if (Prototypes.is(stack)) {
            lines.subList(1, lines.size()).clear();
            lines.add(Either.left(Component.translatable("feedback.prototype").withStyle(ChatFormatting.GOLD)));
            lines.add(Either.left(Component.translatable("feedback.prototype.figures").withStyle(ChatFormatting.GRAY)));
        }
        boolean proven = Prototypes.provenVolume(stack) != null;
        lines.add(Either.left(Component.translatable(proven ? "feedback.prototype.proven" : "feedback.prototype.unproven")
                .withStyle(proven ? ChatFormatting.GREEN : ChatFormatting.GRAY)));
        if (Prototypes.is(stack))
            for (Component line : Prototypes.lines(Prototypes.of(stack), stack.is(io.github.soundgoodizerfan.feedback.registry.FModular.SPENT_PROTOTYPE.get())))
                lines.add(Either.left(line.copy().withStyle(ChatFormatting.GRAY)));
    }
}

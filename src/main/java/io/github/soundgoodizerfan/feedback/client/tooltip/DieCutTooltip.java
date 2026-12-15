// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.DieCutting;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** A die-stock ingot marked at the vice says which family's die it is to be cut into. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class DieCutTooltip {

    private DieCutTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        String family = DieCutting.marked(stack);
        if (family.isEmpty())
            return;
        var level = net.minecraft.client.Minecraft.getInstance().level;
        ItemStack die = level == null ? ItemStack.EMPTY : DieCutting.dieOf(stack, family, level);
        Component name = die.isEmpty() ? Component.literal(family) : die.getHoverName();
        event.getToolTip().add(Component.translatable("tooltip.feedback.die_cut", name).withStyle(ChatFormatting.GRAY));
    }
}

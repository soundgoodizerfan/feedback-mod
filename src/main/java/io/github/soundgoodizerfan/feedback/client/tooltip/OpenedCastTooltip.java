// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.skill.Styles;
import io.github.soundgoodizerfan.feedback.modular.item.ModularCurio;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * A hint on gear that would open a skill ({@code Style.Skill.opens}) to a fighter who knew the one it comes from: one line in words
 * for each such skill the reader does not know. Armour and gloves also name the casts their parts lend (a curio names its own).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public class OpenedCastTooltip {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        var player = event.getEntity();
        if (player == null)
            return;
        if (!(event.getItemStack().getItem() instanceof ModularCurio))
            for (var id : ModularStacks.lends(event.getItemStack()))
                event.getToolTip().add(ModularStacks.grantLine(id));
        for (Styles.Unlocker u : Styles.get().opened()) {
            var feature = u.skill().needsFeature();
            if (feature.isPresent() && Features.carries(event.getItemStack(), feature.get()) && !Skills.owned(player, u.from().orElseThrow()))
                event.getToolTip().add(Component.translatable("skill.feedback.move." + u.skill().id() + ".hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

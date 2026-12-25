// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.List;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A recipe card ({@link DishCard}): a blueprint for food in kinds. In the Prep Table's card slot it lists its kinds and dims the foods it
 * does not name; in the off hand it says what a placed dish still lacks. It is never consumed and never a lock.
 */
public class DishCardItem extends Item {

    public DishCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        DishCard card = stack.get(FDataComponents.DISH_CARD.get());
        return card == null || card.title().isEmpty() ? super.getName(stack) : Component.translatable("item.feedback.dish_card.named", card.title());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DishCard card = stack.get(FDataComponents.DISH_CARD.get());
        if (card == null)
            return;
        tooltip.add(Component.translatable("item." + card.type().getNamespace() + "." + card.type().getPath()).withStyle(ChatFormatting.WHITE));
        for (var kind : card.kinds())
            tooltip.add(Component.translatable("tooltip.feedback.dish_card.slot",
                    Component.translatable("feedback.jei.kind." + kind.getSerializedName())).withStyle(ChatFormatting.GRAY));
        if (!card.cuisine().isEmpty())
            tooltip.add(Component.translatable("tooltip.feedback.dish_card.cuisine",
                    Component.translatable("village.feedback.noun." + card.cuisine().toLowerCase(java.util.Locale.ROOT))).withStyle(ChatFormatting.AQUA));
        card.target().forEach(line -> tooltip.add(line.copy().withStyle(ChatFormatting.DARK_AQUA)));
    }
}

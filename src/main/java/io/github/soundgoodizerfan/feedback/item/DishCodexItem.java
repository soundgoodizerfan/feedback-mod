// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * A notebook of dishes tried. Eating a named food or dish while carrying one writes its name rule into the book
 * ({@link io.github.soundgoodizerfan.feedback.process.FoodEvents#onEaten}); the tooltip lists them. It records, it gates nothing.
 */
public class DishCodexItem extends Item {

    public DishCodexItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        List<String> tried = stack.getOrDefault(FDataComponents.DISH_CODEX.get(), List.of());
        tooltip.add(Component.translatable("item.feedback.dish_codex.count", tried.size()));
        for (String dish : tried)
            tooltip.add(Component.translatable("food.feedback.name." + dish, "…"));
    }
}

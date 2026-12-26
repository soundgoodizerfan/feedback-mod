// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;


import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A bowl of what came out of a stockpot. Named from what it is (broth, stew, scorched); the figures are baked on the stack. */
public class MealItem extends Item {

    public MealItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Meal meal = stack.get(FDataComponents.MEAL.get());
        if (meal == null)
            return super.getName(stack);
        // A serving of nothing but one fat (no water, no hold) is that fat: oil in a bottle reads as the oil.
        if (meal.sauce().isPresent() && meal.sauce().get().water() <= 0f && meal.sauce().get().hold() <= 0f && meal.fat() >= 1f && meal.ingredients().size() == 1)
            return Component.translatable("material.feedback." + meal.ingredients().keySet().iterator().next());
        // A sauce's own name (FoodNames#sauce) is written on the server.
        if (stack.has(net.minecraft.core.component.DataComponents.ITEM_NAME))
            return super.getName(stack);
        return Component.translatable("item.feedback.meal." + meal.dish());
    }
}

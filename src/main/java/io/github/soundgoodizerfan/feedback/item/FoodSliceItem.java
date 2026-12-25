// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.process.FoodCut;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A piece of a food cut at the Prep Table. Named from the food; its eating figures are baked on the stack by {@code Cooking.apply}. */
public class FoodSliceItem extends Item {

    public FoodSliceItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        FoodCut cut = FoodCut.of(stack);
        return cut == null ? super.getName(stack)
                : Component.translatable("item.feedback.food_slice." + (cut.level() == FoodCut.MINCED ? "minced" : "sliced"), cut.food().getDescription());
    }
}

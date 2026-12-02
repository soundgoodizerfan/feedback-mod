// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.BrewingIngredientCard;

import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the brewing_ingredient cards; BrewingIngredientCard holds their slots and drawing, shared with the in-game guide. */
public class BrewingIngredientCategory extends ViewCategory<BrewingIngredientCard> {

    static final RecipeType<BrewingIngredientCard> TYPE = RecipeType.create("feedback", "brewing_ingredient", BrewingIngredientCard.class);

    public BrewingIngredientCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.brewing_ingredient"), guiHelper.createDrawableItemStack(new ItemStack(FItems.BREWING_STAND.get())), BrewingIngredientCard.WIDTH_PX, BrewingIngredientCard.HEIGHT_PX, c -> c);
    }
}

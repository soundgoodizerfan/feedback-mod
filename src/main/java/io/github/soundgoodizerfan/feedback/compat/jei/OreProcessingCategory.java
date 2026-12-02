// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.OreProcessingCard;

import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the ore_processing cards; OreProcessingCard holds their slots and drawing, shared with the in-game guide. */
public class OreProcessingCategory extends ViewCategory<OreProcessingCard> {

    static final RecipeType<OreProcessingCard> TYPE = RecipeType.create("feedback", "ore_processing", OreProcessingCard.class);

    public OreProcessingCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.ore_processing"), guiHelper.createDrawableItemStack(new ItemStack(FItems.ROLLING_MILL.get())), OreProcessingCard.WIDTH_PX, OreProcessingCard.HEIGHT_PX, c -> c);
    }
}

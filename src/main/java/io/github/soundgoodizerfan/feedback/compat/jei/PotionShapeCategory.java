// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.PotionShapeCard;

import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the potion_shape cards; PotionShapeCard holds their slots and drawing, shared with the in-game guide. */
public class PotionShapeCategory extends ViewCategory<PotionShapeCard> {

    static final RecipeType<PotionShapeCard> TYPE = RecipeType.create("feedback", "potion_shape", PotionShapeCard.class);

    public PotionShapeCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.potion_shape"), guiHelper.createDrawableItemStack(new ItemStack(FItems.BREWING_STAND.get())), PotionShapeCard.WIDTH_PX, PotionShapeCard.HEIGHT_PX, c -> c);
    }
}

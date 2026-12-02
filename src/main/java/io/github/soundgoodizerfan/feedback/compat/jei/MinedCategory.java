// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.MinedCard;

import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the mined cards; MinedCard holds their slots and drawing, shared with the in-game guide. */
public class MinedCategory extends ViewCategory<MinedCard> {

    static final RecipeType<MinedCard> TYPE = RecipeType.create("feedback", "mined", MinedCard.class);

    public MinedCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.mined"), guiHelper.createDrawableItemStack(new ItemStack(FItems.GALENA_ORE.get())), MinedCard.WIDTH_PX, MinedCard.HEIGHT_PX, c -> c);
    }
}

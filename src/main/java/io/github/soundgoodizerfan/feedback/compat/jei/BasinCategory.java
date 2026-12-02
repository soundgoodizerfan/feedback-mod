// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.BasinCard;

import io.github.soundgoodizerfan.feedback.geology.Basin;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the basin cards; BasinCard holds their slots and drawing, shared with the in-game guide. */
public class BasinCategory extends ViewCategory<Basin> {

    static final RecipeType<Basin> TYPE = RecipeType.create("feedback", "basin", Basin.class);

    public BasinCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.basin"), guiHelper.createDrawableItemStack(new ItemStack(FItems.COPPER_BUCKET.get())), BasinCard.WIDTH_PX, BasinCard.HEIGHT_PX, BasinCard::new);
    }
}

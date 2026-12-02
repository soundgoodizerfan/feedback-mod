// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.BuysCard;

import io.github.soundgoodizerfan.feedback.village.Want;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the buys cards; BuysCard holds their slots and drawing, shared with the in-game guide. */
public class BuysCategory extends ViewCategory<Want> {

    static final RecipeType<Want> TYPE = RecipeType.create("feedback", "buys", Want.class);

    public BuysCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.buys"), guiHelper.createDrawableItemStack(new ItemStack(Items.EMERALD)), BuysCard.WIDTH_PX, BuysCard.HEIGHT_PX, BuysCard::new);
    }
}

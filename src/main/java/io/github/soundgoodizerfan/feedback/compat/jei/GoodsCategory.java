// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.GoodsCard;

import io.github.soundgoodizerfan.feedback.village.Good;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the goods cards; GoodsCard holds their slots and drawing, shared with the in-game guide. */
public class GoodsCategory extends ViewCategory<Good> {

    static final RecipeType<Good> TYPE = RecipeType.create("feedback", "goods", Good.class);

    public GoodsCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.goods"), guiHelper.createDrawableItemStack(new ItemStack(Items.EMERALD)), GoodsCard.WIDTH_PX, GoodsCard.HEIGHT_PX, GoodsCard::new);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.card.cards.BuysCard;
import io.github.soundgoodizerfan.feedback.client.card.cards.GoodsCard;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One tab for both sides of a villager's trade: {@link GoodsCard} (emeralds in, item out) and {@link BuysCard} (item in, emeralds out). */
public class VillagerTradeCategory extends ViewCategory<CardView> {

    static final RecipeType<CardView> TYPE = RecipeType.create("feedback", "villager_trade", CardView.class);

    public VillagerTradeCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.villager_trade"), guiHelper.createDrawableItemStack(new ItemStack(Items.EMERALD)),
                Math.max(GoodsCard.WIDTH_PX, BuysCard.WIDTH_PX), Math.max(GoodsCard.HEIGHT_PX, BuysCard.HEIGHT_PX), c -> c);
    }
}

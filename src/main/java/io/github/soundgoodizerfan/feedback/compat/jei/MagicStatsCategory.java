// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.MagicStatsCard;

import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** JEI's side of the magic_stats cards; MagicStatsCard holds their slot and drawing. */
public class MagicStatsCategory extends ViewCategory<MagicStatsCard> {

    static final RecipeType<MagicStatsCard> TYPE = RecipeType.create("feedback", "magic_stats", MagicStatsCard.class);

    public MagicStatsCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.magic_stats"), guiHelper.createDrawableItemStack(new ItemStack(Items.ENCHANTED_BOOK)),
                MagicStatsCard.WIDTH_PX, MagicStatsCard.HEIGHT_PX, c -> c);
    }
}

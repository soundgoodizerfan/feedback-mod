// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.MaterialStatsCard;

import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the material_stats cards; MaterialStatsCard holds their slots and drawing, shared with the in-game guide. */
public class MaterialStatsCategory extends ViewCategory<MaterialStatsCard> {

    static final RecipeType<MaterialStatsCard> TYPE = RecipeType.create("feedback", "material_stats", MaterialStatsCard.class);

    public MaterialStatsCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.material_stats"), guiHelper.createDrawableItemStack(new ItemStack(FItems.CALIPERS.get())), MaterialStatsCard.WIDTH_PX, MaterialStatsCard.HEIGHT_PX, c -> c);
    }
}

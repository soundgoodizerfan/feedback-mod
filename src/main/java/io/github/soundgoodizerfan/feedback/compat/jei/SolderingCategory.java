// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.SolderingCard;

import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the soldering cards; SolderingCard holds their slots and drawing, shared with the in-game guide. */
public class SolderingCategory extends ViewCategory<SolderingCard> {

    static final RecipeType<SolderingCard> TYPE = RecipeType.create("feedback", "soldering", SolderingCard.class);

    public SolderingCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.soldering"), guiHelper.createDrawableItemStack(new ItemStack(FItems.SOLDERING_IRON.get())), SolderingCard.WIDTH_PX, SolderingCard.HEIGHT_PX, c -> c);
    }
}

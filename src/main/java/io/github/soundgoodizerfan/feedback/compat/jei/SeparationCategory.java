// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.SeparationCard;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the separation cards; SeparationCard holds their slots and drawing, shared with the in-game guide. */
public class SeparationCategory extends ViewCategory<SeparationCard> {

    static final RecipeType<SeparationCard> TYPE = RecipeType.create("feedback", "separation", SeparationCard.class);

    public SeparationCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.separation"), guiHelper.createDrawableItemStack(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FModular.ELECTROMAGNET.get())), SeparationCard.WIDTH_PX, SeparationCard.HEIGHT_PX, c -> c);
    }
}

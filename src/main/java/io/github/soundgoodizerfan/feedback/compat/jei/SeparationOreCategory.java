// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.SeparationCard;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

/** JEI's side of the ore separation tab: the ores, whose cards add a host rock and a row per method; plain materials are {@link SeparationCategory}. */
public class SeparationOreCategory extends ViewCategory<SeparationCard> {

    static final RecipeType<SeparationCard> TYPE = RecipeType.create("feedback", "separation_ore", SeparationCard.class);

    public SeparationOreCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.separation_ore"), guiHelper.createDrawableItemStack(new ItemStack(io.github.soundgoodizerfan.feedback.registry.FModular.ELECTROMAGNET.get())), SeparationCard.ORE_WIDTH_PX, SeparationCard.ORE_HEIGHT_PX, c -> c);
    }
}

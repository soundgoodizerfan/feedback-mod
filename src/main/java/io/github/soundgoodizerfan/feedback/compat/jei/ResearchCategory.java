// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.ResearchCard;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the research cards; ResearchCard holds their slots and drawing, shared with the in-game guide. */
public class ResearchCategory extends ViewCategory<ResearchCard> {

    static final RecipeType<ResearchCard> TYPE = RecipeType.create("feedback", "research", ResearchCard.class);

    public ResearchCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.research"), guiHelper.createDrawableItemStack(new ItemStack(FModular.RESEARCH_TABLE_ITEM.get())), ResearchCard.WIDTH_PX, ResearchCard.HEIGHT_PX, c -> c);
    }
}

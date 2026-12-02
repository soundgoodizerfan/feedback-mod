// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.PressCard;

import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the reloading_press cards; PressCard holds their slots and drawing, shared with the in-game guide. */
public class PressCategory extends ViewCategory<PressCard> {

    static final RecipeType<PressCard> TYPE = RecipeType.create("feedback", "reloading_press", PressCard.class);

    public PressCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.reloading_press"), guiHelper.createDrawableItemStack(new ItemStack(FWeapons.RELOADING_PRESS_ITEM.get())), PressCard.WIDTH_PX, PressCard.HEIGHT_PX, c -> c);
    }
}

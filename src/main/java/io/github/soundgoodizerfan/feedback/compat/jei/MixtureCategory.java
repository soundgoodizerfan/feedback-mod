// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.MixtureCard;

import io.github.soundgoodizerfan.feedback.process.Mixture;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the mixture cards; MixtureCard holds their slots and drawing, shared with the in-game guide. */
public class MixtureCategory extends ViewCategory<Mixture> {

    static final RecipeType<Mixture> TYPE = RecipeType.create("feedback", "mixture", Mixture.class);

    public MixtureCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.mixture"), guiHelper.createDrawableItemStack(new ItemStack(FWeapons.MIXER_ITEM.get())), MixtureCard.WIDTH_PX, MixtureCard.HEIGHT_PX, MixtureCard::new);
    }
}

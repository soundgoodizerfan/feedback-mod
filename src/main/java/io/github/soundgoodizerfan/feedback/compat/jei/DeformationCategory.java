// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.DeformationCard;

import io.github.soundgoodizerfan.feedback.process.Deformation;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the mechanical_deformation cards; DeformationCard holds their slots and drawing, shared with the in-game guide. */
public class DeformationCategory extends ViewCategory<Deformation> {

    static final RecipeType<Deformation> TYPE = RecipeType.create("feedback", "mechanical_deformation", Deformation.class);

    public DeformationCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.mechanical_deformation"), guiHelper.createDrawableItemStack(new ItemStack(FItems.MECHANICAL_HAMMER.get())), DeformationCard.WIDTH_PX, DeformationCard.HEIGHT_PX, DeformationCard::new);
    }
}

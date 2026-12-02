// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.client.card.cards.FuelCard;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** How a material burns, as JEI cards ({@link FuelCard} holds them). */
public class FuelCategory extends ViewCategory<FuelCard> {

    static final RecipeType<FuelCard> TYPE = RecipeType.create("feedback", "fuel", FuelCard.class);

    public FuelCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.fuel"),
                guiHelper.createDrawableItemStack(new ItemStack(FItems.FIREBOX.get())), FuelCard.WIDTH, FuelCard.HEIGHT, c -> c);
    }

    public static List<FuelCard> cards(Map<ResourceLocation, Material> materials) {
        return FuelCard.cards(materials);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.CircuitChainCard;

import io.github.soundgoodizerfan.feedback.registry.FItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the circuit_chain cards; CircuitChainCard holds their slots and drawing, shared with the in-game guide. */
public class CircuitChainCategory extends ViewCategory<CircuitChainCard> {

    static final RecipeType<CircuitChainCard> TYPE = RecipeType.create("feedback", "circuit_chain", CircuitChainCard.class);

    public CircuitChainCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.circuit_chain"), guiHelper.createDrawableItemStack(new ItemStack(FItems.CIRCUIT.get())), CircuitChainCard.WIDTH_PX, CircuitChainCard.HEIGHT_PX, c -> c);
    }
}

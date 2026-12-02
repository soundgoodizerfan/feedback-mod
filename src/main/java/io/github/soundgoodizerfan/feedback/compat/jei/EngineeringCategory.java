// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import java.util.List;

import io.github.soundgoodizerfan.feedback.client.card.CardTools;
import io.github.soundgoodizerfan.feedback.client.card.cards.EngineeringCard;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRecipe;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;

/** The Engineering Table's cards as JEI shows them; the slots and drawing are {@link EngineeringCard}'s, shared with the in-game guide. */
public class EngineeringCategory extends ViewCategory<EngineeringCard> {

    static final RecipeType<EngineeringCard> TYPE = RecipeType.create("feedback", "engineering", EngineeringCard.class);

    public EngineeringCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.engineering"),
                guiHelper.createDrawableItemStack(new ItemStack(FModular.ENGINEERING_TABLE_ITEM.get())), EngineeringCard.WIDTH, EngineeringCard.HEIGHT, c -> c);
    }

    static EngineeringCard of(ResourceLocation id, EngineeringRecipe recipe) {
        return EngineeringCard.of(id, recipe);
    }

    static List<EngineeringCard> generated(java.util.Map<ResourceLocation, io.github.soundgoodizerfan.feedback.modular.type.ModularType> types) {
        return EngineeringCard.generated(types);
    }

    /** Every item that does {@code ability}. */
    static List<ItemStack> toolStacks(ItemAbility ability) {
        return CardTools.toolStacks(ability);
    }
}

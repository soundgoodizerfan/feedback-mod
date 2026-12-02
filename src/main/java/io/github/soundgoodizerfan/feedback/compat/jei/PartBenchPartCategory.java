// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.PartBenchPartCard;

import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the tool_table_part cards; PartBenchPartCard holds their slots and drawing, shared with the in-game guide. */
public class PartBenchPartCategory extends ViewCategory<PartBenchShaping.Option> {

    static final RecipeType<PartBenchShaping.Option> TYPE = RecipeType.create("feedback", "tool_table_part", PartBenchShaping.Option.class);

    public PartBenchPartCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.tool_table_part"), guiHelper.createDrawableItemStack(new ItemStack(FModular.SMITHING_TABLE_ITEM.get())), PartBenchPartCard.WIDTH_PX, PartBenchPartCard.HEIGHT_PX, PartBenchPartCard::new);
    }
}

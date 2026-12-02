// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.PartBenchToolCard;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the tool_table_tool cards; PartBenchToolCard holds their slots and drawing, shared with the in-game guide. */
public class PartBenchToolCategory extends ViewCategory<PartBenchToolCard> {

    static final RecipeType<PartBenchToolCard> TYPE = RecipeType.create("feedback", "tool_table_tool", PartBenchToolCard.class);

    public PartBenchToolCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.tool_table_tool"), guiHelper.createDrawableItemStack(new ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE)), PartBenchToolCard.WIDTH_PX, PartBenchToolCard.HEIGHT_PX, c -> c);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.OreVeinCard;

import io.github.soundgoodizerfan.feedback.worldgen.OreVein;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the ore_vein cards; OreVeinCard holds their slots and drawing, shared with the in-game guide. */
public class OreVeinCategory extends ViewCategory<OreVein> {

    static final RecipeType<OreVein> TYPE = RecipeType.create("feedback", "ore_vein", OreVein.class);

    public OreVeinCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.ore_vein"), guiHelper.createDrawableItemStack(new ItemStack(Items.IRON_PICKAXE)), OreVeinCard.WIDTH_PX, OreVeinCard.HEIGHT_PX, OreVeinCard::new);
    }
}

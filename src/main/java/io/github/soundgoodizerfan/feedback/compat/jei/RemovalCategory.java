// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.RemovalCard;

import io.github.soundgoodizerfan.feedback.process.Removal;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the material_removal cards; RemovalCard holds their slots and drawing, shared with the in-game guide. */
public class RemovalCategory extends ViewCategory<Removal> {

    static final RecipeType<Removal> TYPE = RecipeType.create("feedback", "material_removal", Removal.class);

    public RemovalCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.material_removal"), guiHelper.createDrawableItemStack(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(io.github.soundgoodizerfan.feedback.Feedback.id("steel_swarf")))), RemovalCard.WIDTH_PX, RemovalCard.HEIGHT_PX, RemovalCard::new);
    }
}

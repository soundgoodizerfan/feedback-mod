// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.GunBlueprintPoolCard;

import io.github.soundgoodizerfan.feedback.weapon.GunBlueprintPool;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the gun_blueprint_pool cards; GunBlueprintPoolCard holds their slots and drawing, shared with the in-game guide. */
public class GunBlueprintPoolCategory extends ViewCategory<GunBlueprintPool.Listing> {

    static final RecipeType<GunBlueprintPool.Listing> TYPE = RecipeType.create("feedback", "gun_blueprint_pool", GunBlueprintPool.Listing.class);

    public GunBlueprintPoolCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.gun_blueprint_pool"), guiHelper.createDrawableItemStack(new ItemStack(FModular.BLUEPRINT.get())), GunBlueprintPoolCard.WIDTH_PX, GunBlueprintPoolCard.HEIGHT_PX, GunBlueprintPoolCard::new);
    }
}

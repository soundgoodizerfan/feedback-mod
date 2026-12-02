// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.GunOptionCard;

import io.github.soundgoodizerfan.feedback.registry.FWeapons;
import io.github.soundgoodizerfan.feedback.weapon.GunOption;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI's side of the gun_option cards; GunOptionCard holds their slots and drawing, shared with the in-game guide. */
public class GunOptionCategory extends ViewCategory<GunOption> {

    static final RecipeType<GunOption> TYPE = RecipeType.create("feedback", "gun_option", GunOption.class);

    public GunOptionCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.gun_option"), guiHelper.createDrawableItemStack(new ItemStack(FWeapons.GUN.get())), GunOptionCard.WIDTH_PX, GunOptionCard.HEIGHT_PX, GunOptionCard::new);
    }
}

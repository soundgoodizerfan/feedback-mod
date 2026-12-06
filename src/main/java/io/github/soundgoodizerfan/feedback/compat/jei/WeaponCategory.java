// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import io.github.soundgoodizerfan.feedback.client.card.cards.WeaponCard;

import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** JEI's side of the weapon cards: a sword of each material in the default build. WeaponCard holds the slots and drawing. */
public class WeaponCategory extends ViewCategory<WeaponCard> {

    static final RecipeType<WeaponCard> TYPE = RecipeType.create("feedback", "weapon_stats", WeaponCard.class);

    public WeaponCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("feedback.jei.weapon"), guiHelper.createDrawableItemStack(new ItemStack(Items.IRON_SWORD)),
                WeaponCard.WIDTH_PX, WeaponCard.HEIGHT_PX, c -> c);
    }
}

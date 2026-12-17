// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.levitation;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.PlateAndRodRecipe;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * One plate and one rod of the same diamagnetic material, anywhere in the grid: one levitation sleeve in that material.
 * Any material whose {@code separation.diamagnetism} is above zero counts.
 */
public class LevitationSleeveRecipe extends PlateAndRodRecipe {

    public LevitationSleeveRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    protected boolean accepts(Material material) {
        return material.separation().diamagnetism() > 0f;
    }

    @Override
    protected ItemStack make(ResourceLocation material) {
        return LevitationSleeveItem.of(material);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.LEVITATION_SLEEVE.get();
    }
}

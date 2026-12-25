// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.crucible;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.PlateAndRodRecipe;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * One plate (the lid) and one rod (its handle) of the same material, anywhere in the grid: one crucible lid in it. Any solid
 * with a service temperature counts: the lid's limit is the material's.
 */
public class CrucibleLidRecipe extends PlateAndRodRecipe {

    public CrucibleLidRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    protected boolean accepts(Material material) {
        return material.thermal().serviceTemperature().isPresent();
    }

    @Override
    protected ItemStack make(ResourceLocation material) {
        return CrucibleLidItem.of(material);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.CRUCIBLE_LID.get();
    }
}

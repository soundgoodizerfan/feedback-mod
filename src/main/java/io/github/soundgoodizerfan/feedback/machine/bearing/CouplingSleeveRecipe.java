// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.bearing;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.PlateAndRodRecipe;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * A plate over a rod of the same metal (the plate is wrapped round the rod): one coupling sleeve in that metal. Any material
 * with a yield strength counts.
 */
public class CouplingSleeveRecipe extends PlateAndRodRecipe {

    public CouplingSleeveRecipe(CraftingBookCategory category) {
        super(category, Layout.PLATE_OVER_ROD);
    }

    @Override
    protected boolean accepts(Material material) {
        return material.mechanical().yieldStrength().isPresent();
    }

    @Override
    protected ItemStack make(ResourceLocation material) {
        return CouplingSleeveItem.of(material);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.COUPLING_SLEEVE.get();
    }
}

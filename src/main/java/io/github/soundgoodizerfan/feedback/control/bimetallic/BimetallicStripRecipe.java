// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.bimetallic;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Two foils of one metal over two foils of another: a bimetallic strip of that pair. No metal is named: any two whose
 * {@code thermal.expansion} differs enough to bend count. Code, not JSON, because the result is made of whatever went in.
 */
public class BimetallicStripRecipe extends CustomRecipe {

    public BimetallicStripRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return read(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Bimetal pair = read(input);
        return pair == null ? ItemStack.EMPTY : pair.stack();
    }

    @Nullable
    private static Bimetal read(CraftingInput input) {
        if (input.width() != 2 || input.height() != 2)
            return null;
        ResourceLocation[] rows = new ResourceLocation[2];
        for (int y = 0; y < 2; y++)
            for (int x = 0; x < 2; x++) {
                var found = Material.find(MaterialIngredient.materialsNow(), input.getItem(x, y)).orElse(null);
                if (found == null || !found.form().equals("foil") || rows[y] != null && !rows[y].equals(found.id()))
                    return null;
                rows[y] = found.id();
            }
        Bimetal pair = new Bimetal(rows[0], rows[1]);
        return pair.tripTu(MaterialIngredient.materialsNow()).isPresent() ? pair : null;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 2 && height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.BIMETALLIC_STRIP.get();
    }
}

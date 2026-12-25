// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import io.github.soundgoodizerfan.feedback.core.fluid.Fluids;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialIngredient;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Down a column: a glass vessel (the bulb and stem), a bucket of the liquid that fills it, a metal plate for the scale to be marked on. No
 * liquid or glass is named: any glass, and any liquid with a melting point, a boiling point and an expansion greater than the glass's, counts.
 * Code, not JSON, because the result is made of whatever went in. The bucket comes back empty.
 */
public class LiquidThermometerRecipe extends CustomRecipe {

    /** A glass the column is drawn from: a bottle is already a bulb and stem, an ingot is a gather to blow one from. */
    private static boolean vessel(String form) {
        return form.equals("bottle") || form.equals("ingot");
    }

    public LiquidThermometerRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return read(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        LiquidThermometer column = read(input);
        return column == null ? ItemStack.EMPTY : column.stack();
    }

    @Nullable
    private static LiquidThermometer read(CraftingInput input) {
        if (input.width() != 1 || input.height() != 3)
            return null;
        var materials = MaterialIngredient.materialsNow();
        var glass = Material.find(materials, input.getItem(0, 0)).orElse(null);
        if (glass == null || !vessel(glass.form()) || glass.material().kind().filter(k -> k == Material.Kind.GLASS).isEmpty())
            return null;
        if (!(input.getItem(0, 1).getItem() instanceof BucketItem))
            return null;
        var held = net.neoforged.neoforge.fluids.FluidUtil.getFluidContained(input.getItem(0, 1));
        if (held.isEmpty())
            return null;
        var fluid = held.get().getFluid();
        // Plain water is the world's own and has no fluid of ours, so it is told by its tag.
        ResourceLocation liquid = Fluids.materialId(materials, fluid)
                .orElse(fluid.is(net.minecraft.tags.FluidTags.WATER) ? io.github.soundgoodizerfan.feedback.Feedback.id("water") : null);
        var plate = Material.find(materials, input.getItem(0, 2)).orElse(null);
        if (liquid == null || plate == null || !plate.form().equals("plate")
                || plate.material().kind().filter(k -> k == Material.Kind.METAL).isEmpty())
            return null;
        LiquidThermometer column = new LiquidThermometer(liquid, glass.id());
        return column.buildable(materials) ? column : null;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 1 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.LIQUID_THERMOMETER.get();
    }
}

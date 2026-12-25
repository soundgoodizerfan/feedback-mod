// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * One plate and one rod of the same material, laid out one way: one result made of that material. Code, not JSON, because the
 * result is made of whatever went in; a subclass says which materials count, what the result is and its {@link Layout}, which
 * alone tells two results of one material apart.
 */
public abstract class PlateAndRodRecipe extends CustomRecipe {

    /** How the two lie in the grid. Side by side takes either order. */
    public enum Layout { ROD_OVER_PLATE, PLATE_OVER_ROD, SIDE_BY_SIDE }

    private final Layout layout;

    protected PlateAndRodRecipe(CraftingBookCategory category, Layout layout) {
        super(category);
        this.layout = layout;
    }

    /** Whether this material may make the result. */
    protected abstract boolean accepts(Material material);

    /** The result in {@code material}. */
    protected abstract ItemStack make(ResourceLocation material);

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return read(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ResourceLocation material = read(input);
        return material == null ? ItemStack.EMPTY : make(material);
    }

    @Nullable
    private ResourceLocation read(CraftingInput input) {
        boolean beside = layout == Layout.SIDE_BY_SIDE;
        if (input.width() != (beside ? 2 : 1) || input.height() != (beside ? 1 : 2))
            return null;
        var materials = MaterialIngredient.materialsNow();
        var first = Material.find(materials, input.getItem(0)).orElse(null);
        var second = Material.find(materials, input.getItem(1)).orElse(null);
        if (first == null || second == null || !first.id().equals(second.id()) || !accepts(first.material()))
            return null;
        boolean plateFirst = first.form().equals("plate") && second.form().equals("rod");
        boolean rodFirst = first.form().equals("rod") && second.form().equals("plate");
        boolean laid = switch (layout) {
            case ROD_OVER_PLATE -> rodFirst;
            case PLATE_OVER_ROD -> plateFirst;
            case SIDE_BY_SIDE -> plateFirst || rodFirst;
        };
        return laid ? first.id() : null;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return layout == Layout.SIDE_BY_SIDE ? width >= 2 : height >= 2;
    }
}

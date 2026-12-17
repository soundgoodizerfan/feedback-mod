// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.jei;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.part.DyeRecipe;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;

import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;

/** A cloth part with a red and a blue dye, the part coming out purple: every part item cycles through, since any of them can be cloth, and a finished bed has its mattress dyed. */
public class DyeCraftingExtension implements ICraftingCategoryExtension<DyeRecipe> {

    @Override
    public void setRecipe(RecipeHolder<DyeRecipe> holder, IRecipeLayoutBuilder builder, ICraftingGridHelper grid, IFocusGroup focuses) {
        List<ItemStack> parts = new ArrayList<>();
        List<ItemStack> outputs = new ArrayList<>();
        List<DyeItem> dyes = List.of((DyeItem) Items.RED_DYE, (DyeItem) Items.BLUE_DYE);
        for (var item : FModular.PARTS) {
            ItemStack part = new ItemStack(item.get());
            part.set(FModular.FILL.get(), GearBuild.Fill.stock(Feedback.id("wool"), "cloth", 1));
            parts.add(part);
            outputs.add(DyeRecipe.dyed(part, dyes));
        }
        // A finished bed too: its mattress takes the dye.
        ItemStack bed = io.github.soundgoodizerfan.feedback.modular.part.BedPool.draw(0L, net.minecraft.world.item.DyeColor.WHITE);
        if (!bed.isEmpty() && DyeRecipe.dyeable(bed)) {
            parts.add(bed);
            outputs.add(DyeRecipe.dyed(bed, dyes));
        }
        grid.createAndSetInputs(builder, List.of(parts, List.of(new ItemStack(Items.RED_DYE)), List.of(new ItemStack(Items.BLUE_DYE))), 2, 2);
        grid.createAndSetOutputs(builder, outputs);
    }

    @Override
    public int getWidth(RecipeHolder<DyeRecipe> holder) {
        return 2;
    }

    @Override
    public int getHeight(RecipeHolder<DyeRecipe> holder) {
        return 2;
    }
}

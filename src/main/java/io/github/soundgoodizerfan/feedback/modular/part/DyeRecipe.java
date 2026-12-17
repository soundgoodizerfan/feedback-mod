// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * One part of a dyeable material, or a finished bed whose mattress is of one, ({@link Material#dyes}: cloth by default) and one or more dyes, in any arrangement -> that part dyed. The mix is
 * leather armour's: each dye pulls the colour toward its own, a part already dyed counts as one more input, so a second dip shifts the first
 * rather than replacing it. Taken from vanilla's {@link DyedItemColor#applyDyes} itself, run on a scratch stack, so the two can never disagree.
 * The result is {@link GearBuild.Fill#dye}, carried by every copy of the part into the tool it is built into.
 */
public class DyeRecipe extends CustomRecipe {

    public DyeRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** The fill this stack's dye lands on: a shaped part's own, or a finished bed's mattress; null when there is none or its material takes no dye. */
    private static GearBuild.Fill target(ItemStack stack) {
        GearBuild.Fill made = stack.get(FModular.FILL.get());
        if (made == null && stack.is(FModular.BED.get())) {
            GearBuild build = stack.get(FModular.BUILD.get());
            made = build == null ? null : build.fill(ModularBed.MATTRESS);
        }
        if (made == null)
            return null;
        Material m = MaterialTable.get().materials().get(made.material());
        return m != null && m.dyes() ? made : null;
    }

    /** Whether {@code stack} is a shaped part, or a finished bed, whose cloth takes dye. */
    public static boolean dyeable(ItemStack stack) {
        return target(stack) != null;
    }

    /** {@code part} dyed by {@code dyes}, mixed as leather armour mixes them; a finished bed has its mattress dyed and is baked again. */
    public static ItemStack dyed(ItemStack part, List<DyeItem> dyes) {
        if (part.is(FModular.BED.get()) && !part.has(FModular.FILL.get())) {
            GearBuild build = part.get(FModular.BUILD.get());
            ItemStack out = part.copyWithCount(1);
            GearBuild.Fill mattress = dyed(build.fill(ModularBed.MATTRESS), dyes);
            return ModularStacks.assemble(out, build.with(ModularBed.MATTRESS, List.of(mattress)), MaterialTable.get().materials()) ? out : part.copyWithCount(1);
        }
        GearBuild.Fill made = part.get(FModular.FILL.get());
        ItemStack out = part.copyWithCount(1);
        out.set(FModular.FILL.get(), dyed(made, dyes));
        return out;
    }

    private static GearBuild.Fill dyed(GearBuild.Fill made, List<DyeItem> dyes) {
        ItemStack scratch = new ItemStack(Items.LEATHER_HELMET);
        if (made.dye() != GearBuild.UNDYED)
            scratch.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new DyedItemColor(made.dye(), false));
        int rgb = DyedItemColor.applyDyes(scratch, dyes).get(net.minecraft.core.component.DataComponents.DYED_COLOR).rgb();
        return made.withDye(rgb);
    }

    /** The part in the grid, or empty when the grid is not exactly one dyeable part and at least one dye; {@code dyes} receives the dyes. */
    private static ItemStack read(CraftingInput input, List<DyeItem> dyes) {
        ItemStack part = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty())
                continue;
            if (s.getItem() instanceof DyeItem dye)
                dyes.add(dye);
            else if (part.isEmpty() && dyeable(s))
                part = s;
            else
                return ItemStack.EMPTY;
        }
        return dyes.isEmpty() ? ItemStack.EMPTY : part;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !read(input, new ArrayList<>()).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        List<DyeItem> dyes = new ArrayList<>();
        ItemStack part = read(input, dyes);
        return part.isEmpty() ? ItemStack.EMPTY : dyed(part, dyes);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.DYE_PART.get();
    }
}

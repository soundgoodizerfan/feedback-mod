// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.part;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.process.MadeOf;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.Measures;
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
 * One part of a dyeable material ({@link Material#dyes}: cloth by default) and one or more dyes, in any arrangement -> that part dyed. The mix is
 * leather armour's: each dye pulls the colour toward its own, a part already dyed counts as one more input, so a second dip shifts the first
 * rather than replacing it. Taken from vanilla's {@link DyedItemColor#applyDyes} itself, run on a scratch stack, so the two can never disagree.
 * The result is {@link Measures#dye}, carried by every copy of the part into the tool it is built into.
 */
public class DyeRecipe extends CustomRecipe {

    public DyeRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** Whether {@code stack} is a shaped part whose material takes dye. */
    public static boolean dyeable(ItemStack stack) {
        MadeOf made = stack.get(FDataComponents.MADE_OF.get());
        if (made == null)
            return false;
        Material m = MaterialTable.get().materials().get(made.material());
        return m != null && m.dyes();
    }

    /** {@code part} dyed by {@code dyes}, mixed as leather armour mixes them. */
    public static ItemStack dyed(ItemStack part, List<DyeItem> dyes) {
        MadeOf made = part.get(FDataComponents.MADE_OF.get());
        ItemStack scratch = new ItemStack(Items.LEATHER_HELMET);
        if (made.measures().dye() != Measures.UNDYED)
            scratch.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new DyedItemColor(made.measures().dye(), false));
        int rgb = DyedItemColor.applyDyes(scratch, dyes).get(net.minecraft.core.component.DataComponents.DYED_COLOR).rgb();
        ItemStack out = part.copyWithCount(1);
        out.set(FDataComponents.MADE_OF.get(), made.withMeasures(made.measures().withDye(rgb)));
        return out;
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

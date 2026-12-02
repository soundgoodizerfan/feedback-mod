// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * An offering that refines a rite: the rite, one of Apothic Enchanting's Warden Tendril or Infused Breath (a thing the deep or the end
 * has soaked in magic), and an amethyst shard (the crystal that rings with it, Feedback's own resonance) give the same rite at higher
 * quality. Never lowers, never past 1. Interop recipe: one item from each mod, each with a job. Items are found by registry id so there is
 * no compile-time dependency.
 */
public class RiteOfferingRecipe extends CustomRecipe {

    /** How much quality one offering adds (placeholder, invented). */
    public static final float GAIN = 0.2f;

    private static final ResourceLocation TENDRIL = ResourceLocation.parse("apothic_enchanting:warden_tendril");
    private static final ResourceLocation BREATH = ResourceLocation.parse("apothic_enchanting:infused_breath");

    public RiteOfferingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return rite(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Rites.Rite rite = rite(input);
        return rite == null ? ItemStack.EMPTY : Rites.of(rite.effect(), rite.quality() + GAIN);
    }

    private static Rites.Rite rite(CraftingInput input) {
        Rites.Rite rite = null;
        boolean offering = false, crystal = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty())
                continue;
            Rites.Rite r = Rites.of(s);
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
            if (r != null && rite == null)
                rite = r;
            else if (!offering && (id.equals(TENDRIL) || id.equals(BREATH)))
                offering = true;
            else if (!crystal && s.is(Items.AMETHYST_SHARD))
                crystal = true;
            else
                return null;
        }
        return rite != null && offering && crystal && rite.quality() < 1f ? rite : null;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.RITE_OFFERING.get();
    }
}

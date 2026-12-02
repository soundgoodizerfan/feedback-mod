// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import io.github.soundgoodizerfan.feedback.potion.PotionState;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FRecipes;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Apotheosis' potion charm from Feedback's bottles (MIT, Shadows-of-Fire, read at {@code 1.21}, commit {@code 84e27e7}: their
 * {@code PotionCharmRecipe} reads {@code potion_contents}, which a Feedback bottle never carries). Blaze powder above and below a row of three
 * bottles of one effect gives a charm of the vanilla potion that effect, at most as strong and long as the bottles, matches. Taken: the
 * pattern and the charm item. Rejected: their recipe class and its serializer. A bottle faded below {@link #MIN_POTENCY} is refused, so a charm
 * is never made of dregs.
 */
public class PotionCharmCraftingRecipe extends CustomRecipe {

    /** The potency a bottle must still hold to be bound into a charm (placeholder, invented). */
    public static final float MIN_POTENCY = 0.75f;

    private static final ResourceLocation CHARM = ResourceLocation.parse("apotheosis:potion_charm");

    public PotionCharmCraftingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return read(input, level) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Holder<Potion> potion = read(input, null);
        var charm = BuiltInRegistries.ITEM.getOptional(CHARM);
        if (potion == null || charm.isEmpty())
            return ItemStack.EMPTY;
        ItemStack out = new ItemStack(charm.get());
        out.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
        return out;
    }

    /** The vanilla potion the three bottles stand for, or null when the grid is not blaze powder over bottles over blaze powder. */
    private static Holder<Potion> read(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3)
            return null;
        PotionState first = null;
        for (int y = 0; y < 3; y++)
            for (int x = 0; x < 3; x++) {
                ItemStack s = input.getItem(x, y);
                if (y != 1) {
                    if (!s.is(Items.BLAZE_POWDER))
                        return null;
                    continue;
                }
                PotionState state = s.get(FDataComponents.POTION_STATE.get());
                if (state == null || state.effect().isEmpty() || level != null && state.potencyNow(level) < MIN_POTENCY)
                    return null;
                if (first == null)
                    first = state;
                else if (!first.effect().equals(state.effect()))
                    return null;
                if (state.amplifier() < first.amplifier() || state.duration() < first.duration())
                    first = state;
            }
        if (first == null)
            return null;
        final PotionState weakest = first;
        Holder<Potion> best = null;
        int bestScore = -1;
        for (Holder<Potion> holder : BuiltInRegistries.POTION.holders().toList()) {
            var effects = holder.value().getEffects();
            if (effects.size() != 1 || effects.get(0).getEffect().value().isInstantenous())
                continue;
            var one = effects.get(0);
            if (!one.getEffect().unwrapKey().map(k -> k.location().equals(weakest.effect().get())).orElse(false)
                    || one.getAmplifier() > weakest.amplifier() || one.getDuration() > weakest.duration())
                continue;
            int score = (one.getAmplifier() + 1) * 100000 + one.getDuration();
            if (score > bestScore) {
                best = holder;
                bestScore = score;
            }
        }
        return best;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return FRecipes.POTION_CHARM.get();
    }
}

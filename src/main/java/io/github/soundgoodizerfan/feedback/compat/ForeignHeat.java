// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.bellows.Blown;

import io.github.soundgoodizerfan.feedback.process.LooseCooking;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Optional;

/** Another mod's pot asking whether it boils: the temperature that reaches it answers, never which block is under it. */
public final class ForeignHeat {

    private ForeignHeat() {
    }

    /** Whether the heat reaching {@code pos} boils water. */
    public static boolean boils(Level level, BlockPos pos) {
        return HeatSource.at(level, pos).value() >= FTuning.POT_BOIL_TU.value();
    }

    /**
     * How fast a pot at {@code pos} boils: nothing at the boiling point of water, rising evenly with the temperature past it, 1 (the mod's own
     * speed) at {@link ForeignHeatTuning#BOIL_REFERENCE_TU}.
     */
    public static float boilRate(Level level, BlockPos pos) {
        float boil = FTuning.POT_BOIL_TU.value();
        return Mth.clamp((HeatSource.at(level, pos).value() - boil) / (ForeignHeatTuning.BOIL_REFERENCE_TU.value() - boil),
                0f, ForeignHeatTuning.BOIL_RATE_MAX);
    }

    /** How many whole steps fall on this count of {@code clock} for work that takes {@code rate} steps a count: spreads a rate evenly over counts. */
    public static int beats(long clock, float rate) {
        return (int) (Mth.lfloor(clock * (double) rate) - Mth.lfloor((clock - 1) * (double) rate));
    }

    /**
     * Whether a pot at {@code pos} hurts the creature in it this tick. Asked every {@code every} ticks, it takes half of them at a
     * {@link #boilRate} of 1 and all of them at 2.
     */
    public static boolean scalds(Level level, BlockPos pos, Entity entity, int every) {
        return entity.tickCount % every == 0 && beats(entity.tickCount / every, boilRate(level, pos) / 2f) > 0;
    }

    /** Another mod's bellows blowing at {@code target}: whatever takes Feedback's air there gets it. */
    public static void blow(Level level, BlockPos target, Mb air, String hook) {
        if (!level.isClientSide && level.getBlockEntity(target) instanceof Blown blown) {
            took(hook);
            blown.addAir(air);
        }
    }

    /**
     * For a mod that turns a world block by looking up a smelting recipe: the answer heat gives instead. A block holds no heat, so it turns
     * only if at {@code at} its item becomes another block (a product, or the ruin past a row's band); else there is no recipe.
     */
    public static Optional<RecipeHolder<SmeltingRecipe>> blockAt(Level level, RecipeInput input, Tu at, String hook) {
        took(hook);
        ItemStack in = input.getItem(0).copyWithCount(1);
        ItemStack out = LooseCooking.instant(level, in, at);
        if (!(out.getItem() instanceof BlockItem) || out.is(in.getItem()))
            return Optional.empty();
        SmeltingRecipe recipe = new SmeltingRecipe("", CookingBookCategory.MISC, Ingredient.of(in.getItem()), new ItemStack(out.getItem()), 0f, 0);
        return Optional.of(new RecipeHolder<>(Feedback.id("heat_stand_in"), recipe));
    }

    /**
     * For a mod whose own furnace looks up a smelting recipe for an item: the answer heat gives. There is a recipe only if the item is something
     * else at {@code at} (a product, or the ruin past a row's band), and its result comes out at that heat.
     */
    public static Optional<net.minecraft.world.item.crafting.AbstractCookingRecipe> smeltsAt(Level level, ItemStack stack, Tu at, String hook) {
        took(hook);
        ItemStack in = stack.copyWithCount(1);
        ItemStack out = LooseCooking.instant(level, in, at);
        if (out.isEmpty() || out.is(in.getItem()))
            return Optional.empty();
        return Optional.of(new SmeltingRecipe("", CookingBookCategory.MISC, Ingredient.of(in.getItem()), out, 0f, 0));
    }

    /**
     * For a mod that swaps a drop by looking up a smelting recipe: the same drop brought to {@code at}, changed only if the thermal rows
     * change it there, and hot either way.
     */
    public static Optional<RecipeHolder<SmeltingRecipe>> dropAt(Level level, RecipeInput input, Tu at, String hook) {
        took(hook);
        ItemStack in = input.getItem(0).copyWithCount(1);
        SmeltingRecipe recipe = new SmeltingRecipe("", CookingBookCategory.MISC, Ingredient.of(in.getItem()),
                LooseCooking.instant(level, in, at), 0f, 0);
        return Optional.of(new RecipeHolder<>(Feedback.id("heat_stand_in"), recipe));
    }

    /** The push a Feedback source does from its own tick, for a foreign block entity made a {@link HeatSource} by mixin. */
    public static void radiate(BlockEntity self) {
        if (self instanceof HeatSource)
            push(self);
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity & HeatSource> void push(BlockEntity self) {
        HeatSource.radiate((T) self);
    }

    /**
     * A foreign block entity that keeps a temperature of its own and is stepped from the mod's static tick: {@code after} is false at the head
     * of the tick (the temperature moves) and true at its tail (the work the temperature allows is let stand).
     */
    public interface Stepped {
        void feedbackStep(boolean after);
    }

    /** Step {@code self} if it keeps a temperature; for a static foreign tick injected with a coerced block entity. */
    public static void step(Object self, boolean after) {
        if (self instanceof Stepped s)
            s.feedbackStep(after);
    }

    /** Debug line for a hook's first use, so the log shows the mixin took. */
    public static void took(String hook) {
        if (SEEN.add(hook))
            Feedback.LOGGER.debug("thermal compat: {} is on Feedback heat", hook);
    }

    private static final java.util.Set<String> SEEN = java.util.concurrent.ConcurrentHashMap.newKeySet();
}

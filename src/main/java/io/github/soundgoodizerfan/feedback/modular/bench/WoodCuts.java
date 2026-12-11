// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What the woodworking table's Saw tab makes of a plank or a log: every crafting
 * recipe whose ingredients are all planks or sticks, so stairs, slabs, doors, fences, signs, boats and bowls are
 * made at the bench and not in the grid, plus a log stripped and a log sawn to planks. A log counts as four
 * planks; a stick as half a plank (two planks make four sticks). The recipe's own result is what comes out.
 *
 * <p>Read off the recipe manager, so a pack's recipes join without a line here; the list depends only on the
 * item put in, and is cached per recipe manager (a reload makes a new one).
 */
public final class WoodCuts {

    /** Planks one log is worth. */
    public static final int LOG_PLANKS = 4;

    /**
     * One thing the saw can make. {@code cost} is in planks (one log, for a strip); {@code strip} marks the log-for-log
     * case, where the input is spent one for one and nothing is left over.
     */
    public record Cut(ItemStack result, int cost, boolean strip, boolean knife) {

        public Cut(ItemStack result, int cost, boolean strip) {
            this(result, cost, strip, false);
        }

        /** Planks one item of {@code in} is worth here. */
        public int per(ItemStack in) {
            return strip || !in.is(ItemTags.LOGS) ? 1 : LOG_PLANKS;
        }

        /** Items of {@code in} one cut spends: whole logs when a log is put in. */
        public int inputs(ItemStack in) {
            int per = per(in);
            return (cost + per - 1) / per;
        }

        /** Planks left over from the last log, returned to the player. */
        public int leftover(ItemStack in) {
            return inputs(in) * per(in) - cost;
        }
    }

    private static final Map<RecipeManager, Map<Item, List<Cut>>> CACHE = new WeakHashMap<>();

    private WoodCuts() {
    }

    /** Strips one piece of leather is cut into (a strip is a third of a piece's volume, `form_type/strip.json`). */
    public static final int STRIPS_PER_LEATHER = 3;

    /** The cuts of {@code in}: empty unless it is a plank, a log or a piece of leather (cut with a knife into strips, the cord form). */
    public static List<Cut> of(Level level, ItemStack in) {
        if (in.isEmpty())
            return List.of();
        if (!(in.is(ItemTags.PLANKS) || in.is(ItemTags.LOGS)))
            return strips(in);
        synchronized (CACHE) {
            return CACHE.computeIfAbsent(level.getRecipeManager(), m -> new java.util.HashMap<>())
                    .computeIfAbsent(in.getItem(), item -> build(level, new ItemStack(item)));
        }
    }

    /** A piece of a material's `leather` form cut to its `strip` form, a knife's work; empty for anything else. */
    private static List<Cut> strips(ItemStack in) {
        return io.github.soundgoodizerfan.feedback.process.MaterialIngredient.locate(in.getItem())
                .filter(l -> l.form().equals("leather"))
                .flatMap(l -> l.material().item(l.id(), "strip"))
                .map(strip -> List.of(new Cut(new ItemStack(strip, STRIPS_PER_LEATHER), 1, false, true))).orElse(List.of());
    }

    /** The plank a log saws to: what vanilla's own one-ingredient planks recipe for it makes. */
    public static Optional<Item> planksOf(Level level, ItemStack log) {
        for (RecipeHolder<CraftingRecipe> r : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            ItemStack out = r.value().getResultItem(level.registryAccess());
            if (out.is(ItemTags.PLANKS) && single(r.value().getIngredients()) != null && single(r.value().getIngredients()).test(log))
                return Optional.of(out.getItem());
        }
        return Optional.empty();
    }

    /**
     * Shavings a sawn {@code inputs} of {@code in} sheds: the saw blade's kerf (its thickness against the default one) times
     * {@link io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning#SAW_SHAVINGS_PER_KERF} per log or plank spent. A
     * thinner blade wastes less wood and bends more; 0 for a saw that has no blade or no thickness.
     */
    public static int kerfShavings(ItemStack saw, ItemStack in, int inputs, Level level) {
        var build = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(saw);
        if (build == null)
            return 0;
        var data = io.github.soundgoodizerfan.feedback.modular.schema.GearData.on(level);
        for (var fill : build.fills()) {
            var view = io.github.soundgoodizerfan.feedback.modular.schema.GearBake.View.of(fill, data);
            if (view != null && view.axes().containsKey("thickness"))
                return Math.round(view.axis("thickness") * io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.SAW_SHAVINGS_PER_KERF * inputs);
        }
        return 0;
    }

    /** The shavings of the wood {@code in} is: its own species' if it is a timber material, else the generic wood's. */
    public static Optional<Item> shavingOf(ItemStack in) {
        var located = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.locate(in.getItem())
                .filter(l -> l.material().traits().contains(io.github.soundgoodizerfan.feedback.process.Material.Trait.WOODY));
        if (located.isPresent())
            return located.get().material().item(located.get().id(), "shaving");
        ResourceLocation wood = io.github.soundgoodizerfan.feedback.Feedback.id("wood");
        var material = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow().get(wood);
        return material == null ? Optional.empty() : material.item(wood, "shaving");
    }

    private static Ingredient single(List<Ingredient> all) {
        List<Ingredient> some = all.stream().filter(i -> !i.isEmpty()).toList();
        return some.size() == 1 ? some.get(0) : null;
    }

    private static List<Cut> build(Level level, ItemStack in) {
        boolean log = in.is(ItemTags.LOGS);
        ItemStack plank = in;
        List<Cut> out = new ArrayList<>();
        if (log) {
            Optional<Item> planks = planksOf(level, in);
            if (planks.isEmpty())
                return List.of();
            plank = new ItemStack(planks.get());
            stripped(in.getItem()).ifPresent(s -> out.add(new Cut(new ItemStack(s), 1, true)));
            out.add(new Cut(new ItemStack(planks.get(), LOG_PLANKS), LOG_PLANKS, false));
        }
        Set<Item> seen = new HashSet<>();
        out.forEach(c -> seen.add(c.result().getItem()));
        ItemStack stick = new ItemStack(Items.STICK);
        for (RecipeHolder<CraftingRecipe> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe r = holder.value();
            ItemStack result = r.getResultItem(level.registryAccess());
            if (result.isEmpty() || result.is(ItemTags.PLANKS))
                continue;
            int halves = 0;
            boolean usesPlanks = false, ok = true, any = false;
            for (Ingredient i : r.getIngredients()) {
                if (i.isEmpty())
                    continue;
                any = true;
                if (i.test(plank)) {
                    halves += 2;
                    usesPlanks = true;
                } else if (i.test(stick))
                    halves++;
                else {
                    ok = false;
                    break;
                }
            }
            if (ok && any && usesPlanks && seen.add(result.getItem()))
                out.add(new Cut(result.copy(), (halves + 1) / 2, false));
        }
        return List.copyOf(out);
    }

    /**
     * The stripped form of a log or wood block, if there is one: the same id with {@code stripped_} in front, which is
     * how vanilla and the mods that follow it name them.
     * shortcut: by name; vanilla's strippables map is protected, and an addon that names its own differently is not found, until one asks.
     */
    private static Optional<Item> stripped(Item log) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(log);
        if (id.getPath().startsWith("stripped_"))
            return Optional.empty();
        return BuiltInRegistries.ITEM.getOptional(id.withPath("stripped_" + id.getPath())).filter(i -> i != Items.AIR);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.station.StationAdapters;
import com.aetherianartificer.townstead.work.station.StationSupplies;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.machine.stockpot.StockpotBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.item.ModularSpoon;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import io.github.soundgoodizerfan.feedback.process.VillagerLoad;
import org.jetbrains.annotations.Nullable;

/**
 * A villager at the stockpot, making one village stew: a bucket of water (the empty bucket goes back to storage) and up to six wholesome foods from
 * village storage, at least one meat or fish if there is any, different kinds before repeats. They stir and skim while it cooks if there is a spoon in
 * storage (it wears as a player's does), and ladle a meal into a bowl per serving until the pot is empty. With no spoon the stew is just cooked
 * without care. If the fire under the pot is a Feedback fire that has gone out, the cook feeds it first, or leaves the pot alone.
 *
 * <p>Taken from Townstead: the passive station contract with one inline produce line (water bucket plus bowls to a meal). Rejected: fixed food inputs
 * in that line, since which foods go in is the cook's choice from what the village has.
 */
final class StockpotStationAdapter implements StationAdapters.Adapter {

    static final String NAME = "feedback:stockpot";

    private static final TagKey<Item> MEAT = TagKey.create(Registries.ITEM, Feedback.id("village/stew_meat"));
    private static final TagKey<Item> PLANTS = TagKey.create(Registries.ITEM, Feedback.id("village/stew_plants"));

    /** A stew is a pot of water and up to six foods (the pot's own limit). */
    private static final int FOODS = 6;
    private static final float DONE = 0.99f;
    private static final float BURNT = 0.5f;
    private static final float SCUM_AT = 0.1f;

    static void register() {
        StationAdapters.register(NAME, new StockpotStationAdapter());
    }

    private static @Nullable StockpotBlockEntity pot(ServerLevel level, BlockPos anchor) {
        return level.getBlockEntity(anchor) instanceof StockpotBlockEntity pot ? pot : null;
    }

    /** Whether the pot holds a stew: food in water, or food that boiled dry and burnt. */
    private static boolean stew(StockpotBlockEntity pot) {
        return pot.items() > 0 && (pot.water() > 0f || pot.charred() > 0f);
    }

    /** A stew a villager made: the only kind a cook ladles. A pot a player added to is the player's and is left alone. */
    private static boolean mine(StockpotBlockEntity pot) {
        return stew(pot) && VillagerLoad.is(pot, 0);
    }

    @Override
    public int capacity(ServerLevel level, BlockPos anchor, WorkstationDef def) {
        StockpotBlockEntity pot = pot(level, anchor);
        return pot != null && pot.volume() <= 0f && pot.items() == 0 ? 1 : 0;
    }

    @Override
    public StationAdapters.StationPhase phase(ServerLevel level, BlockPos anchor, WorkstationDef def, @Nullable DiscoveredRecipe recipe) {
        StockpotBlockEntity pot = pot(level, anchor);
        if (pot == null)
            return StationAdapters.StationPhase.FOREIGN;
        if (pot.volume() <= 0f && pot.items() == 0) {
            VillagerHands.release(anchor);
            VillagerLoad.clear(pot, 0);
            return StationAdapters.StationPhase.IDLE;
        }
        if (!mine(pot))
            return StationAdapters.StationPhase.FOREIGN;
        if (pot.cook() >= DONE || pot.charred() >= BURNT)
            return StationAdapters.StationPhase.READY;
        tend(level, pot, anchor);
        return StationAdapters.StationPhase.WORKING;
    }

    /** The tender stirs, and skims scum off, if they hold a spoon. */
    private static void tend(ServerLevel level, StockpotBlockEntity pot, BlockPos anchor) {
        VillagerEntityMCA who = VillagerHands.due(level, anchor);
        if (who == null)
            return;
        // A player's spoon wears by time held; one use per POT_STIR_WEAR_TICKS here too, and the fire gets a look as often.
        boolean beat = VillagerHands.beat(level, anchor, io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.POT_STIR_WEAR_TICKS);
        if (beat)
            VesselFuel.stokeBelow(level, who, anchor);
        ItemStack spoon = VillagerHands.tool(who, FTags.SPOON);
        if (spoon.isEmpty())
            return;
        pot.stir(ModularSpoon.stir(spoon));
        if (beat)
            VillagerHands.wear(who, spoon);
        if (pot.scum() > SCUM_AT && pot.skim(ModularSpoon.scoop(spoon)))
            VillagerHands.wear(who, spoon);
        TownsteadCompat.applied("villagers stir and skim the stockpot");
    }

    @Override
    public boolean insert(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        StockpotBlockEntity pot = pot(level, anchor);
        if (pot == null || pot.volume() > 0f || pot.items() > 0)
            return false;
        if (!VesselFuel.stokeBelow(level, villager, anchor))
            return false;
        if (villager.getInventory().countItem(Items.WATER_BUCKET) <= 0)
            return false;
        Set<Long> bounds = VillagerHands.bounds(level, villager);
        // Meat or fish first (any there is), then different plants and grains before repeats.
        int meat = StationSupplies.pullDistinct(level, villager, MEAT, 2, anchor, bounds);
        int plants = StationSupplies.pullDistinct(level, villager, PLANTS, FOODS - meat, anchor, bounds);
        // Few kinds in storage: fill the pot with more of whatever there is.
        if (meat + plants < FOODS)
            StationSupplies.pullMatching(level, villager, s -> (s.is(PLANTS) || s.is(MEAT)) && wholesome(level, s), FOODS - meat - plants, anchor, bounds);
        List<ItemStack> foods = pick(level, villager);
        if (foods.isEmpty())
            return false;
        // A spoon only makes it better: no spoon in storage, no stirring.
        VillagerHands.fetchTool(level, villager, FTags.SPOON, anchor);
        ItemStack bucket = VillagerHands.takeOne(villager, s -> s.is(Items.WATER_BUCKET));
        if (bucket.isEmpty() || !pot.addWater(1000f)) {
            VillagerHands.give(villager, bucket);
            foods.forEach(f -> VillagerHands.give(villager, f));
            return false;
        }
        VillagerHands.give(villager, new ItemStack(Items.BUCKET));
        for (ItemStack food : foods) {
            var entry = Cooking.find(level, food);
            if (entry.isEmpty() || !pot.addFood(food, entry.get()))
                VillagerHands.give(villager, food);
        }
        VillagerLoad.mark(pot, 0);
        VillagerHands.tender(anchor, villager);
        TownsteadCompat.applied("villagers cook village stew");
        return true;
    }

    /** A food the pot takes that has not gone rotten. */
    private static boolean wholesome(ServerLevel level, ItemStack stack) {
        return Cooking.find(level, stack).filter(e -> Cooking.spoilage(Cooking.current(stack, e, level, AmbientTable.at(level).value())) < 2).isPresent();
    }

    /** One of each kind first, a meat to begin with, then repeats: up to six pieces from what the villager carries. */
    private static List<ItemStack> pick(ServerLevel level, VillagerEntityMCA villager) {
        List<ItemStack> picked = new ArrayList<>(FOODS);
        Set<Item> used = new HashSet<>();
        for (int n = 0; n < FOODS; n++) {
            ItemStack p = n == 0 ? VillagerHands.takeOne(villager, s -> s.is(MEAT) && wholesome(level, s)) : ItemStack.EMPTY;
            if (p.isEmpty())
                p = VillagerHands.takeOne(villager, s -> (s.is(MEAT) || s.is(PLANTS)) && !used.contains(s.getItem()) && wholesome(level, s));
            if (p.isEmpty())
                p = VillagerHands.takeOne(villager, s -> (s.is(MEAT) || s.is(PLANTS)) && wholesome(level, s));
            if (p.isEmpty())
                break;
            used.add(p.getItem());
            picked.add(p);
        }
        return picked;
    }

    @Override
    public boolean collect(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return ladle(level, villager, anchor);
    }

    @Override
    public boolean collectAvailable(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def) {
        return ladle(level, villager, anchor);
    }

    /** A meal into a bowl per serving until the pot is empty, then the spoon, the empty bucket and the spare bowls go back to storage. */
    private static boolean ladle(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor) {
        StockpotBlockEntity pot = pot(level, anchor);
        if (pot == null || !mine(pot) || pot.cook() < DONE && pot.charred() < BURNT)
            return false;
        boolean any = false;
        while (pot.servings() > 0) {
            ItemStack bowl = VillagerHands.takeOne(villager, s -> s.is(FTags.LADLE_CONTAINERS));
            // The pot can hold a serving more than the recipe's bowls: fetch another, or leave the rest in the pot until there is one.
            if (bowl.isEmpty() && StationSupplies.pullMatching(level, villager, s -> s.is(FTags.LADLE_CONTAINERS), 1, anchor, VillagerHands.bounds(level, villager)) > 0)
                bowl = VillagerHands.takeOne(villager, s -> s.is(FTags.LADLE_CONTAINERS));
            if (bowl.isEmpty())
                break;
            ItemStack meal = pot.ladle(bowl);
            if (meal.isEmpty()) {
                VillagerHands.give(villager, bowl);
                break;
            }
            VillagerHands.give(villager, meal);
            any = true;
        }
        if (pot.volume() <= 0f && pot.items() == 0) {
            VillagerHands.release(anchor);
            VillagerHands.returnTool(level, villager, FTags.SPOON, anchor);
            for (int n = 0; n < 16; n++) {
                VillagerHands.store(level, villager, VillagerHands.takeOne(villager, x -> x.is(Items.BUCKET)), anchor);
                VillagerHands.store(level, villager, VillagerHands.takeOne(villager, x -> x.is(FTags.LADLE_CONTAINERS)), anchor);
            }
        }
        return any;
    }

    @Override
    public boolean hasPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        StockpotBlockEntity pot = pot(level, anchor);
        return pot != null && mine(pot) && pot.cook() < DONE;
    }

    @Override
    public boolean matchesPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return hasPendingInputs(level, anchor, def, recipe);
    }
}

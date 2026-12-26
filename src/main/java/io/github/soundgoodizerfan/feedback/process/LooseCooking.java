// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * A hot stack cooks wherever it is: on the ground, in a pocket, in a chest. Nothing is ticked for it. The share cooked is worked out from
 * the {@link ItemHeat} stamp and the straight-line cooling whenever the stack is re-stamped or handled ({@link #bank}); the item itself
 * changes only when something that can swap it handles it ({@link #apply}: a dropped item, a player's inventory or open container, a heat
 * source pushing into a container). Only one-item-in, one-item-out thermal rows (cooking recipes included) and food run loose; melts,
 * reactions, gassed, airless, stirred and cooling-only rows need a vessel.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class LooseCooking {

    /** Segments the cooling curve is summed in: enough that a row's band edge is found within a few ticks of a normal cooldown. */
    private static final int STEPS = 24;
    /** How often a dropped item is looked at, in ticks. */
    private static final int DROP_INTERVAL = 10;

    private LooseCooking() {
    }

    private static boolean runsLoose(ThermalProcess row) {
        return row.inputs().size() == 1 && !row.isReaction() && !row.airless() && !row.requireCooling() && !row.hasFluidResult()
                && !row.result().isEmpty() && row.atmosphere().isEmpty() && row.rabble().isEmpty() && row.fire().isEmpty();
    }

    /** The row {@code stack} runs loose at {@code peak}: an authored one first, else a cooking recipe's; null when none. */
    private static ThermalProcess row(Level level, ItemStack stack, Tu peak) {
        ThermalProcess best = best(ThermalProcessTable.get().entries(), stack, peak);
        return best != null ? best : best(VanillaFallback.rowsFor(level, stack), stack, peak);
    }

    private static ThermalProcess best(List<ThermalProcess> rows, ItemStack stack, Tu peak) {
        ThermalProcess best = null;
        float bestSuit = -1f;
        for (ThermalProcess row : rows)
            if (runsLoose(row) && row.inputs().get(0).test(stack)) {
                float suit = row.suitability(peak);
                if (suit > bestSuit) {
                    best = row;
                    bestSuit = suit;
                }
            }
        return best;
    }

    private static String key(ThermalProcess row) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(row.result().getItem()).toString();
    }

    /** The row {@code stack} runs loose that makes {@code made}, or null. */
    private static ThermalProcess making(Level level, ItemStack stack, String made) {
        for (List<ThermalProcess> rows : List.of(ThermalProcessTable.get().entries(), VanillaFallback.rowsFor(level, stack)))
            for (ThermalProcess row : rows)
                if (runsLoose(row) && row.inputs().get(0).test(stack) && key(row).equals(made))
                    return row;
        return null;
    }

    /**
     * What {@code stack} is the moment it is brought to {@code at}, for something that heats in one go: the loose row's product (or its
     * ruin past the band), a food's cooked item, else the stack as it was. The result carries that temperature; {@code stack} is not changed.
     */
    public static ItemStack instant(Level level, ItemStack stack, Tu at) {
        if (stack.isEmpty())
            return stack;
        ItemStack out = null;
        var food = Cooking.findCookable(level, stack);
        if (food.isPresent()) {
            if (at.value() >= FTuning.FOOD_COOK_TU.value() && food.get().cooked().isPresent())
                out = cookedThrough(stack, food.get(), level);
        } else {
            ThermalProcess row = row(level, stack, at);
            if (row != null && (row.spoilsAt(at) || row.suitability(at) > 0f)) {
                ItemStack made = row.spoilsAt(at) ? Failure.ruined(row, stack) : row.result().copy();
                if (!made.isEmpty())
                    out = made.copyWithCount(Math.min(made.getCount() * stack.getCount(), made.getMaxStackSize()));
            }
        }
        if (out == null)
            out = stack.copy();
        ItemHeat.set(out, at, level);
        return out;
    }

    /** {@code stack} as its cooked food, done in one go: a plain new item, or slices of it freshly done. */
    private static ItemStack cookedThrough(ItemStack stack, Cooking.Entry entry, Level level) {
        var cooked = entry.cooked().get();
        if (FoodCut.of(stack) == null)
            return new ItemStack(cooked, stack.getCount());
        ItemStack out = FoodCut.become(stack, cooked);
        FoodState fresh = Cooking.fresh(entry, level);
        FoodState done = new FoodState(1f, fresh.moisture(), 0f, fresh.toxin(), 0f, 0f, fresh.stamp(), fresh.tempTu(), 0f, 0f);
        out.set(FDataComponents.FOOD_STATE.get(), done);
        out.remove(FDataComponents.LOOSE_COOK.get());
        Cooking.apply(out, entry, done);
        return out;
    }

    /**
     * What an attentive worker gets from one of {@code stack} with a fire no hotter than {@code limit}: the product of a plain item row
     * whose temperature it can reach, or a food cooked. Nothing is spoiled, since the worker watches it. Empty when out of reach.
     */
    public static ItemStack minded(Level level, ItemStack stack, Tu limit) {
        if (stack.isEmpty())
            return ItemStack.EMPTY;
        var food = Cooking.findCookable(level, stack);
        if (food.isPresent())
            return limit.value() >= FTuning.FOOD_COOK_TU.value() && food.get().cooked().isPresent() && FoodCut.food(stack) != food.get().cooked().get()
                    ? cookedThrough(stack.copyWithCount(1), food.get(), level) : ItemStack.EMPTY;
        for (List<ThermalProcess> rows : List.of(ThermalProcessTable.get().entries(), VanillaFallback.rowsFor(level, stack)))
            for (ThermalProcess row : rows)
                if (runsLoose(row) && row.inputs().get(0).test(stack) && row.minTemperature().value() <= limit.value())
                    return row.result().copy();
        return ItemStack.EMPTY;
    }

    /** Every input an authored plain item row takes, for a worker that picks things up. */
    public static List<net.minecraft.world.item.crafting.Ingredient> looseInputs() {
        return ThermalProcessTable.get().entries().stream().filter(LooseCooking::runsLoose).map(row -> row.inputs().get(0)).toList();
    }

    /** Counts what {@code stack} has cooked since its stamp, or since it was last counted, up to now. Server only; never changes the item. */
    public static void bank(ItemStack stack, Level level) {
        if (level.isClientSide || stack.isEmpty())
            return;
        Float stamped = stack.get(FDataComponents.TEMPERATURE.get());
        if (stamped == null)
            return;
        long now = level.getGameTime();
        long heatedAt = stack.getOrDefault(FDataComponents.HEATED_AT.get(), now);
        LooseCook had = stack.get(FDataComponents.LOOSE_COOK.get());
        long from = had == null ? heatedAt : Math.max(heatedAt, had.until());
        if (now <= from)
            return;
        TuRate rate = ItemHeat.coolingRate(stack);
        Tu ambient = AmbientTable.at(level);
        Tu start = new Tu(stamped);
        var food = Cooking.findCookable(level, stack);
        if (food.isPresent()) {
            long hot = hotTicks(start, FTuning.FOOD_COOK_TU, rate, from - heatedAt, now - from);
            if (hot > 0) {
                int steps = (int) Math.min(STEPS, hot);
                float span = (float) hot / steps;
                for (int i = 0; i < steps; i++)
                    Cooking.warm(stack, food.get(), Heat.cooled(start, from - heatedAt + span * (i + 0.5f), rate, ambient), span, level);
                // A food keeps its progress in its own state, so the stamp moves up to now and no share is left to part it from its twins.
                stack.set(FDataComponents.TEMPERATURE.get(), Heat.cooled(start, now - heatedAt, rate, ambient).value());
                stack.set(FDataComponents.HEATED_AT.get(), now);
                var cooked = food.get().cooked();
                if (cooked.isPresent() && FoodCut.food(stack) != cooked.get() && Cooking.state(stack, food.get()).cook() >= 1f)
                    stack.set(FDataComponents.LOOSE_COOK.get(), new LooseCook(1f, stamped, now, ""));
            }
            return;
        }
        Tu peak = Heat.cooled(start, from - heatedAt, rate, ambient);
        if (had != null && had.done() >= 1f)
            return;
        ThermalProcess row = row(level, stack, peak);
        // Too cold to prefer any row: the one already being worked is the one that slips back.
        if (had != null && (row == null || row.suitability(peak) <= 0f)) {
            ThermalProcess worked = making(level, stack, had.made());
            row = worked != null ? worked : row;
        }
        if (row == null)
            return;
        if (had != null && !had.made().equals(key(row)))
            had = null;
        long hot = hotTicks(start, row.minTemperature(), rate, from - heatedAt, now - from);
        float done = had == null ? 0f : had.done();
        float best = had == null ? 0f : had.peak();
        float required = row.requiredFor(List.of(stack));
        if (hot > 0) {
            int steps = (int) Math.min(STEPS, hot);
            float span = (float) hot / steps;
            for (int i = 0; i < steps && done < 1f; i++) {
                Tu at = Heat.cooled(start, from - heatedAt + span * (i + 0.5f), rate, ambient);
                if (row.spoilsAt(at)) {
                    done = 1f;
                    best = Math.max(best, at.value());
                    break;
                }
                float suit = ProcessRun.limited(row, row.suitability(at), -rate.tuPerTick());
                if (required <= 0f ? row.inBand(at) : suit > 0f) {
                    done = required <= 0f ? 1f : Math.min(1f, done + suit * span / required);
                    best = Math.max(best, at.value());
                }
            }
        }
        // As in a vessel, a hold that is not being fed slips back.
        if (done < 1f && required > 0f)
            done = Math.max(0f, done - (now - from - hot) * FTuning.TPU_DECAY_PER_TICK / required);
        if (done <= 0f)
            stack.remove(FDataComponents.LOOSE_COOK.get());
        else
            stack.set(FDataComponents.LOOSE_COOK.get(), new LooseCook(done, best, now, key(row)));
    }

    /** Before two stacks merge: both take the lesser share cooked, as item history that stacks takes the worst. */
    public static void level(ItemStack a, ItemStack b, Level level) {
        bank(a, level);
        bank(b, level);
        LooseCook left = a.get(FDataComponents.LOOSE_COOK.get());
        LooseCook right = b.get(FDataComponents.LOOSE_COOK.get());
        if (left == null || right == null || !left.made().equals(right.made())) {
            a.remove(FDataComponents.LOOSE_COOK.get());
            b.remove(FDataComponents.LOOSE_COOK.get());
            return;
        }
        LooseCook less = left.done() <= right.done() ? left : right;
        LooseCook both = new LooseCook(less.done(), less.peak(), level.getGameTime(), less.made());
        a.set(FDataComponents.LOOSE_COOK.get(), both);
        b.set(FDataComponents.LOOSE_COOK.get(), both);
    }

    /** Of the {@code length} ticks that start {@code offset} ticks after the stamp, how many the stack spent above {@code floor}. */
    private static long hotTicks(Tu start, Tu floor, TuRate rate, long offset, long length) {
        if (start.value() <= floor.value())
            return 0;
        if (rate.tuPerTick() <= 0f)
            return length;
        return Math.max(0, Math.min(length, (long) Heat.ticksAbove(start, floor, rate) - offset));
    }

    /**
     * Banks, then swaps a finished stack for what it became. Returns {@code stack} itself when nothing changed; else the stacks to put in
     * its place (more than one only when the product no longer fits one stack).
     */
    public static List<ItemStack> apply(ItemStack stack, Level level) {
        List<ItemStack> same = List.of(stack);
        if (level.isClientSide || stack.isEmpty()
                || !stack.has(FDataComponents.TEMPERATURE.get()) && !stack.has(FDataComponents.LOOSE_COOK.get()))
            return same;
        bank(stack, level);
        LooseCook cook = stack.get(FDataComponents.LOOSE_COOK.get());
        if (cook == null)
            return same;
        var food = Cooking.findCookable(level, stack);
        if (food.isPresent()) {
            var cooked = food.get().cooked();
            var state = Cooking.state(stack, food.get());
            if (state.cook() < 1f || cooked.isEmpty() || FoodCut.food(stack) == cooked.get()) {
                stack.remove(FDataComponents.LOOSE_COOK.get());
                return same;
            }
            ItemStack out = FoodCut.become(stack, cooked.get());
            out.remove(FDataComponents.LOOSE_COOK.get());
            Cooking.apply(out, food.get(), state);
            return List.of(out);
        }
        if (cook.done() < 1f)
            return same;
        Tu peak = cook.peakTu();
        ThermalProcess row = making(level, stack, cook.made());
        if (row == null) {
            stack.remove(FDataComponents.LOOSE_COOK.get());
            return same;
        }
        ItemStack made = row.spoilsAt(peak) ? Failure.ruined(row, stack) : row.result().copy();
        if (made.isEmpty())
            return same;
        int total = made.getCount() * stack.getCount();
        Tu now = ItemHeat.get(stack, level);
        List<ItemStack> out = new ArrayList<>();
        while (total > 0) {
            ItemStack part = made.copyWithCount(Math.min(total, made.getMaxStackSize()));
            total -= part.getCount();
            ItemHeat.set(part, now, level);
            out.add(part);
        }
        return out;
    }

    @SubscribeEvent
    public static void onDropTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity drop) || drop.level().isClientSide || drop.tickCount % DROP_INTERVAL != 0)
            return;
        ItemStack stack = drop.getItem();
        List<ItemStack> out = apply(stack, drop.level());
        if (out.size() == 1 && out.get(0) == stack)
            return;
        drop.setItem(out.get(0));
        for (int i = 1; i < out.size(); i++)
            drop.level().addFreshEntity(new ItemEntity(drop.level(), drop.getX(), drop.getY(), drop.getZ(), out.get(i)));
    }
}

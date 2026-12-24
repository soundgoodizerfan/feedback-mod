// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.recipe.RecipeIngredient;
import com.aetherianartificer.townstead.work.recipe.RecipeTypeSources;
import com.aetherianartificer.townstead.work.recipe.StationType;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselBlock;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselKind;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;
import io.github.soundgoodizerfan.feedback.process.VanillaFallback;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * The jobs a villager may give a vessel besides cooking food: a single input that comes out as a solid item (brick, glass, charcoal, a dried or
 * cured thing) in this vessel's heat and air. A row whose result is a melt, a reaction, an electrolysis, a quench, a dip or a coat is not one:
 * that is a player's judgement, not a villager's. Read from the thermal rows themselves, never from item ids.
 *
 * <p>Taken from Townstead: the recipe-type reader seam ({@code RecipeTypeSources}), under a key that is no real recipe type so the rows are ours
 * alone. Rejected: reading the vanilla smelting recipes, which would send ore to a melt the villager cannot judge.
 */
final class VesselRows {

    /** The fake recipe type the smelting definitions name. */
    static final ResourceLocation TYPE = Feedback.id("vessel_smelting");

    private VesselRows() {
    }

    static void register() {
        RecipeTypeSources.register(TYPE, VesselRows::discover);
    }

    /** Rows rebuilt when the recipes or thermal table reload. */
    private static Object builtFor;
    private static Object builtTable;
    private static List<ThermalProcess> rows = List.of();
    private static Set<Item> outputs = Set.of();

    private static synchronized void ensure(ServerLevel level) {
        var table = ThermalProcessTable.get().entries();
        var manager = level.getRecipeManager();
        if (manager == builtFor && table == builtTable)
            return;
        builtFor = manager;
        builtTable = table;
        List<ThermalProcess> all = new ArrayList<>();
        Set<Item> out = new HashSet<>();
        for (ThermalProcess row : concat(table, VanillaFallback.allRows(level))) {
            if (!solidJob(row))
                continue;
            all.add(row);
            out.add(row.result().getItem());
        }
        rows = List.copyOf(all);
        outputs = Set.copyOf(out);
    }

    private static List<ThermalProcess> concat(List<ThermalProcess> a, List<ThermalProcess> b) {
        List<ThermalProcess> all = new ArrayList<>(a.size() + b.size());
        all.addAll(a);
        all.addAll(b);
        return all;
    }

    /** A row a villager may run: one input, a solid item out, nothing but heat (and air) doing the work. */
    private static boolean solidJob(ThermalProcess row) {
        return row.inputs().size() == 1 && !row.hasFluidResult() && !row.result().isEmpty() && !row.isReaction() && row.atmosphere().isEmpty()
                && row.rabble().isEmpty() && row.phase().isEmpty() && !row.quench() && row.dip().isEmpty() && row.electrolysis().isEmpty()
                && row.freeze().isEmpty() && row.fire().isEmpty();
    }

    static boolean runsIn(ThermalProcess row, VesselKind kind) {
        return row.minTemperature().value() <= kind.ceilingTu() && (kind.sealed() || !row.airless());
    }

    /**
     * The solid job {@code stack} is the input of in a vessel of {@code kind}, or null: the first that fits, in table order, and that the vessel would
     * not pass over for a melt of the same input at the job's own heat.
     */
    static @Nullable ThermalProcess jobFor(ServerLevel level, ItemStack stack, VesselKind kind) {
        if (stack.isEmpty())
            return null;
        ensure(level);
        for (ThermalProcess row : rows)
            if (runsIn(row, kind) && row.inputs().get(0).test(stack)
                    && ThermalProcessTable.get().findSingle(level, stack, row.optimalTemperature(), kind.sealed()).filter(VesselRows::solidJob).isPresent())
                return row;
        return null;
    }

    /** Whether any vessel's solid job makes {@code stack}'s item. */
    static boolean isOutput(ServerLevel level, ItemStack stack) {
        ensure(level);
        return outputs.contains(stack.getItem());
    }

    static @Nullable VesselKind kindOf(Block block) {
        return block instanceof ThermalVesselBlock vessel ? vessel.getKind() : null;
    }

    /** The recipes of one definition: every solid job the coolest vessel among its blocks can run. */
    private static List<DiscoveredRecipe> discover(ServerLevel level, WorkstationDef def) {
        VesselKind kind = null;
        for (ResourceLocation id : def.blocks()) {
            VesselKind k = kindOf(BuiltInRegistries.BLOCK.get(id));
            if (k != null && (kind == null || k.ceilingTu() < kind.ceilingTu()))
                kind = k;
        }
        if (kind == null)
            return List.of();
        ensure(level);
        List<DiscoveredRecipe> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (ThermalProcess row : rows) {
            if (!runsIn(row, kind))
                continue;
            List<ResourceLocation> ids = new ArrayList<>();
            for (ItemStack option : row.inputs().get(0).getItems())
                if (jobFor(level, option, kind) == row)
                    ids.add(BuiltInRegistries.ITEM.getKey(option.getItem()));
            if (ids.isEmpty())
                continue;
            ResourceLocation output = BuiltInRegistries.ITEM.getKey(row.result().getItem());
            String key = ids + ">" + output;
            if (!seen.add(key))
                continue;
            // shortcut: a fixed first wait; the vessel's own hold is in heat, not ticks, so the engine polls from here until the slot has turned; read the hold if that wastes visits.
            int ticks = 100;
            out.add(new DiscoveredRecipe(Feedback.id("vessel/" + Integer.toHexString(key.hashCode())), StationType.PASSIVE_STATION, 1, output,
                    Math.max(1, row.result().getCount()), ticks, false, null, 0, List.of(new RecipeIngredient(List.copyOf(ids), 1)), false, false, null));
        }
        return out;
    }
}

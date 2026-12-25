// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.List;

import com.aetherianartificer.townstead.supply.SupplyLines;
import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.recipe.RecipeIngredient;
import com.aetherianartificer.townstead.work.station.StationAdapters;
import com.aetherianartificer.townstead.work.station.StationProtocols;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.machine.bellows.HandBellowsBlock;
import io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselBlockEntity;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselKind;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import io.github.soundgoodizerfan.feedback.process.VillagerLoad;
import org.jetbrains.annotations.Nullable;

/**
 * A villager at a thermal vessel: a pair of hands that loads one raw piece, fuels the fire if the fuel slot is empty, pumps a hand bellows beside
 * it when it is too cool for the job, and takes a piece out when it is done. The vessel itself knows nothing about villagers or recipes.
 *
 * <p>A slot is done when its food has passed raw ({@link Cooking#doneness}), or, for anything else, when it has turned into the output of a
 * known job. Raw input still in a slot is work in progress. A workpiece that is neither (a player's) is foreign and never touched, and a melt in
 * the tank makes the whole vessel foreign: a villager does not judge a melt.
 *
 * <p>Taken from Townstead: the adapter contract and its furnace adapter's shape (capacity, one load, collect). Rejected: its slot-role model
 * (input, fuel, output), which a nine-slot vessel that changes a slot's contents in place does not have.
 */
final class VesselStationAdapter implements StationAdapters.Adapter {

    static final String NAME = "feedback:vessel";

    private enum Slot { EMPTY, WORKING, DONE, FOREIGN }

    static void register() {
        StationAdapters.register(NAME, new VesselStationAdapter());
    }

    private static @Nullable ThermalVesselBlockEntity vessel(ServerLevel level, BlockPos anchor) {
        return level.getBlockEntity(anchor) instanceof ThermalVesselBlockEntity v ? v : null;
    }

    /** What slot {@code i} holds; a load a villager did not put there is foreign, whatever it is: a cook takes only their own. */
    private static Slot classify(ServerLevel level, ThermalVesselBlockEntity v, int i) {
        ItemStack stack = v.getItem(i);
        VesselKind kind = v.getKind();
        if (stack.isEmpty())
            return Slot.EMPTY;
        if (!VillagerLoad.is(v, i))
            return Slot.FOREIGN;
        var food = Cooking.findCookable(level, stack);
        if (food.isPresent())
            return Cooking.doneness(food.get(), Cooking.state(stack, food.get())) == Cooking.Doneness.RAW ? Slot.WORKING : Slot.DONE;
        if (VesselRows.jobFor(level, stack, kind) != null)
            return Slot.WORKING;
        return VesselRows.isOutput(level, stack) ? Slot.DONE : Slot.FOREIGN;
    }

    @Override
    public boolean supports(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        ThermalVesselBlockEntity v = vessel(level, anchor);
        RecipeIngredient input = input(recipe);
        if (v == null || input == null)
            return false;
        ItemStack probe = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(input.primaryId()));
        // Food passes; anything else only if it is a solid job here, so a villager never loads an ore for a melt.
        return Cooking.findCookable(level, probe).isPresent() || VesselRows.jobFor(level, probe, v.getKind()) != null;
    }

    @Override
    public int capacity(ServerLevel level, BlockPos anchor, WorkstationDef def) {
        ThermalVesselBlockEntity v = vessel(level, anchor);
        if (v == null)
            return 0;
        int free = 0;
        for (int i = 0; i < ThermalVesselBlockEntity.SLOTS; i++) {
            if (classify(level, v, i) == Slot.FOREIGN)
                return 0; // a player's load is in the vessel: never load beside it
            if (v.getItem(i).isEmpty())
                free++;
        }
        return free;
    }

    @Override
    public List<RecipeIngredient> additionalInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        ThermalVesselBlockEntity v = vessel(level, anchor);
        // Ask for fuel only when there is none in the slot; a player's fuel is never swapped out.
        if (v == null || !v.getItem(ThermalVesselBlockEntity.SLOT_FUEL).isEmpty())
            return List.of();
        return List.of(new RecipeIngredient(List.of(VesselFuel.SMELTING), 1));
    }

    @Override
    public StationAdapters.StationPhase phase(ServerLevel level, BlockPos anchor, WorkstationDef def, @Nullable DiscoveredRecipe recipe) {
        ThermalVesselBlockEntity v = vessel(level, anchor);
        if (v == null || !v.getTank().isEmpty())
            return StationAdapters.StationPhase.FOREIGN;
        boolean working = false;
        boolean foreign = false;
        boolean done = false;
        float need = 0f;
        for (int i = 0; i < ThermalVesselBlockEntity.SLOTS; i++) {
            ItemStack stack = v.getItem(i);
            switch (classify(level, v, i)) {
                case DONE -> done = true;
                case FOREIGN -> foreign = true;
                case WORKING -> {
                    working = true;
                    need = Math.max(need, needed(level, stack, v.getKind()));
                }
                case EMPTY -> {
                }
            }
        }
        if (done)
            return StationAdapters.StationPhase.READY;
        if (foreign)
            return StationAdapters.StationPhase.FOREIGN;
        if (!working) {
            VillagerHands.release(anchor);
            return StationAdapters.StationPhase.IDLE;
        }
        tend(level, v, anchor, def, need);
        return StationAdapters.StationPhase.WORKING;
    }

    /** The temperature the job on {@code stack} needs, in Tu. */
    private static float needed(ServerLevel level, ItemStack stack, VesselKind kind) {
        if (Cooking.findCookable(level, stack).isPresent())
            return FTuning.FOOD_COOK_TU.value();
        ThermalProcess job = VesselRows.jobFor(level, stack, kind);
        return job == null ? 0f : job.minTemperature().value();
    }

    /**
     * The tender feeds a fire that went out before the job was done, and squeezes a hand bellows beside the vessel when it is lit and still too
     * cool, through the call a player's squeeze makes.
     */
    private static void tend(ServerLevel level, ThermalVesselBlockEntity v, BlockPos anchor, WorkstationDef def, float need) {
        if (v.lit() && v.getTemperature().value() >= need)
            return;
        VillagerEntityMCA who = VillagerHands.due(level, anchor);
        if (who == null)
            return;
        if (!v.lit()) {
            if (VillagerHands.beat(level, anchor, VesselFuel.LOOK_EVERY))
                VesselFuel.stoke(level, who, anchor, def.alongside());
            return;
        }
        for (Direction d : Direction.values()) {
            BlockPos at = anchor.relative(d);
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof HandBellowsBlock bellows && bellows.squeeze(level, at, state)) {
                TownsteadCompat.applied("villagers pump hand bellows at vessels");
                return;
            }
        }
    }

    private static @Nullable RecipeIngredient input(DiscoveredRecipe recipe) {
        for (RecipeIngredient in : recipe.inputs())
            if (!SupplyLines.isLineId(in.primaryId()))
                return in;
        return null;
    }

    @Override
    public boolean insert(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        ThermalVesselBlockEntity v = vessel(level, anchor);
        RecipeIngredient wanted = input(recipe);
        if (v == null || wanted == null || !v.getTank().isEmpty() || capacity(level, anchor, def) == 0)
            return false;
        int free = -1;
        for (int i = 0; i < ThermalVesselBlockEntity.SLOTS && free < 0; i++)
            if (v.getItem(i).isEmpty())
                free = i;
        if (free < 0)
            return false;
        ItemStack one = StationProtocols.takeMatchingIngredient(villager, wanted);
        if (one.isEmpty())
            return false;
        // Re-check against this very vessel: a recipe was found for the block family, the kind may run less.
        if (Cooking.findCookable(level, one).isEmpty() && VesselRows.jobFor(level, one, v.getKind()) == null) {
            VillagerHands.give(villager, one);
            return false;
        }
        fuel(level, villager, v, def);
        v.setItem(free, one);
        VillagerLoad.mark(v, free);
        VillagerHands.tender(anchor, villager);
        TownsteadCompat.applied("villagers load vessels");
        return true;
    }

    /** Fuel the empty fuel slot with the villager's best piece for the job (the cook's coolest that cooks, the smith's hottest). */
    private static void fuel(ServerLevel level, VillagerEntityMCA villager, ThermalVesselBlockEntity v, WorkstationDef def) {
        if (!v.getItem(ThermalVesselBlockEntity.SLOT_FUEL).isEmpty())
            return;
        var line = def.alongside() ? VesselFuel.SMELTING : VesselFuel.COOKING;
        ItemStack piece = VillagerHands.takeBest(villager, s -> SupplyLines.matcher(level, line).test(s), s -> SupplyLines.preference(level, line, s));
        if (piece.isEmpty())
            return;
        if (v.canPlaceItem(ThermalVesselBlockEntity.SLOT_FUEL, piece)) {
            v.setItem(ThermalVesselBlockEntity.SLOT_FUEL, piece);
            TownsteadCompat.applied("villagers fuel vessels");
        } else
            VillagerHands.give(villager, piece);
    }

    @Override
    public boolean collect(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return collectDone(level, villager, anchor);
    }

    @Override
    public boolean collectAvailable(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def) {
        return collectDone(level, villager, anchor);
    }

    private static boolean collectDone(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor) {
        ThermalVesselBlockEntity v = vessel(level, anchor);
        if (v == null)
            return false;
        boolean any = false;
        for (int i = 0; i < ThermalVesselBlockEntity.SLOTS; i++) {
            ItemStack stack = v.getItem(i);
            if (classify(level, v, i) != Slot.DONE)
                continue;
            // The vessel stamps the heat the piece leaves with, as it does for a hand or a hopper.
            VillagerHands.give(villager, v.removeItem(i, stack.getCount()));
            any = true;
        }
        return any;
    }

    @Override
    public boolean hasPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return unfinished(level, anchor, recipe);
    }

    @Override
    public boolean matchesPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return unfinished(level, anchor, recipe);
    }

    /** A slot still holds the recipe's raw input: a load that survives a reload is picked up again from this, not from memory. */
    private static boolean unfinished(ServerLevel level, BlockPos anchor, DiscoveredRecipe recipe) {
        ThermalVesselBlockEntity v = vessel(level, anchor);
        RecipeIngredient wanted = input(recipe);
        if (v == null || wanted == null)
            return false;
        for (int i = 0; i < ThermalVesselBlockEntity.SLOTS; i++) {
            ItemStack stack = v.getItem(i);
            if (wanted.matches(stack) && classify(level, v, i) == Slot.WORKING)
                return true;
        }
        return false;
    }
}

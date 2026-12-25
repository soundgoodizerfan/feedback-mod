// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.recipe.RecipeIngredient;
import com.aetherianartificer.townstead.work.recipe.WorkRecipeRegistry;
import com.aetherianartificer.townstead.work.station.StationAdapters;
import com.aetherianartificer.townstead.work.station.StationProtocols;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.machine.skillet.SkilletBlockEntity;
import io.github.soundgoodizerfan.feedback.process.Cooking;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.process.VillagerLoad;
import org.jetbrains.annotations.Nullable;

/**
 * A villager at the skillet: lays food on the pan, turns a piece when its down face has charred well past its up face (only with a spatula from
 * village storage, which wears one use a flip as a player's does and goes back when the pan is cleared), and takes a piece off once it is done.
 * If the fire under the pan is a Feedback vessel or firebox that has gone out, the cook feeds it first, or leaves the pan alone if it cannot be lit.
 *
 * <p>Taken from Townstead: the adapter contract and the campfire adapter's shape for a food-on-heat station. Rejected: its wait for a dropped item,
 * since a pan holds the piece until a hand takes it.
 */
final class SkilletStationAdapter implements StationAdapters.Adapter {

    static final String NAME = "feedback:skillet";

    /** How much more charred the down face must be than the up face before a cook turns the piece. */
    private static final float TURN_AT = 0.1f;

    private enum Piece { EMPTY, RAW, DONE, FOREIGN }

    static void register() {
        StationAdapters.register(NAME, new SkilletStationAdapter());
    }

    private static @Nullable SkilletBlockEntity pan(ServerLevel level, BlockPos anchor) {
        return level.getBlockEntity(anchor) instanceof SkilletBlockEntity pan ? pan : null;
    }

    /** What quarter {@code i} holds; a piece a villager did not lay is foreign, whatever it is: a cook takes only their own. */
    private static Piece classify(ServerLevel level, SkilletBlockEntity pan, int i) {
        ItemStack stack = pan.piece(i);
        if (stack.isEmpty())
            return Piece.EMPTY;
        if (!VillagerLoad.is(pan, i))
            return Piece.FOREIGN;
        var entry = Cooking.findCookable(level, stack);
        if (entry.isPresent())
            return Cooking.doneness(entry.get(), Cooking.state(stack, entry.get())) == Cooking.Doneness.RAW ? Piece.RAW : Piece.DONE;
        return WorkRecipeRegistry.allOutputIds(level).contains(BuiltInRegistries.ITEM.getKey(stack.getItem())) ? Piece.DONE : Piece.FOREIGN;
    }

    /** A player's piece is on the pan: a villager never loads beside it. */
    private static boolean foreign(SkilletBlockEntity pan) {
        for (int i = 0; i < SkilletBlockEntity.SLOTS; i++)
            if (!pan.piece(i).isEmpty() && !VillagerLoad.is(pan, i))
                return true;
        return false;
    }

    @Override
    public boolean supports(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        if (pan(level, anchor) == null || recipe.inputs().isEmpty())
            return false;
        return Cooking.findCookable(level, new ItemStack(BuiltInRegistries.ITEM.get(recipe.inputs().get(0).primaryId()))).isPresent();
    }

    @Override
    public int capacity(ServerLevel level, BlockPos anchor, WorkstationDef def) {
        SkilletBlockEntity pan = pan(level, anchor);
        return pan == null || foreign(pan) ? 0 : SkilletBlockEntity.SLOTS - pan.count();
    }

    @Override
    public StationAdapters.StationPhase phase(ServerLevel level, BlockPos anchor, WorkstationDef def, @Nullable DiscoveredRecipe recipe) {
        SkilletBlockEntity pan = pan(level, anchor);
        if (pan == null)
            return StationAdapters.StationPhase.FOREIGN;
        boolean raw = false;
        boolean foreign = false;
        for (int i = 0; i < SkilletBlockEntity.SLOTS; i++) {
            switch (classify(level, pan, i)) {
                case DONE -> {
                    return StationAdapters.StationPhase.READY;
                }
                case RAW -> raw = true;
                case FOREIGN -> foreign = true;
                case EMPTY -> {
                }
            }
        }
        if (foreign)
            return StationAdapters.StationPhase.FOREIGN;
        if (!raw)
            return StationAdapters.StationPhase.IDLE;
        turn(level, pan, anchor);
        return StationAdapters.StationPhase.WORKING;
    }

    /** The tender turns the piece whose down face has charred most past its up face, if they hold a spatula. */
    private static void turn(ServerLevel level, SkilletBlockEntity pan, BlockPos anchor) {
        VillagerEntityMCA who = VillagerHands.due(level, anchor);
        if (who == null)
            return;
        if (VillagerHands.beat(level, anchor, VesselFuel.LOOK_EVERY))
            VesselFuel.stokeBelow(level, who, anchor);
        ItemStack spatula = VillagerHands.tool(who, FTags.SPATULA);
        if (spatula.isEmpty())
            return;
        for (int i = 0; i < SkilletBlockEntity.SLOTS; i++) {
            ItemStack piece = pan.piece(i);
            var entry = piece.isEmpty() ? java.util.Optional.<Cooking.Entry>empty() : Cooking.find(level, piece);
            if (entry.isEmpty() || Cooking.state(piece, entry.get()).charred() - pan.otherChar(i) <= TURN_AT)
                continue;
            if (pan.flip(i)) {
                VillagerHands.wear(who, spatula);
                TownsteadCompat.applied("villagers turn food in the skillet");
            }
            return;
        }
    }

    @Override
    public boolean insert(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        SkilletBlockEntity pan = pan(level, anchor);
        if (pan == null || recipe.inputs().isEmpty() || pan.count() >= SkilletBlockEntity.SLOTS || foreign(pan))
            return false;
        // No conjured fire: a Feedback fire under the pan that is out is fed from the village, or the pan is skipped.
        if (!VesselFuel.stokeBelow(level, villager, anchor))
            return false;
        RecipeIngredient wanted = recipe.inputs().get(0);
        boolean any = false;
        // With no spatula in storage the cook simply does not turn the food.
        VillagerHands.fetchTool(level, villager, FTags.SPATULA, anchor);
        while (pan.count() < SkilletBlockEntity.SLOTS) {
            ItemStack one = StationProtocols.takeMatchingIngredient(villager, wanted);
            if (one.isEmpty())
                break;
            int free = 0;
            while (free < SkilletBlockEntity.SLOTS - 1 && !pan.piece(free).isEmpty())
                free++;
            if (Cooking.findCookable(level, one).isEmpty() || !pan.lay(free, one, true)) {
                VillagerHands.give(villager, one);
                break;
            }
            any = true;
        }
        if (any) {
            VillagerHands.tender(anchor, villager);
            TownsteadCompat.applied("villagers cook in the skillet");
        }
        return any;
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
        SkilletBlockEntity pan = pan(level, anchor);
        if (pan == null)
            return false;
        boolean any = false;
        for (int i = 0; i < SkilletBlockEntity.SLOTS; i++) {
            if (classify(level, pan, i) != Piece.DONE)
                continue;
            VillagerHands.give(villager, pan.take(i));
            any = true;
        }
        if (pan.count() == 0) {
            VillagerHands.release(anchor);
            VillagerHands.returnTool(level, villager, FTags.SPATULA, anchor);
        }
        return any;
    }

    @Override
    public boolean hasPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return raw(level, anchor, recipe);
    }

    @Override
    public boolean matchesPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return raw(level, anchor, recipe);
    }

    private static boolean raw(ServerLevel level, BlockPos anchor, DiscoveredRecipe recipe) {
        SkilletBlockEntity pan = pan(level, anchor);
        if (pan == null || recipe.inputs().isEmpty())
            return false;
        for (int i = 0; i < SkilletBlockEntity.SLOTS; i++)
            if (recipe.inputs().get(0).matches(pan.piece(i)) && classify(level, pan, i) == Piece.RAW)
                return true;
        return false;
    }
}

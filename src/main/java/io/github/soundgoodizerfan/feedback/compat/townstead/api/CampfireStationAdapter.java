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
import io.github.soundgoodizerfan.feedback.machine.campfire.FeedbackCampfireBlockEntity;
import io.github.soundgoodizerfan.feedback.process.Cooking;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import io.github.soundgoodizerfan.feedback.process.VillagerLoad;
import org.jetbrains.annotations.Nullable;

/**
 * A villager at a campfire. A Feedback campfire keeps each piece until a hand takes it, and the piece cooks by its own doneness, so this adapter
 * lays food on free spots while the fire is lit and takes a piece off once it is done. Any other campfire goes to Townstead's own campfire adapter,
 * unchanged.
 *
 * <p>Taken from Townstead: the campfire adapter's shape (capacity is the free spots, none when out; one piece per spot; collect). Rejected: its
 * wait for a drop on the ground, since Feedback's piece stays on the fire and carries its heat.
 */
final class CampfireStationAdapter implements StationAdapters.Adapter {

    static final String NAME = "feedback:campfire";
    private static final String VANILLA = "townstead:campfire";

    static void register() {
        StationAdapters.register(NAME, new CampfireStationAdapter());
    }

    private static StationAdapters.Adapter vanilla() {
        return StationAdapters.byName(VANILLA);
    }

    private static boolean ours(ServerLevel level, BlockPos anchor) {
        return level.getBlockEntity(anchor) instanceof FeedbackCampfireBlockEntity;
    }

    private enum Piece { EMPTY, RAW, DONE, FOREIGN }

    /** What spot {@code i} holds; a piece a villager did not lay is foreign, whatever it is: a cook takes only their own. */
    private static Piece classify(ServerLevel level, FeedbackCampfireBlockEntity fire, int i) {
        ItemStack stack = fire.getItems().get(i);
        if (stack.isEmpty())
            return Piece.EMPTY;
        if (!VillagerLoad.is(fire, i))
            return Piece.FOREIGN;
        var entry = Cooking.findCookable(level, stack);
        if (entry.isPresent())
            return Cooking.doneness(entry.get(), Cooking.state(stack, entry.get())) == Cooking.Doneness.RAW ? Piece.RAW : Piece.DONE;
        return WorkRecipeRegistry.allOutputIds(level).contains(BuiltInRegistries.ITEM.getKey(stack.getItem())) ? Piece.DONE : Piece.FOREIGN;
    }

    @Override
    public boolean supportsPurification(ServerLevel level, BlockPos anchor, WorkstationDef def) {
        return !ours(level, anchor) && vanilla() != null && vanilla().supportsPurification(level, anchor, def);
    }

    @Override
    public boolean insertPurification(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def,
                                      com.aetherianartificer.townstead.compat.thirst.ThirstCompatBridge bridge) {
        return !ours(level, anchor) && vanilla() != null && vanilla().insertPurification(level, villager, anchor, def, bridge);
    }

    @Override
    public boolean supports(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        if (!ours(level, anchor))
            return vanilla() != null && vanilla().supports(level, anchor, def, recipe);
        if (recipe.inputs().isEmpty())
            return false;
        ItemStack probe = new ItemStack(BuiltInRegistries.ITEM.get(recipe.inputs().get(0).primaryId()));
        return Cooking.findCookable(level, probe).isPresent();
    }

    @Override
    public int capacity(ServerLevel level, BlockPos anchor, WorkstationDef def) {
        if (!(level.getBlockEntity(anchor) instanceof FeedbackCampfireBlockEntity fire))
            return vanilla() == null ? 0 : vanilla().capacity(level, anchor, def);
        if (!CampfireBlock.isLitCampfire(level.getBlockState(anchor)))
            return 0;
        int free = 0;
        for (int i = 0; i < fire.getItems().size(); i++) {
            if (classify(level, fire, i) == Piece.FOREIGN)
                return 0; // a player's food is on the fire: never load beside it
            if (fire.getItems().get(i).isEmpty())
                free++;
        }
        return free;
    }

    @Override
    public StationAdapters.StationPhase phase(ServerLevel level, BlockPos anchor, WorkstationDef def, @Nullable DiscoveredRecipe recipe) {
        if (!(level.getBlockEntity(anchor) instanceof FeedbackCampfireBlockEntity fire))
            return vanilla() == null ? StationAdapters.StationPhase.FOREIGN : vanilla().phase(level, anchor, def, recipe);
        boolean raw = false;
        boolean foreign = false;
        for (int i = 0; i < fire.getItems().size(); i++) {
            switch (classify(level, fire, i)) {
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
        return raw ? StationAdapters.StationPhase.WORKING : StationAdapters.StationPhase.IDLE;
    }

    @Override
    public boolean insert(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        if (!(level.getBlockEntity(anchor) instanceof FeedbackCampfireBlockEntity fire))
            return vanilla() != null && vanilla().insert(level, villager, anchor, def, recipe);
        if (recipe.inputs().isEmpty())
            return false;
        RecipeIngredient wanted = recipe.inputs().get(0);
        boolean any = false;
        for (int n = capacity(level, anchor, def); n > 0; n--) {
            ItemStack one = StationProtocols.takeMatchingIngredient(villager, wanted);
            if (one.isEmpty())
                break;
            if (Cooking.findCookable(level, one).isEmpty() || !fire.put(villager, one)) {
                VillagerHands.give(villager, one);
                break;
            }
            any = true;
        }
        if (any)
            TownsteadCompat.applied("villagers cook at campfires");
        return any;
    }

    @Override
    public boolean collect(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return collectDone(level, villager, anchor, def, recipe);
    }

    @Override
    public boolean collectAvailable(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def) {
        return collectDone(level, villager, anchor, def, null);
    }

    private boolean collectDone(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, @Nullable DiscoveredRecipe recipe) {
        if (!(level.getBlockEntity(anchor) instanceof FeedbackCampfireBlockEntity fire))
            return vanilla() != null && (recipe == null ? vanilla().collectAvailable(level, villager, anchor, def) : vanilla().collect(level, villager, anchor, def, recipe));
        boolean any = false;
        for (int i = 0; i < fire.getItems().size(); i++) {
            if (classify(level, fire, i) != Piece.DONE)
                continue;
            VillagerHands.give(villager, fire.take(i));
            any = true;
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

    /** A spot still holds the recipe's raw input, so an unfinished load is recognised again after a reload. */
    private static boolean raw(ServerLevel level, BlockPos anchor, DiscoveredRecipe recipe) {
        BlockEntity be = level.getBlockEntity(anchor);
        if (!(be instanceof FeedbackCampfireBlockEntity fire) || recipe.inputs().isEmpty())
            return false;
        for (int i = 0; i < fire.getItems().size(); i++)
            if (recipe.inputs().get(0).matches(fire.getItems().get(i)) && classify(level, fire, i) == Piece.RAW)
                return true;
        return false;
    }
}

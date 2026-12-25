// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.ArrayList;
import java.util.List;

import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.station.StationAdapters;
import com.aetherianartificer.townstead.work.station.StationAdapters.StationPhase;
import com.aetherianartificer.townstead.work.station.StationProtocols;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.potion.BrewMemory;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandBlockEntity;
import io.github.soundgoodizerfan.feedback.potion.PotionTuning;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.process.VillagerLoad;

/**
 * A villager at a brewing stand repeats the last good brew a player made in it: a bucket of water in, each ingredient in the order it went in (the
 * same stuff, ground the same way), stirred and cooked by the stand's own code ({@link BrewingStandBlockEntity#startReplay}), then the bottles
 * out. The villager starts only when everything is in the pockets and the pot is at the heat the brew was made at; the bottles are what the stand's own
 * brew puts in its slots, so the result lands where the player's did. The empty bucket goes back to the villager.
 *
 * <p>Interop only: the adapter interface is Townstead's.
 */
final class BrewAdapter implements StationAdapters.Adapter {

    static final String NAME = "feedback:brewing_stand";

    private BrewAdapter() {
    }

    static void register() {
        StationAdapters.register(NAME, new BrewAdapter());
    }

    private static BrewingStandBlockEntity stand(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BrewingStandBlockEntity stand ? stand : null;
    }

    private static boolean ingredientsEmpty(BrewingStandBlockEntity stand) {
        for (int i = 0; i < BrewingStandBlockEntity.INGREDIENTS; i++)
            if (!stand.container().getItem(BrewingStandBlockEntity.FIRST_INGREDIENT + i).isEmpty())
                return false;
        return true;
    }

    @Override
    public boolean supports(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        BrewingStandBlockEntity stand = stand(level, anchor);
        // a pot not at the remembered heat does not offer the brew at all: nobody starts what the pot cannot do
        return stand != null && stand.memory() != null && stand.memory().heatMatches(stand.temperature())
                && BrewRecipes.idFor(level, stand.memory()).equals(recipe.id());
    }

    @Override
    public int capacity(ServerLevel level, BlockPos anchor, WorkstationDef def) {
        return stand(level, anchor) == null ? 0 : 1;
    }

    @Override
    public StationPhase phase(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        BrewingStandBlockEntity stand = stand(level, anchor);
        if (stand == null)
            return StationPhase.FOREIGN;
        if (stand.replaying())
            return StationPhase.WORKING;
        // bottles a villager's brew made are the only ones a cook takes; any others are a player's
        if (stand.bottles() > 0)
            return VillagerLoad.is(stand, 0) ? StationPhase.READY : StationPhase.FOREIGN;
        return stand.water() > 0 || !ingredientsEmpty(stand) ? StationPhase.FOREIGN : StationPhase.IDLE;
    }

    @Override
    public boolean insert(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        BrewingStandBlockEntity stand = stand(level, anchor);
        if (stand == null || !supports(level, anchor, def, recipe) || phase(level, anchor, def, recipe) != StationPhase.IDLE)
            return false;
        Container pockets = villager.getInventory();
        List<ItemStack> taken = new ArrayList<>();
        ItemStack water = takeOne(pockets, BrewRecipes::isWater);
        boolean whole = !water.isEmpty();
        if (whole)
            taken.add(water);
        List<ItemStack> parts = new ArrayList<>();
        for (BrewMemory.Step step : stand.memory().steps()) {
            ItemStack one = whole ? takeOne(pockets, s -> BrewRecipes.same(level, step, s)) : ItemStack.EMPTY;
            whole = !one.isEmpty();
            if (whole) {
                taken.add(one);
                parts.add(one);
            }
        }
        if (!whole) {
            taken.forEach(s -> StationProtocols.giveBack(villager, s));
            return false;
        }
        Container slots = stand.container();
        slots.setItem(BrewingStandBlockEntity.WATER_SLOT, water);
        // the stand fills from the bucket and leaves an empty one: that goes back to the villager
        ItemStack bucket = slots.getItem(BrewingStandBlockEntity.WATER_SLOT);
        slots.setItem(BrewingStandBlockEntity.WATER_SLOT, ItemStack.EMPTY);
        if (!bucket.isEmpty())
            StationProtocols.giveBack(villager, bucket);
        for (int i = 0; i < parts.size(); i++)
            slots.setItem(BrewingStandBlockEntity.FIRST_INGREDIENT + i, parts.get(i));
        if (!stand.startReplay()) {
            // never reached with the checks above; whatever is in the pot comes out so nothing is lost
            Feedback.LOGGER.warn("townstead compat: a brewing stand refused a repeat it had been set up for at {}", anchor);
            for (int i = 0; i < parts.size(); i++) {
                ItemStack back = slots.getItem(BrewingStandBlockEntity.FIRST_INGREDIENT + i);
                slots.setItem(BrewingStandBlockEntity.FIRST_INGREDIENT + i, ItemStack.EMPTY);
                if (!back.isEmpty())
                    StationProtocols.giveBack(villager, back);
            }
            return false;
        }
        VillagerLoad.mark(stand, 0);
        TownsteadCompat.applied("brewing stand: a villager repeated a remembered brew");
        return true;
    }

    private static ItemStack takeOne(Container pockets, java.util.function.Predicate<ItemStack> test) {
        for (int i = 0; i < pockets.getContainerSize(); i++)
            if (test.test(pockets.getItem(i)))
                return pockets.getItem(i).split(1);
        return ItemStack.EMPTY;
    }

    @Override
    public boolean collect(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return collectAvailable(level, villager, anchor, def);
    }

    @Override
    public boolean collectAvailable(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def) {
        BrewingStandBlockEntity stand = stand(level, anchor);
        if (stand == null || !VillagerLoad.is(stand, 0))
            return false;
        boolean any = false;
        for (int i = 0; i < PotionTuning.BOTTLES; i++) {
            ItemStack bottle = stand.container().getItem(BrewingStandBlockEntity.FIRST_BOTTLE + i);
            if (bottle.isEmpty())
                continue;
            stand.container().setItem(BrewingStandBlockEntity.FIRST_BOTTLE + i, ItemStack.EMPTY);
            StationProtocols.giveBack(villager, bottle);
            any = true;
        }
        if (stand.bottles() == 0)
            VillagerLoad.clear(stand, 0);
        return any;
    }

    @Override
    public boolean hasPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        BrewingStandBlockEntity stand = stand(level, anchor);
        return stand != null && stand.replaying();
    }

    @Override
    public boolean matchesPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        BrewingStandBlockEntity stand = stand(level, anchor);
        return stand != null && stand.replaying() && stand.memory() != null && BrewRecipes.idFor(level, stand.memory()).equals(recipe.id());
    }
}

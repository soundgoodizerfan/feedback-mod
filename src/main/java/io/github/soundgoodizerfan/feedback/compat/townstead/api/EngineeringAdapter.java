// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.station.StationAdapters;
import com.aetherianartificer.townstead.work.station.StationAdapters.StationPhase;
import com.aetherianartificer.townstead.work.station.StationProtocols;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringAssembly;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringInput;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRecipe;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringTableBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.engineering.Fasteners;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/**
 * A villager at the Engineering Table does what a player's Auto job does: lays the parts in the grid as the recipe's pattern has them
 * ({@link #insert}), then works the recipe through {@link EngineeringAssembly#plan} with the floor set (no minigame, the start condition never
 * above the floor) in {@link #collect}, which wears the tools, spends the fasteners and takes the grid in one call, so an interruption between
 * two calls never loses an item. The tools, fasteners and the treatise are the villager's own pockets (fetched from village storage by the
 * supply lines): the tools wear in place, the fasteners are spent, the treatise is only held.
 *
 * <p>A table with anything in its grid that is not this recipe's own staged parts is not touched ({@code FOREIGN}); parts still in the grid
 * after an interruption are recognised as the recipe's own by the recipe they match. Interop only: the adapter interface is Townstead's.
 */
final class EngineeringAdapter implements StationAdapters.Adapter {

    static final String NAME = "feedback:engineering";

    private EngineeringAdapter() {
    }

    static void register() {
        StationAdapters.register(NAME, new EngineeringAdapter());
    }

    private static EngineeringTableBlockEntity table(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof EngineeringTableBlockEntity table ? table : null;
    }

    private static EngineeringRecipe recipeOf(DiscoveredRecipe recipe) {
        return recipe != null && recipe.source() instanceof RecipeHolder<?> holder && holder.value() instanceof EngineeringRecipe r ? r : null;
    }

    private static List<ItemStack> grid(EngineeringTableBlockEntity table) {
        List<ItemStack> out = new ArrayList<>(EngineeringInput.GRID);
        for (int i = 0; i < EngineeringInput.GRID; i++)
            out.add(table.getItem(EngineeringTableBlockEntity.GRID + i));
        return out;
    }

    private static boolean gridEmpty(EngineeringTableBlockEntity table) {
        for (ItemStack s : grid(table))
            if (!s.isEmpty())
                return false;
        return true;
    }

    /** The ingredient each of the nine cells wants: the pattern placed top left as written, or a shapeless recipe's in order. */
    private static List<Ingredient> cells(EngineeringRecipe recipe) {
        List<Ingredient> out = new ArrayList<>(Collections.nCopies(EngineeringInput.GRID, Ingredient.EMPTY));
        if (recipe.shaped()) {
            ShapedRecipePattern pattern = recipe.pattern().orElseThrow();
            for (int y = 0; y < pattern.height(); y++)
                for (int x = 0; x < pattern.width(); x++)
                    out.set(y * 3 + x, pattern.ingredients().get(y * pattern.width() + x));
        } else {
            int i = 0;
            for (Ingredient ingredient : recipe.getIngredients())
                out.set(i++, ingredient);
        }
        return out;
    }

    /** What the villager brings to the bench: every tool, fastener and treatise volume in the pockets, live (they wear and are spent in place). */
    private static EngineeringInput input(VillagerEntityMCA villager, List<ItemStack> grid) {
        List<ItemStack> tools = new ArrayList<>(), fasteners = new ArrayList<>();
        int known = 0;
        Container pockets = villager.getInventory();
        for (int i = 0; i < pockets.getContainerSize(); i++) {
            ItemStack stack = pockets.getItem(i);
            if (stack.isEmpty())
                continue;
            if (ToolAbilities.isTool(stack))
                tools.add(stack);
            if (Fasteners.is(stack))
                fasteners.add(stack);
            known |= Treatises.mask(stack);
        }
        return new EngineeringInput(grid, tools, fasteners, ItemStack.EMPTY, known);
    }

    /** Whether the grid holds what this recipe's grid asks, tools and knowledge aside. */
    private static boolean gridMatches(EngineeringTableBlockEntity table, EngineeringRecipe recipe) {
        EngineeringInput anyone = new EngineeringInput(grid(table), List.of(), List.of(), ItemStack.EMPTY, -1);
        return recipe.attempt(anyone).refusal() != EngineeringRecipe.Refusal.GRID;
    }

    @Override
    public boolean supports(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return table(level, anchor) != null && recipeOf(recipe) != null;
    }

    @Override
    public int capacity(ServerLevel level, BlockPos anchor, WorkstationDef def) {
        return table(level, anchor) == null ? 0 : 1;
    }

    @Override
    public StationPhase phase(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        EngineeringTableBlockEntity table = table(level, anchor);
        if (table == null)
            return StationPhase.FOREIGN;
        if (gridEmpty(table))
            return StationPhase.IDLE;
        EngineeringRecipe r = recipeOf(recipe);
        return r != null && gridMatches(table, r) ? StationPhase.WORKING : StationPhase.FOREIGN;
    }

    @Override
    public boolean insert(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        EngineeringTableBlockEntity table = table(level, anchor);
        EngineeringRecipe r = recipeOf(recipe);
        if (table == null || r == null)
            return false;
        if (gridMatches(table, r) && !gridEmpty(table))
            return true; // its own parts are already laid out
        if (!gridEmpty(table))
            return false;
        List<ItemStack> staged = new ArrayList<>(Collections.nCopies(EngineeringInput.GRID, ItemStack.EMPTY));
        List<Ingredient> cells = cells(r);
        Container pockets = villager.getInventory();
        boolean whole = true;
        for (int cell = 0; cell < cells.size() && whole; cell++) {
            if (cells.get(cell).isEmpty())
                continue;
            ItemStack taken = ItemStack.EMPTY;
            for (int i = 0; i < pockets.getContainerSize() && taken.isEmpty(); i++)
                if (cells.get(cell).test(pockets.getItem(i)))
                    taken = pockets.getItem(i).split(1);
            staged.set(cell, taken);
            whole = !taken.isEmpty();
        }
        // the work must be one the pockets can do now (tools, fasteners, knowledge): else nothing is laid down and every part goes back
        if (!whole || !r.attempt(input(villager, staged)).ok()) {
            for (ItemStack s : staged)
                if (!s.isEmpty())
                    StationProtocols.giveBack(villager, s);
            return false;
        }
        for (int i = 0; i < staged.size(); i++)
            table.setItem(EngineeringTableBlockEntity.GRID + i, staged.get(i));
        TownsteadCompat.applied("engineering table: a villager laid out a recipe's parts");
        return true;
    }

    @Override
    public boolean collect(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        EngineeringTableBlockEntity table = table(level, anchor);
        EngineeringRecipe r = recipeOf(recipe);
        if (table == null || r == null || gridEmpty(table) || !gridMatches(table, r))
            return false;
        EngineeringInput in = input(villager, grid(table));
        EngineeringAssembly.Plan plan = EngineeringAssembly.plan(level, in, ItemStack.EMPTY, -1f, true);
        ItemStack expected = r.getResultItem(level.registryAccess());
        if (!plan.ok() || !ItemStack.isSameItem(plan.result(), expected)) {
            // the pockets cannot do it (a tool broke, a fastener ran out) or the grid is another craft's too: nothing is spent, every part goes back
            Feedback.LOGGER.debug("townstead compat: engineering table refused {}: status {}", recipe.id(), plan.status());
            clear(table, villager);
            return false;
        }
        ItemStack made = plan.result().copy();
        plan.take().accept(in, null);
        clear(table, villager);
        // before the product is handed over, which may be a tool itself
        VillagerHands.returnAll(level, villager, s -> ToolAbilities.isTool(s) || Fasteners.is(s) || Treatises.mask(s) != 0, anchor);
        StationProtocols.giveBack(villager, made);
        table.setChanged();
        TownsteadCompat.applied("engineering table: a villager worked a recipe through the real check");
        return true;
    }

    /** Whatever is left in the grid goes to the villager (the parts of a craft that was refused, or the leftovers of one that was made). */
    private static void clear(EngineeringTableBlockEntity table, VillagerEntityMCA villager) {
        for (int i = 0; i < EngineeringInput.GRID; i++) {
            ItemStack left = table.getItem(EngineeringTableBlockEntity.GRID + i);
            table.setItem(EngineeringTableBlockEntity.GRID + i, ItemStack.EMPTY);
            if (!left.isEmpty())
                StationProtocols.giveBack(villager, left);
        }
    }

    @Override
    public boolean hasPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return phase(level, anchor, def, recipe) == StationPhase.WORKING;
    }

    @Override
    public boolean matchesPendingInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return phase(level, anchor, def, recipe) == StationPhase.WORKING;
    }
}

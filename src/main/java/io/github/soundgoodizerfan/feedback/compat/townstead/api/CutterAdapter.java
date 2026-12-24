// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.ArrayList;
import java.util.List;

import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.recipe.RecipeIngredient;
import com.aetherianartificer.townstead.work.station.StationAdapters;
import com.aetherianartificer.townstead.work.station.StationAdapters.StationPhase;
import com.aetherianartificer.townstead.work.station.StationProtocols;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchBlockEntity;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.engineering.ToolAbilities;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * A villager at the stonecutter cuts the vanilla cuts the way a player does: stock in, a sawblade in hand, a cut out, and the saw wears. The
 * saw is a supply line ({@link BenchLines#tool}: any tool with the saw ability that is not broken), so no saw in village storage means no cutting.
 * Like Townstead's own craft surface the bench holds nothing: the stock and the saw stay in the villager's pockets and the cut is one exchange in
 * {@link #collect}, so an interruption loses nothing.
 *
 * <p>The saw wears by the stock's hardness over its edge, as a player's does ({@link PartBenchMenu#sawWear}), and goes back to storage after the cut.
 *
 * <p>Interop only: the adapter interface is Townstead's.
 */
final class CutterAdapter implements StationAdapters.Adapter {

    static final String NAME = "feedback:cutter";

    private CutterAdapter() {
    }

    static void register() {
        StationAdapters.register(NAME, new CutterAdapter());
    }

    private static ResourceLocation saw() {
        return BenchLines.tool(ToolAbilities.SAW, 0f);
    }

    private static boolean cutter(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof PartBenchBlockEntity; // the workstation file names the block; this only guards a stale one
    }

    @Override
    public boolean supports(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return cutter(level, anchor) && level.getRecipeManager().byKey(recipe.id()).map(h -> h.value().getType() == RecipeType.STONECUTTING).orElse(false);
    }

    @Override
    public int capacity(ServerLevel level, BlockPos anchor, WorkstationDef def) {
        return cutter(level, anchor) ? 1 : 0;
    }

    @Override
    public List<RecipeIngredient> additionalInputs(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return List.of(new RecipeIngredient(List.of(saw()), 1));
    }

    @Override
    public StationPhase phase(ServerLevel level, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        return cutter(level, anchor) ? StationPhase.IDLE : StationPhase.FOREIGN;
    }

    private static int count(Container pockets, RecipeIngredient input) {
        int n = 0;
        for (int i = 0; i < pockets.getContainerSize(); i++)
            if (input.matches(pockets.getItem(i)))
                n += pockets.getItem(i).getCount();
        return n;
    }

    private static ItemStack sawIn(ServerLevel level, Container pockets) {
        for (int i = 0; i < pockets.getContainerSize(); i++) {
            ItemStack s = pockets.getItem(i);
            if (!s.isEmpty() && ToolAbilities.can(s, ToolAbilities.SAW) && !ModularStacks.broken(s))
                return s;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean insert(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        Container pockets = villager.getInventory();
        if (!cutter(level, anchor) || sawIn(level, pockets).isEmpty())
            return false;
        for (RecipeIngredient input : RecipeIngredient.merge(recipe.inputs()))
            if (count(pockets, input) < input.count())
                return false;
        return true;
    }

    @Override
    public boolean collect(ServerLevel level, VillagerEntityMCA villager, BlockPos anchor, WorkstationDef def, DiscoveredRecipe recipe) {
        Container pockets = villager.getInventory();
        Item output = BuiltInRegistries.ITEM.get(recipe.output());
        ItemStack saw = sawIn(level, pockets);
        if (!cutter(level, anchor) || output == Items.AIR || saw.isEmpty())
            return false;
        // everything is taken first, so a shortfall gives it all back: the cut happens whole or not at all
        List<ItemStack> taken = new ArrayList<>();
        for (RecipeIngredient input : RecipeIngredient.merge(recipe.inputs()))
            for (int n = 0; n < input.count(); n++) {
                ItemStack one = StationProtocols.takeMatchingIngredient(villager, input);
                if (one.isEmpty()) {
                    taken.forEach(s -> StationProtocols.giveBack(villager, s));
                    return false;
                }
                taken.add(one);
            }
        ToolAbilities.wear(saw, PartBenchMenu.sawWear(saw, Material.find(ClientMaterials.on(level), taken.get(0))));
        VillagerHands.returnAll(level, villager, s -> ToolAbilities.can(s, ToolAbilities.SAW), anchor);
        StationProtocols.giveBack(villager, new ItemStack(output, Math.max(1, recipe.outputCount())));
        TownsteadCompat.applied("stonecutter: a villager cut stock with a saw");
        return true;
    }
}

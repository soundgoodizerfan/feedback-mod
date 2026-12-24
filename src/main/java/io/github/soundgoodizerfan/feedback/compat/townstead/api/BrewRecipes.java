// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.aetherianartificer.townstead.data.ReloadGeneration;
import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.recipe.RecipeIngredient;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.potion.BrewMemory;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandBlockEntity;
import io.github.soundgoodizerfan.feedback.potion.PotionState;
import io.github.soundgoodizerfan.feedback.potion.PotionTuning;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;

/**
 * The brews the stands remember as Townstead orders: one per distinct remembered brew, made of a bucket of water and, for each ingredient in
 * order, a supply line that passes the ingredient only when it is the same stuff cut the same way. A brew is the same stuff by its material (the
 * item when it has none) and the same cut by how finely it was ground ({@link #CRUSH_SLACK}). Worked out when a stand remembers something new or
 * the datapacks reload, never per tick.
 */
final class BrewRecipes {

    /** How much the crushed fraction of an ingredient may differ from the remembered one and still be ground the same way. */
    static final float CRUSH_SLACK = 0.05f;

    /** How much more or less rotten than the remembered one an ingredient may be: rot shortens and bends its path, so a rotten herb makes a dud of a good brew. */
    private static final float ROT_SLACK = 0.1f;

    private static final String PREFIX = "remembered_brew/";

    private static int builtFor = -1, builtVersion = -1;
    private static List<DiscoveredRecipe> built = List.of();

    private BrewRecipes() {
    }

    static boolean isWater(ItemStack stack) {
        return stack.getItem() instanceof BucketItem bucket && bucket.content.is(FluidTags.WATER);
    }

    private static String kind(ServerLevel level, ItemStack stack) {
        Optional<Material.Located> found = Material.find(ClientMaterials.on(level), stack);
        return found.map(l -> l.id().toString()).orElseGet(() -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    private static float crush(ItemStack stack) {
        return stack.getOrDefault(FDataComponents.CRUSHED_FRACTION.get(), 0f);
    }

    /** Whether {@code stack} is the stuff and the cut of {@code step}, about as fresh. */
    static boolean same(ServerLevel level, BrewMemory.Step step, ItemStack stack) {
        return !stack.isEmpty() && kind(level, stack).equals(kind(level, step.stack())) && Math.abs(crush(stack) - crush(step.stack())) <= CRUSH_SLACK
                && Math.abs(BrewingStandBlockEntity.rotOf(level, stack) - step.rot()) <= ROT_SLACK;
    }

    private static ResourceLocation line(ServerLevel level, BrewMemory.Step step) {
        String kind = kind(level, step.stack());
        int cut = Math.round(crush(step.stack()) / CRUSH_SLACK);
        float want = crush(step.stack());
        return BenchLines.line("bench/brew/ingredient/" + Integer.toHexString((kind + "|" + cut + "|" + Math.round(step.rot() / ROT_SLACK)).hashCode()),
                (s, l) -> same(l, step, s),
                s -> Math.max(1, 100 - Math.round(Math.abs(crush(s) - want) * 100f)));
    }

    /** The one id every stand holding this brew shares: its stuff, cuts, stirring and heat, as far as they can tell apart. */
    static ResourceLocation idFor(ServerLevel level, BrewMemory memory) {
        StringBuilder key = new StringBuilder();
        for (BrewMemory.Step step : memory.steps())
            key.append(kind(level, step.stack())).append('|').append(Math.round(crush(step.stack()) / CRUSH_SLACK)).append('|')
                    .append(Math.round(step.stirred() / CRUSH_SLACK)).append('|').append(Math.round(step.rot() / ROT_SLACK)).append(';');
        key.append(Math.round(memory.heat() / BrewMemory.HEAT_SLACK)).append(memory.effect());
        return Feedback.id(PREFIX + Integer.toHexString(key.toString().hashCode()));
    }

    static synchronized List<DiscoveredRecipe> discover(ServerLevel level, WorkstationDef def) {
        if (builtFor == ReloadGeneration.current() && builtVersion == BrewingStandBlockEntity.rememberedVersion())
            return built;
        Map<ResourceLocation, DiscoveredRecipe> out = new LinkedHashMap<>();
        for (Map.Entry<GlobalPos, BrewMemory> entry : BrewingStandBlockEntity.remembered().entrySet()) {
            BrewMemory memory = entry.getValue();
            ResourceLocation id = idFor(level, memory);
            if (out.containsKey(id))
                continue;
            List<RecipeIngredient> inputs = new ArrayList<>();
            inputs.add(new RecipeIngredient(List.of(BenchLines.line("bench/brew/water", (s, l) -> isWater(s), s -> 1)), 1));
            for (BrewMemory.Step step : memory.steps())
                inputs.add(new RecipeIngredient(List.of(line(level, step)), 1));
            ItemStack bottle = new ItemStack(FItems.POTION.get());
            bottle.set(FDataComponents.POTION_STATE.get(), new PotionState(Optional.of(memory.effect()), 0, 0, 1f, "water", List.of(0f, 0f, 0f), 0L, 20f, -1));
            BenchProducts.register(id, bottle);
            out.put(id, new DiscoveredRecipe(id, def.role(), 1, BuiltInRegistries.ITEM.getKey(bottle.getItem()), PotionTuning.BOTTLES,
                    Math.max(1, def.cookTimeTicks()), false, null, 0, List.copyOf(inputs), false, true, null));
        }
        built = List.copyOf(out.values());
        builtFor = ReloadGeneration.current();
        builtVersion = BrewingStandBlockEntity.rememberedVersion();
        return built;
    }
}

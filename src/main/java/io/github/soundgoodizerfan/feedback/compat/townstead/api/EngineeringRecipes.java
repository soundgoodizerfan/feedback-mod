// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.aetherianartificer.townstead.data.ReloadGeneration;
import com.aetherianartificer.townstead.work.recipe.DiscoveredRecipe;
import com.aetherianartificer.townstead.work.recipe.RecipeIngredient;
import com.aetherianartificer.townstead.work.recipe.StationType;
import com.aetherianartificer.townstead.work.station.WorkstationDef;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRecipe;
import io.github.soundgoodizerfan.feedback.modular.treatise.School;
import io.github.soundgoodizerfan.feedback.registry.FEngineering;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * The Engineering Table's recipes as Townstead orders: one per {@code feedback:engineering} recipe, with what the recipe asks beyond its grid (the
 * tools by ability, the fasteners it spends, the treatise volume that teaches it) as supply lines, so a recipe counts as makeable only when
 * village storage holds all of it. Worked out once per datapack load (Townstead's reload counter), never per tick or per villager.
 *
 * <p>Left out, because what they make or take is decided by the very stacks laid in the grid and not by an item id: recipes that build a circuit
 * into the result, that make a rod of the grid's material, that cut a block into motes and that sink a die.
 */
final class EngineeringRecipes {

    private static volatile int builtFor = -1;
    private static volatile List<DiscoveredRecipe> built = List.of();

    private EngineeringRecipes() {
    }

    static synchronized List<DiscoveredRecipe> discover(ServerLevel level, WorkstationDef def) {
        if (builtFor == ReloadGeneration.current())
            return built;
        List<DiscoveredRecipe> out = new ArrayList<>();
        int total = 0, left = 0;
        for (RecipeHolder<EngineeringRecipe> holder : level.getRecipeManager().getAllRecipesFor(FEngineering.TYPE.get())) {
            total++;
            DiscoveredRecipe found = of(level, def, holder);
            if (found == null)
                left++;
            else
                out.add(found);
        }
        built = List.copyOf(out);
        builtFor = ReloadGeneration.current();
        Feedback.LOGGER.info("townstead compat: {} of {} engineering recipes are orders for villagers ({} left out: they build a circuit or a die into the result, cut motes, make a rod of the grid's stock, or ask for something no supply line names)",
                out.size(), total, left);
        return built;
    }

    private static DiscoveredRecipe of(ServerLevel level, WorkstationDef def, RecipeHolder<EngineeringRecipe> holder) {
        EngineeringRecipe recipe = holder.value();
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (result.isEmpty() || recipe.carriesCircuit() || recipe.madeOf() || recipe.cutsMotes() || recipe.sinksDie())
            return null;
        List<RecipeIngredient> inputs = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty())
                continue;
            Set<ResourceLocation> ids = new LinkedHashSet<>();
            for (ItemStack option : ingredient.getItems())
                if (!option.isEmpty())
                    ids.add(BuiltInRegistries.ITEM.getKey(option.getItem()));
            if (ids.isEmpty())
                return null;
            inputs.add(new RecipeIngredient(List.copyOf(ids), 1));
        }
        for (EngineeringRecipe.Tool tool : recipe.tools()) {
            if (tool.abilityOf() == null)
                return null;
            inputs.add(new RecipeIngredient(List.of(BenchLines.tool(tool.abilityOf(), tool.hammerStrength())), 1));
        }
        if (recipe.fasteners().count() > 0)
            inputs.add(new RecipeIngredient(List.of(BenchLines.fastener(recipe.fasteners())), recipe.fasteners().count()));
        if (School.need(recipe.school()) != 0)
            inputs.add(new RecipeIngredient(List.of(BenchLines.treatise(recipe.school())), 1));
        if (inputs.isEmpty())
            return null;
        BenchProducts.register(holder.id(), result);
        return new DiscoveredRecipe(holder.id(), StationType.CRAFT_SURFACE, def.recipeTier() > 0 ? def.recipeTier() : 1,
                BuiltInRegistries.ITEM.getKey(result.getItem()), Math.max(1, result.getCount()), Math.max(1, def.cookTimeTicks()), false, null, 0,
                List.copyOf(inputs), false, def.beverage(), holder);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.thaumaturge.api;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectIndex;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectRecipeContributor;
import com.leclowndu93150.thaumaturge.api.aspect.RegisterAspectContributorsEvent;
import com.mojang.serialization.JsonOps;
import io.github.soundgoodizerfan.feedback.compat.thaumaturge.AspectAdjust;
import io.github.soundgoodizerfan.feedback.compat.thaumaturge.AspectReplacements;
import io.github.soundgoodizerfan.feedback.modular.engineering.EngineeringRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.neoforged.bus.api.IEventBus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * How Feedback's recipes and replacements read in Thaumaturge's aspect index. Vanilla items are never given figures of ours:
 * one whose vanilla recipe Feedback removes is worked out from that recipe, read from the game's own data. An item made at the
 * Engineering Table is worked out from its ingredients. A replacement scans as what it replaces, and every other crafted
 * Feedback item has at least the figures of {@code data/feedback/aspect_floors.json}.
 *
 * <p>Taken from Thaumaturge (source-available, publishing barred, dormancy converts it to MIT), as the rule its own derivation
 * follows so ours agrees with it: ingredients summed from each one's first item, three quarters kept and divided by the output
 * count (a cooked item keeps its input's aspects divided by the count), the smallest candidate of the first recipe kind that
 * gives any, the order crafting, cooking, stonecutting, smithing; and its public contributor event and index interface.
 * Rejected: its code and every aspect value.
 */
public final class ThaumaturgeAspectRules implements IAspectRecipeContributor {

    private static final Logger LOG = LoggerFactory.getLogger("feedback/aspects");
    private static final float KEPT = 0.75f;
    private static final int CRAFTING = 0;
    private static final int COOKING = 1;
    private static final int STONECUTTING = 2;
    private static final int SMITHING = 3;
    private static final int KINDS = 4;

    private record Candidate(List<Ingredient> ingredients, int count) {}

    /** Item to its candidates by recipe kind: removed vanilla recipes for vanilla items, Engineering Table ones for the rest. */
    private final Map<Item, List<List<Candidate>>> candidates = new HashMap<>();
    private Map<Item, Item> replacements = Map.of();
    private Map<Item, AspectList> floors = Map.of();

    private ThaumaturgeAspectRules() {
    }

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterAspectContributorsEvent event) -> {
            ThaumaturgeAspectRules rules = new ThaumaturgeAspectRules();
            event.register(rules);
            AspectAdjust.adjuster = rules::adjust;
        });
    }

    @Override
    public void beginBuild(RecipeManager recipes, HolderLookup.Provider registries) {
        candidates.clear();
        replacements = AspectReplacements.map();
        floors = readFloors(registries);
        for (RecipeHolder<?> holder : recipes.getRecipes())
            if (holder.value() instanceof EngineeringRecipe engineering) {
                ItemStack out = engineering.getResultItem(registries);
                if (!out.isEmpty() && !BuiltInRegistries.ITEM.getKey(out.getItem()).getNamespace().equals("minecraft"))
                    add(out.getItem(), CRAFTING, new Candidate(List.copyOf(engineering.getIngredients()), out.getCount()));
            }
        int engineered = candidates.size();
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        ServerPacksSource.createVanillaPackSource().listResources(PackType.SERVER_DATA, "minecraft", "recipe", (file, supplier) -> {
            String path = file.getPath().substring("recipe/".length(), file.getPath().length() - ".json".length());
            if (recipes.byKey(ResourceLocation.withDefaultNamespace(path)).isPresent())
                return;
            try (Reader reader = new InputStreamReader(supplier.get(), StandardCharsets.UTF_8)) {
                Recipe.CODEC.parse(ops, JsonParser.parseReader(reader)).result().ifPresent(r -> removed(r, registries));
            } catch (IOException | RuntimeException e) {
                LOG.warn("vanilla recipe {} is unreadable: {}", file, e.toString());
            }
        });
        LOG.info("aspect rules: {} engineered items, {} vanilla items from removed recipes, {} replacements, {} floors",
                engineered, candidates.size() - engineered, replacements.size(), floors.size());
    }

    private void removed(Recipe<?> recipe, HolderLookup.Provider registries) {
        ItemStack out = recipe.getResultItem(registries);
        if (out.isEmpty())
            return;
        if (recipe instanceof CraftingRecipe) {
            add(out.getItem(), CRAFTING, new Candidate(List.copyOf(recipe.getIngredients()), out.getCount()));
        } else if (recipe instanceof AbstractCookingRecipe) {
            add(out.getItem(), COOKING, new Candidate(List.copyOf(recipe.getIngredients()), out.getCount()));
        } else if (recipe instanceof StonecutterRecipe) {
            add(out.getItem(), STONECUTTING, new Candidate(List.copyOf(recipe.getIngredients()), out.getCount()));
        } else if (recipe instanceof SmithingTransformRecipe smithing) {
            // The three slots have no getter; each is found by asking the recipe which items it takes there.
            add(out.getItem(), SMITHING, new Candidate(List.of(slot(smithing::isTemplateIngredient),
                    slot(smithing::isBaseIngredient), slot(smithing::isAdditionIngredient)), out.getCount()));
        }
    }

    private static Ingredient slot(Predicate<ItemStack> takes) {
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (!stack.isEmpty() && takes.test(stack))
                return Ingredient.of(stack);
        }
        return Ingredient.EMPTY;
    }

    private void add(Item item, int kind, Candidate candidate) {
        candidates.computeIfAbsent(item, i -> {
            List<List<Candidate>> kinds = new ArrayList<>();
            for (int k = 0; k < KINDS; k++)
                kinds.add(new ArrayList<>());
            return kinds;
        }).get(kind).add(candidate);
    }

    @Override
    public Optional<AspectList> derive(Item item, RecipeManager recipes, HolderLookup.Provider registries, IAspectIndex partial) {
        List<List<Candidate>> kinds = candidates.get(item);
        if (kinds == null)
            return Optional.empty();
        for (int kind = 0; kind < KINDS; kind++) {
            AspectList best = null;
            for (Candidate candidate : kinds.get(kind)) {
                AspectList out = sum(candidate, kind == COOKING, partial);
                if (!out.isEmpty() && (best == null || out.totalAmount() < best.totalAmount()))
                    best = out;
            }
            if (best != null)
                return Optional.of(best);
        }
        return Optional.empty();
    }

    private static AspectList sum(Candidate candidate, boolean cooked, IAspectIndex partial) {
        AspectList sum = AspectList.EMPTY;
        for (Ingredient ingredient : candidate.ingredients()) {
            ItemStack[] items = ingredient.getItems();
            if (items.length == 0)
                continue;
            for (AspectInstance entry : partial.of(items[0].getItem()).entries())
                sum = sum.add(entry);
        }
        int count = Math.max(1, candidate.count());
        AspectList out = AspectList.EMPTY;
        for (AspectInstance entry : sum.entries()) {
            float value = entry.amount() * (cooked ? 1f : KEPT) / count;
            int amount = !cooked && value >= KEPT && value < 1f ? 1 : (int) value;
            if (amount > 0)
                out = out.add(entry.aspect(), amount);
        }
        return out;
    }

    private Object adjust(Item item, Object current, Object index) {
        Item vanilla = replacements.get(item);
        if (vanilla != null)
            return ((IAspectIndex) index).of(vanilla);
        AspectList floor = floors.get(item);
        return floor == null ? current : ((AspectList) current).merge(floor);
    }

    private static Map<Item, AspectList> readFloors(HolderLookup.Provider registries) {
        Map<Item, AspectList> out = new HashMap<>();
        try (InputStream in = ThaumaturgeAspectRules.class.getResourceAsStream("/data/feedback/aspect_floors.json")) {
            if (in == null) {
                LOG.warn("aspect_floors.json is missing: run runData");
                return out;
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("values").entrySet()) {
                ResourceLocation id = ResourceLocation.parse(e.getKey());
                if (!BuiltInRegistries.ITEM.containsKey(id))
                    continue;
                AspectList list = AspectList.EMPTY;
                for (JsonElement a : e.getValue().getAsJsonArray()) {
                    JsonObject o = a.getAsJsonObject();
                    var aspect = Aspects.resolve(registries, ResourceKey.<IAspect>create(IAspect.REGISTRY_KEY,
                            ResourceLocation.parse(o.get("aspect").getAsString())));
                    if (aspect != null)
                        list = list.add(aspect, o.get("amount").getAsInt());
                }
                out.put(BuiltInRegistries.ITEM.get(id), list);
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("aspect_floors.json is unreadable", e);
        }
        return out;
    }
}

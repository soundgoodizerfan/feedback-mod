// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.aetherianartificer.townstead.work.order.ProductKinds;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * What Townstead cannot tell apart by item id and Feedback can by what the stack carries: a part made of one material from the same part made of
 * another (eight blades share one item), and one effect's potion from another's (every potion is one item). A product is registered when a recipe
 * that makes it is discovered; a stack is only ever one of these when it matches a registered product.
 *
 * <p>Interop only: the {@code ProductKinds.Kind} interface is Townstead's; nothing of its code is taken.
 */
final class BenchProducts implements ProductKinds.Kind {

    static final BenchProducts INSTANCE = new BenchProducts();

    private static final Map<ResourceLocation, ItemStack> SHOWN = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, ResourceLocation> BY_RECIPE = new ConcurrentHashMap<>();

    private BenchProducts() {
    }

    /** The product a stack is, or null when it carries nothing that sets it apart. */
    static ResourceLocation keyFor(ItemStack stack) {
        if (stack.isEmpty())
            return null;
        GearBuild.Fill fill = stack.get(FModular.FILL.get());
        if (fill != null && !fill.materials().isEmpty()) {
            ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String made = fill.materials().values().stream().map(m -> m.getNamespace() + "-" + m.getPath()).sorted().collect(java.util.stream.Collectors.joining("_"));
            return Feedback.id("bench/part/" + item.getNamespace() + "/" + item.getPath() + "/" + made);
        }
        if (stack.is(FItems.POTION.get())) {
            var state = stack.get(FDataComponents.POTION_STATE.get());
            if (state != null && state.effect().isPresent())
                return Feedback.id("bench/potion/" + state.effect().get().getNamespace() + "/" + state.effect().get().getPath());
        }
        return null;
    }

    /** Registers the product a recipe makes (when it has one) so the order sheet and the stock counts tell it from the plain item. */
    static void register(ResourceLocation recipeId, ItemStack made) {
        ResourceLocation key = keyFor(made);
        if (key == null)
            return;
        SHOWN.putIfAbsent(key, made.copy());
        BY_RECIPE.put(recipeId, key);
    }

    @Override
    public ResourceLocation keyOf(ItemStack stack) {
        ResourceLocation key = keyFor(stack);
        return key != null && SHOWN.containsKey(key) ? key : null;
    }

    @Override
    public ResourceLocation keyForRecipe(ResourceLocation recipeId) {
        return BY_RECIPE.get(recipeId);
    }

    @Override
    public boolean owns(ResourceLocation product) {
        return SHOWN.containsKey(product);
    }

    @Override
    public ResourceLocation item(ResourceLocation product) {
        ItemStack shown = SHOWN.get(product);
        return shown == null ? BuiltInRegistries.ITEM.getKey(net.minecraft.world.item.Items.AIR) : BuiltInRegistries.ITEM.getKey(shown.getItem());
    }

    @Override
    public ItemStack displayStack(ResourceLocation product) {
        ItemStack shown = SHOWN.get(product);
        return shown == null ? ItemStack.EMPTY : shown.copy();
    }

    @Override
    public String label(ResourceLocation product) {
        return null;
    }
}

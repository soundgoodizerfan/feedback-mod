// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.item.FluidBucketItem;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * One vanilla-style bucket ({@code <fluid>_bucket}) for every liquid this mod registers, made when the item registry fills:
 * fluids register before items, so the fluid registry is complete by then and a new fluid gets its bucket with no further change.
 * Gases (declared, {@link FluidPhase#GAS}) and the potion fluid (its potion rides on the stack, which a bucket cannot carry) get none.
 */
public final class FluidBuckets {

    private static final Map<Fluid, Item> BUCKETS = new LinkedHashMap<>();

    private FluidBuckets() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(FluidBuckets::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        event.register(Registries.ITEM, helper -> {
            for (Fluid fluid : BuiltInRegistries.FLUID) {
                var key = BuiltInRegistries.FLUID.getKey(fluid);
                if (!key.getNamespace().equals(Feedback.MOD_ID) || !fluid.defaultFluidState().isSource()
                        || io.github.soundgoodizerfan.feedback.core.fluid.Fluids.isGas(fluid) || key.getPath().equals("potion"))
                    continue;
                Item bucket = new FluidBucketItem(fluid, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET));
                helper.register(key.withSuffix("_bucket"), bucket);
                BUCKETS.put(fluid, bucket);
            }
        });
    }

    /** The bucket of {@code fluid}, empty when it has none. */
    public static ItemStack filled(Fluid fluid) {
        Item bucket = BUCKETS.get(fluid);
        return bucket == null ? ItemStack.EMPTY : new ItemStack(bucket);
    }

    public static Collection<Item> all() {
        return BUCKETS.values();
    }
}

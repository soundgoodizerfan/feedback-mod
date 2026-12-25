// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import java.util.LinkedHashMap;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FluidBuckets;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What the recipe browser and the creative tab can offer a liquid thermometer: each liquid as the bucket that holds it, each glass as a vessel. */
public final class LiquidThermometerPairs {

    private LiquidThermometerPairs() {
    }

    /** The highest melting point (Tu) of a liquid listed here: any melt fills a column, but a list of every molten metal in every glass is no use to read. */
    private static final float LISTED_MELTS_BY_TU = 50f;

    /** Material id to a bucket of it, for every material liquid near room heat that has a fluid of ours (molten or plain) or is plain water. */
    public static Map<ResourceLocation, ItemStack> buckets(Map<ResourceLocation, Material> materials) {
        Map<ResourceLocation, ItemStack> out = new LinkedHashMap<>();
        materials.forEach((id, m) -> {
            if (m.thermal().expansion().isEmpty() || m.thermal().boilingPoint().isEmpty()
                    || m.thermal().meltingPoint().filter(t -> t.value() <= LISTED_MELTS_BY_TU).isEmpty())
                return;
            for (String name : new String[] { id.getPath(), "molten_" + id.getPath() }) {
                var fluid = BuiltInRegistries.FLUID.getOptional(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), name));
                if (fluid.isPresent() && !FluidBuckets.filled(fluid.get()).isEmpty()) {
                    out.putIfAbsent(id, FluidBuckets.filled(fluid.get()));
                    return;
                }
            }
            if (id.equals(Feedback.id("water")))
                out.put(id, new ItemStack(Items.WATER_BUCKET));
        });
        return out;
    }

    /** Material id to the stack of a glass in a form the recipe takes: a bottle, else an ingot. */
    public static Map<ResourceLocation, ItemStack> vessels(Map<ResourceLocation, Material> materials) {
        Map<ResourceLocation, ItemStack> out = new LinkedHashMap<>();
        materials.forEach((id, m) -> {
            if (m.kind().filter(k -> k == Material.Kind.GLASS).isEmpty())
                return;
            m.stack(id, "bottle").or(() -> m.stack(id, "ingot")).ifPresent(s -> out.put(id, s));
        });
        return out;
    }
}

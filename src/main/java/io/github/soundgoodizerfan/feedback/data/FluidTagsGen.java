// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.data;

import java.util.concurrent.CompletableFuture;

import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.FluidTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.Tags;

/**
 * Publishes every Feedback fluid and gas under the conventional {@code c:} fluid tags so foreign pumps, tanks,
 * buckets and recipes can find it without knowing an id of ours.
 *
 * <p>Two kinds of tag, both read off the registered fluids, so a new metal or gas needs nothing here:
 * <ul>
 * <li>{@code c:<name>} for the fluid's own name, flowing variants folded in ({@code c:molten_copper},
 * {@code c:crude_oil}, {@code c:hydrogen}).</li>
 * <li>{@link Tags.Fluids#GASEOUS} for every fluid declared a gas ({@code Fluids.isGas}, the one answer the tanks and pipes
 * and fume rules read), not a density sign.</li>
 * </ul>
 */
public final class FluidTagsGen extends FluidTagsProvider {

    public FluidTagsGen(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper helper) {
        super(output, lookup, Feedback.MOD_ID, helper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Sorted, so the files are stable between runs whatever order the registry iterates in.
        var sorted = BuiltInRegistries.FLUID.entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey(java.util.Comparator.comparing(k -> k.location().toString())))
                .toList();
        for (var entry : sorted) {
            ResourceLocation id = entry.getKey().location();
            if (!Feedback.MOD_ID.equals(id.getNamespace())) continue;
            Fluid fluid = entry.getValue();
            String name = id.getPath().endsWith("_flowing")
                    ? id.getPath().substring(0, id.getPath().length() - "_flowing".length())
                    : id.getPath();
            // A metal that goes by another name in the common tags (cast iron is plain iron, pure iron is pure_iron) is tagged by that name here too.
            boolean molten = name.startsWith("molten_");
            String base = molten ? name.substring("molten_".length()) : name;
            var material = io.github.soundgoodizerfan.feedback.registry.FormItems.materials().get(Feedback.id(base));
            if (material != null)
                name = (molten ? "molten_" : "") + material.tagName(Feedback.id(base));
            FormData.put(tag(TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", name))), BuiltInRegistries.FLUID, fluid);
            if (io.github.soundgoodizerfan.feedback.core.fluid.Fluids.isGas(fluid)) FormData.put(tag(Tags.Fluids.GASEOUS), BuiltInRegistries.FLUID, fluid);
        }
    }
}

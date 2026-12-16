// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.fluid;

import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FFluidTypes;
import io.github.soundgoodizerfan.feedback.registry.FluidPhase;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import org.jetbrains.annotations.Nullable;

/**
 * What a fluid is, once. Every question the machines, pipes, buckets, tags, hazards and vehicles ask about "is this a gas" and "what material is
 * this" goes through here, so none of them can disagree: the phase a fluid was declared with ({@link FFluidTypes}), and the material filed under
 * its id (a molten fluid is the material without its {@code molten_} prefix).
 */
public final class Fluids {

    private Fluids() {
    }

    /** The material id {@code fluid} is: filed under its own id, else under its id without {@code molten_}. Empty for a fluid that is no material. */
    public static Optional<ResourceLocation> materialId(Map<ResourceLocation, Material> materials, Fluid fluid) {
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
        if (materials.containsKey(id))
            return Optional.of(id);
        if (id.getPath().startsWith("molten_")) {
            ResourceLocation base = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath().substring("molten_".length()));
            if (materials.containsKey(base))
                return Optional.of(base);
        }
        return Optional.empty();
    }

    /** The material {@code fluid} is, or null. */
    @Nullable
    public static Material material(Fluid fluid) {
        var materials = MaterialTable.get().materials();
        return materialId(materials, fluid).map(materials::get).orElse(null);
    }

    /** The material of {@code stack}'s fluid, or null for an empty stack or a fluid that is no material. */
    @Nullable
    public static Material material(FluidStack stack) {
        return stack.isEmpty() ? null : material(stack.getFluid());
    }

    /**
     * The phase of {@code fluid}: as declared for a Feedback fluid (flowing variants are their source's). A fluid of another mod declares none, so
     * its type's density sign is the one honest answer there: below zero is a gas.
     */
    public static FluidPhase phase(Fluid fluid) {
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
        if (id.getNamespace().equals(Feedback.MOD_ID)) {
            String name = id.getPath().endsWith("_flowing") ? id.getPath().substring(0, id.getPath().length() - "_flowing".length()) : id.getPath();
            return FFluidTypes.phase(name);
        }
        return fluid.getFluidType().getDensity() < 0 ? FluidPhase.GAS : FluidPhase.LIQUID;
    }

    public static boolean isGas(Fluid fluid) {
        return phase(fluid) == FluidPhase.GAS;
    }

    public static boolean isGas(FluidStack stack) {
        return !stack.isEmpty() && isGas(stack.getFluid());
    }
}

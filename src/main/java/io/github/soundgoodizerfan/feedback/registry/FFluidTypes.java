// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.Feedback;

import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * One {@link FluidType} per fluid of ours, registered by looping {@link FluidDef#ALL}.
 *
 * <h2>Why a type per metal rather than one shared type</h2>
 * Tint is a property of the {@link FluidType}, not of the {@link net.minecraft.world.level.material.Fluid}
 * instance -- {@code IClientFluidTypeExtensions} is registered per type (see
 * {@link io.github.soundgoodizerfan.feedback.client.FClientFluids}) -- so molten copper reading
 * orange and molten iron reading white-hot costs one type each. There is nothing else to say
 * about any of these that is not already said once in {@link FFluids}, so this class is a plain
 * list rather than a table -- unlike {@code Material} or {@code ThermalProcess}, a fluid's identity
 * has to be code (registration happens at class load), so there is no datapack version of this
 * one to keep parallel.
 */
public final class FFluidTypes {

    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, Feedback.MOD_ID);

    /** The declared phase of each of our fluids, by name: filled as they are declared (class load), so buckets and tags can ask before the types are bound. */
    private static final java.util.Map<String, FluidPhase> PHASES = new java.util.HashMap<>();

    private static final java.util.Map<String, DeferredHolder<FluidType, FluidType>> TYPES = new java.util.LinkedHashMap<>();

    static {
        for (FluidDef def : FluidDef.ALL) {
            PHASES.put(def.name(), def.phase());
            TYPES.put(def.name(), register(def));
        }
    }

    /** The fluid type of the fluid named {@code name} (see {@link FluidDef#ALL}). */
    public static DeferredHolder<FluidType, FluidType> type(String name) {
        DeferredHolder<FluidType, FluidType> found = TYPES.get(name);
        if (found == null)
            throw new IllegalArgumentException("no fluid named " + name);
        return found;
    }

    /** The phase {@code name} was declared with (flowing variants are asked by their source's name). */
    public static FluidPhase phase(String name) {
        return PHASES.getOrDefault(name, FluidPhase.LIQUID);
    }

    private static DeferredHolder<FluidType, FluidType> register(FluidDef def) {
        return FLUID_TYPES.register(def.name(), () -> {
            FluidType.Properties properties = FluidType.Properties.create()
                    .descriptionId("fluid.feedback." + def.name())
                    .density(def.density())
                    .viscosity(def.viscosity())
                    .temperature(def.temperature())
                    .canConvertToSource(false)
                    .canSwim(false)
                    .canDrown(false)
                    .canExtinguish(false)
                    .canHydrate(false)
                    .supportsBoating(false);
            if (def.kind() == FluidDef.Kind.MOLTEN)
                properties.lightLevel(15);
            else if (def.kind() == FluidDef.Kind.STEAM)
                properties.lightLevel(0);
            return new BucketedFluidType(properties);
        });
    }

    private FFluidTypes() {
    }

    public static void register(net.neoforged.bus.api.IEventBus modBus) {
        FLUID_TYPES.register(modBus);
    }
}

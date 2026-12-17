// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Molten metal, and Steam, as real {@link Fluid}s rather than lightweight stand-ins.
 *
 * <h2>Placed, for the molten metals</h2>
 * Every molten fluid has a world block ({@link FMoltenBlocks}, {@code process/MoltenBlock}) through the properties helpers below, so a
 * smeltery breach and a copper bucket can set a melt down: it burns, lights what can burn and sets into slag. The other fluids here
 * (steam, petroleum cuts, gases) still have neither a block nor a bucket: placing one is a design question of its own and stays `[OPEN]`.
 *
 * <h2>Still and flowing</h2>
 * {@code BaseFlowingFluid} models a fluid as a source/flowing pair unconditionally, the same
 * shape {@code Fluids.WATER}/{@code Fluids.LAVA} use. The flowing variant is reached only for the molten metals, where a placed source
 * spreads.
 */
public final class FFluids {

    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(
            net.minecraft.core.registries.Registries.FLUID, Feedback.MOD_ID);

    private static final java.util.Map<String, DeferredHolder<Fluid, Fluid>> SOURCES = new java.util.LinkedHashMap<>(),
            FLOWING = new java.util.LinkedHashMap<>();

    static {
        for (FluidDef def : FluidDef.ALL) {
            SOURCES.put(def.name(), FLUIDS.register(def.name(), () -> new BaseFlowingFluid.Source(properties(def))));
            FLOWING.put(def.name(), FLUIDS.register(def.name() + "_flowing", () -> new BaseFlowingFluid.Flowing(properties(def))));
        }
    }

    /** The still fluid named {@code name} (see {@link FluidDef#ALL}). */
    public static DeferredHolder<Fluid, Fluid> source(String name) {
        DeferredHolder<Fluid, Fluid> found = SOURCES.get(name);
        if (found == null)
            throw new IllegalArgumentException("no fluid named " + name);
        return found;
    }

    /** The flowing variant of the fluid named {@code name}. */
    public static DeferredHolder<Fluid, Fluid> flowing(String name) {
        DeferredHolder<Fluid, Fluid> found = FLOWING.get(name);
        if (found == null)
            throw new IllegalArgumentException("no fluid named " + name);
        return found;
    }

    /**
     * Each registered fluid's own properties instance, built lazily by the registry's own supplier: by the time either supplier runs (a registry event,
     * well after class init) every holder referenced here is assigned. A placed melt also gets its world block.
     */
    private static BaseFlowingFluid.Properties properties(FluidDef def) {
        BaseFlowingFluid.Properties properties = new BaseFlowingFluid.Properties(FFluidTypes.type(def.name()), source(def.name()), flowing(def.name()));
        return def.kind() == FluidDef.Kind.MOLTEN ? FMoltenBlocks.placed(properties, def.name()) : properties;
    }

    private FFluids() {
    }

    public static void register(IEventBus modBus) {
        FLUIDS.register(modBus);
        MoltenMetals.register(modBus);
        FMoltenBlocks.register(modBus);
        DyeFluids.register(modBus);
        Liquors.register(modBus);
        FluidBuckets.register(modBus);
    }
}

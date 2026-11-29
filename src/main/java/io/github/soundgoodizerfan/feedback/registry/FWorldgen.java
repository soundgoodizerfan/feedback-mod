// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.worldgen.OreVeinFeature;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class FWorldgen {

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Feedback.MOD_ID);

    /** The one feature every deposit in {@code data/<ns>/ore_vein/} is placed by. */
    public static final DeferredHolder<Feature<?>, OreVeinFeature> ORE_VEIN = FEATURES.register("ore_vein",
            () -> new OreVeinFeature(NoneFeatureConfiguration.CODEC));

    /** Places the oil basins' seeps and tar patches (petrochemistry spec 2.3); the basin itself is data, not blocks. */
    public static final DeferredHolder<Feature<?>, io.github.soundgoodizerfan.feedback.geology.BasinFeature> BASIN = FEATURES.register("basin",
            () -> new io.github.soundgoodizerfan.feedback.geology.BasinFeature(NoneFeatureConfiguration.CODEC));

    /** A crashed craft on the acid-cloud world's ground: a holed iron hull and a salvage locker. */
    public static final DeferredHolder<Feature<?>, io.github.soundgoodizerfan.feedback.worldgen.WreckFeature> WRECK = FEATURES.register("wreck",
            () -> new io.github.soundgoodizerfan.feedback.worldgen.WreckFeature(NoneFeatureConfiguration.CODEC));

    /** Stands traffic cameras on poles: anywhere, far more often beside a road. */
    public static final DeferredHolder<Feature<?>, io.github.soundgoodizerfan.feedback.worldgen.BlockCameraFeature> BLOCK_CAMERA = FEATURES.register("block_camera",
            () -> new io.github.soundgoodizerfan.feedback.worldgen.BlockCameraFeature(NoneFeatureConfiguration.CODEC));

    /** Standing rock and crystal on the planets: the acid-cloud world's eroded pinnacles and the crystal world's spires. */
    public static final DeferredHolder<Feature<?>, io.github.soundgoodizerfan.feedback.worldgen.SpireFeature> SPIRE = FEATURES.register("spire",
            () -> new io.github.soundgoodizerfan.feedback.worldgen.SpireFeature(io.github.soundgoodizerfan.feedback.worldgen.SpireFeature.Config.CODEC));

    public static void register(IEventBus modBus) {
        FEATURES.register(modBus);
    }
}

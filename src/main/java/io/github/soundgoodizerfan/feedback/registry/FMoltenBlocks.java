// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.MoltenBlock;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The world block of every molten fluid ({@link MoltenBlock}): one per metal in {@link MoltenMetals#IDS} that is registered, and one per
 * hand-registered melt in {@link FFluids}. A fluid asks for its block through {@link #placed}, which also sets how a melt flows (as
 * lava does: slow, short).
 */
public final class FMoltenBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);

    /** The melts {@link FFluids} registers by hand. */
    private static final List<String> HAND = List.of("molten_wrought_iron", "molten_cast_iron", "molten_cast_netherite", "molten_slag",
            "molten_bronze", "molten_brass", "molten_solder_leaded", "molten_solder_free", "molten_glass", "molten_quartz_glass");

    /** Every molten fluid name with a block, filled as {@link MoltenMetals} registers its fluids. */
    private static final List<String> NAMES = new ArrayList<>();

    static {
        HAND.forEach(FMoltenBlocks::add);
    }

    private FMoltenBlocks() {
    }

    /** Called once per generated molten fluid, before the block register is wired to the bus. */
    static void add(String fluidName) {
        NAMES.add(fluidName);
        BLOCKS.register(fluidName, () -> new MoltenBlock(fluidName, fluid(fluidName), BlockBehaviour.Properties.of()
                .mapColor(MapColor.FIRE).replaceable().noCollission().strength(100f).noLootTable().pushReaction(PushReaction.DESTROY)
                .lightLevel(state -> cool(fluidName) ? 0 : 15).liquid().sound(SoundType.EMPTY).randomTicks()));
    }

    /** A melt that is liquid at room temperature (mercury) is a cool dark liquid: it gives no light, burns nothing and never sets. */
    public static boolean cool(String fluidName) {
        return MoltenMetals.LIQUID_AT_AMBIENT.contains(fluidName.startsWith("molten_") ? fluidName.substring("molten_".length()) : fluidName);
    }

    /** Fluids register before blocks, so the source is there when a block is built. */
    private static FlowingFluid fluid(String fluidName) {
        return (FlowingFluid) BuiltInRegistries.FLUID.get(Feedback.id(fluidName));
    }

    /** {@code properties} with the world block of {@code fluidName} and lava's pace. */
    public static BaseFlowingFluid.Properties placed(BaseFlowingFluid.Properties properties, String fluidName) {
        Supplier<LiquidBlock> block = () -> (LiquidBlock) BuiltInRegistries.BLOCK.get(Feedback.id(fluidName));
        return properties.block(block).bucket(() -> FluidBuckets.filled(BuiltInRegistries.FLUID.get(Feedback.id(fluidName))).getItem())
                .tickRate(30).slopeFindDistance(2).levelDecreasePerBlock(2).explosionResistance(100f);
    }

    public static List<String> names() {
        return NAMES;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}

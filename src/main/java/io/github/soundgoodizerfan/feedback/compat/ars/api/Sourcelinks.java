// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import java.util.List;

import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the crystal sourcelinks, here and not with the other blocks because their block entities are Ars classes: without Ars they do not exist. */
final class Sourcelinks {

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Feedback.MOD_ID);

    private static final DeferredBlock<CrystalSourcelinkBlock> THERMAL = BLOCKS.register("thermal_sourcelink",
            () -> new CrystalSourcelinkBlock(properties(), ThermalSourcelinkBlockEntity::new, 10, 14));
    private static final DeferredBlock<CrystalSourcelinkBlock> RADIANT = BLOCKS.register("radiant_sourcelink",
            () -> new CrystalSourcelinkBlock(properties(), RadiantSourcelinkBlockEntity::new, 16, 15));
    private static final DeferredBlock<ResonantSourcelinkBlock> RESONANT = BLOCKS.register("resonant_sourcelink",
            () -> new ResonantSourcelinkBlock(properties()));

    static final List<DeferredItem<BlockItem>> LINKS = List.of(ITEMS.registerSimpleBlockItem(THERMAL), ITEMS.registerSimpleBlockItem(RADIANT),
            ITEMS.registerSimpleBlockItem(RESONANT));

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ThermalSourcelinkBlockEntity>> THERMAL_ENTITY =
            ENTITIES.register("thermal_sourcelink", () -> BlockEntityType.Builder.of(ThermalSourcelinkBlockEntity::new, THERMAL.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RadiantSourcelinkBlockEntity>> RADIANT_ENTITY =
            ENTITIES.register("radiant_sourcelink", () -> BlockEntityType.Builder.of(RadiantSourcelinkBlockEntity::new, RADIANT.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResonantSourcelinkBlockEntity>> RESONANT_ENTITY =
            ENTITIES.register("resonant_sourcelink", () -> BlockEntityType.Builder.of(ResonantSourcelinkBlockEntity::new, RESONANT.get()).build(null));

    private Sourcelinks() {
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().strength(2f, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE).noOcclusion();
    }

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        io.github.soundgoodizerfan.feedback.compat.Interop.register(io.github.soundgoodizerfan.feedback.compat.Interop.ARS_NOUVEAU, ITEMS, modBus);
        ENTITIES.register(modBus);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient())
            SourcelinkRenderer.init(modBus);
        modBus.addListener((RegisterCapabilitiesEvent event) -> {
            for (var type : List.of(THERMAL_ENTITY, RADIANT_ENTITY, RESONANT_ENTITY))
                event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, type.get(), (link, side) -> link.getSourceStorage());
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().location().getNamespace().equals(Feedback.MOD_ID) && event.getParentEntries().stream()
                    .anyMatch(stack -> stack.is(io.github.soundgoodizerfan.feedback.registry.FItems.SOURCE_HEARTH.get())))
                LINKS.forEach(link -> event.accept(link.get()));
            // The volcanic sourcelink, whose place the thermal one takes, is not offered.
            var volcanic = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ars_nouveau", "volcanic_sourcelink"));
            for (var stack : List.copyOf(event.getParentEntries()))
                if (stack.is(volcanic))
                    event.remove(stack, net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        });
    }
}

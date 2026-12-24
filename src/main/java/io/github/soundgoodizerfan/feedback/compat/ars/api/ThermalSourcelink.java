// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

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

/** Registers the Thermal Sourcelink, here and not with the other blocks because its block entity is an Ars class: without Ars it does not exist. */
final class ThermalSourcelink {

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Feedback.MOD_ID);

    static final DeferredBlock<ThermalSourcelinkBlock> BLOCK = BLOCKS.register("thermal_sourcelink",
            () -> new ThermalSourcelinkBlock(BlockBehaviour.Properties.of().strength(2f, 6f).requiresCorrectToolForDrops().sound(SoundType.STONE).noOcclusion()));
    static final DeferredItem<BlockItem> ITEM = ITEMS.registerSimpleBlockItem(BLOCK);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ThermalSourcelinkBlockEntity>> BLOCK_ENTITY =
            ENTITIES.register("thermal_sourcelink", () -> BlockEntityType.Builder.of(ThermalSourcelinkBlockEntity::new, BLOCK.get()).build(null));

    private ThermalSourcelink() {
    }

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, BLOCK_ENTITY.get(),
                (link, side) -> link.getSourceStorage()));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().location().getNamespace().equals(Feedback.MOD_ID) && event.getParentEntries().stream()
                    .anyMatch(stack -> stack.is(io.github.soundgoodizerfan.feedback.registry.FItems.SOURCE_HEARTH.get())))
                event.accept(ITEM.get());
            // The volcanic sourcelink, whose place this block takes, is not offered.
            var volcanic = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ars_nouveau", "volcanic_sourcelink"));
            for (var stack : java.util.List.copyOf(event.getParentEntries()))
                if (stack.is(volcanic))
                    event.remove(stack, net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        });
    }
}

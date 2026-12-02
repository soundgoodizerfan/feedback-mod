// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FCreativeTabs;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Goety interop blocks, in their own registers so the shared registries stay untouched. They are always registered and hidden
 * without Goety ({@code compat/Interop}: out of the creative tabs and JEI); their recipes carry the {@code goety} load condition.
 */
public final class GoetyRegistry {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Feedback.MOD_ID);

    public static final DeferredBlock<SoulGaugeBlock> SOUL_GAUGE = BLOCKS.register("soul_gauge",
            () -> new SoulGaugeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5f).sound(SoundType.METAL)));
    public static final DeferredBlock<SoulCoilBlock> SOUL_COIL = BLOCKS.register("soul_coil",
            () -> new SoulCoilBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.0f).sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> SOUL_GAUGE_ITEM = ITEMS.registerSimpleBlockItem(SOUL_GAUGE);
    public static final DeferredItem<BlockItem> SOUL_COIL_ITEM = ITEMS.registerSimpleBlockItem(SOUL_COIL);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SoulGaugeBlockEntity>> SOUL_GAUGE_BE = BLOCK_ENTITIES.register("soul_gauge",
            () -> BlockEntityType.Builder.of(SoulGaugeBlockEntity::new, SOUL_GAUGE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SoulCoilBlockEntity>> SOUL_COIL_BE = BLOCK_ENTITIES.register("soul_coil",
            () -> BlockEntityType.Builder.of(SoulCoilBlockEntity::new, SOUL_COIL.get()).build(null));

    private GoetyRegistry() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(GoetyRegistry::tabs);
    }

    /** Whether {@code item} is one of these and Goety is absent (read by {@code Interop.hidden}). */
    public static boolean hidden(Item item) {
        return (item == SOUL_GAUGE_ITEM.get() || item == SOUL_COIL_ITEM.get()) && !ModList.get().isLoaded(GoetyLink.MOD);
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        if (!ModList.get().isLoaded(GoetyLink.MOD))
            return;
        if (event.getTabKey().equals(FCreativeTabs.CONTROL.getKey()))
            event.accept(SOUL_GAUGE_ITEM.get());
        else if (event.getTabKey().equals(FCreativeTabs.MACHINES.getKey()))
            event.accept(SOUL_COIL_ITEM.get());
    }
}

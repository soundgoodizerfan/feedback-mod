// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.malum;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FCreativeTabs;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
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

/** The Malum interop things (Soul Trigger block, Spirit Gauge instrument) in their own registers; hidden without Malum ({@code Interop.hidden}). */
public final class MalumRegistry {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Feedback.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Feedback.MOD_ID);

    public static final DeferredBlock<SoulTriggerBlock> SOUL_TRIGGER = BLOCKS.register("soul_trigger",
            () -> new SoulTriggerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.5f).sound(SoundType.METAL)));
    public static final DeferredItem<BlockItem> SOUL_TRIGGER_ITEM = ITEMS.registerSimpleBlockItem(SOUL_TRIGGER);
    public static final DeferredItem<Item> SPIRIT_GAUGE = ITEMS.register("spirit_gauge", () -> new SpiritGaugeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SoulTriggerBlockEntity>> SOUL_TRIGGER_BE = BLOCK_ENTITIES.register("soul_trigger",
            () -> BlockEntityType.Builder.of(SoulTriggerBlockEntity::new, SOUL_TRIGGER.get()).build(null));

    private MalumRegistry() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(MalumRegistry::tabs);
    }

    public static boolean hidden(Item item) {
        return (item == SOUL_TRIGGER_ITEM.get() || item == SPIRIT_GAUGE.get()) && !MalumCompat.loaded();
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        if (!MalumCompat.loaded())
            return;
        if (event.getTabKey().equals(FCreativeTabs.CONTROL.getKey()))
            event.accept(SOUL_TRIGGER_ITEM.get());
        else if (event.getTabKey().equals(FCreativeTabs.TOOLS.getKey()))
            event.accept(SPIRIT_GAUGE.get());
    }
}

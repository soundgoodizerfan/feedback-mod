// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FCreativeTabs;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.item.UpgradeOrbItem;
import io.redspace.ironsspellbooks.registries.ComponentRegistry;
import io.redspace.ironsspellbooks.registries.UpgradeOrbTypeRegistry;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The nuclear rune and its upgrade orb: items that only exist with Iron's, whose orb class they are. */
final class IronsItems {

    private IronsItems() {
    }

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Feedback.MOD_ID);

    static final DeferredItem<Item> NUCLEAR_RUNE = ITEMS.registerItem("nuclear_rune", Item::new);

    static final DeferredItem<Item> NUCLEAR_UPGRADE_ORB = ITEMS.registerItem("nuclear_upgrade_orb", properties -> new UpgradeOrbItem(
            properties.rarity(Rarity.UNCOMMON).fireResistant().component(ComponentRegistry.UPGRADE_ORB_TYPE,
                    ResourceKey.create(UpgradeOrbTypeRegistry.UPGRADE_ORB_REGISTRY_KEY,
                            ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "nuclear_power")))));

    static void register(IEventBus modBus) {
        io.github.soundgoodizerfan.feedback.compat.Interop.register(io.github.soundgoodizerfan.feedback.compat.Interop.IRONS_SPELLBOOKS, ITEMS, modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTab() == FCreativeTabs.MATERIALS.get()) {
                event.accept(NUCLEAR_RUNE.get());
                event.accept(NUCLEAR_UPGRADE_ORB.get());
            }
        });
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.apotheosis;

import java.lang.reflect.Constructor;
import java.util.function.Predicate;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FWeapons;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * The {@code feedback:gun} loot category of Apotheosis (MIT, Shadows-of-Fire, read at {@code 1.21}, commit {@code 84e27e7}): the registry
 * {@code apotheosis:loot_category} holds {@code LootCategory} objects built in code (a stack predicate, a slot group, a priority), so ours is made by reflection
 * and registered into it when Apotheosis is loaded. Every gun is the one item {@code feedback:gun}, so the predicate tests that item (the digest allows an id test for a type
 * with exactly one id). Affixes and the gem that name {@code feedback:gun} are data ({@code data/feedback/affixes}, {@code data/feedback/gems}). Taken: the
 * registry, the category constructor and the hand slot group. Rejected: their bow category (it would turn a gun into a bow for affix purposes).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class ApothicGuns {

    private static final ResourceLocation REGISTRY = ResourceLocation.parse("apotheosis:loot_category");

    private ApothicGuns() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (!ModList.get().isLoaded(ApothicCarry.MOD) || !event.getRegistryKey().location().equals(REGISTRY))
            return;
        try {
            Class<?> category = Class.forName("dev.shadowsoffire.apotheosis.loot.LootCategory");
            Class<?> group = Class.forName("dev.shadowsoffire.apothic_attributes.modifiers.EntitySlotGroup");
            Object hand = Class.forName("dev.shadowsoffire.apothic_attributes.api.ALObjects$EquipmentSlotGroups").getField("HAND").get(null);
            Constructor<?> make = category.getConstructor(Predicate.class, group, int.class);
            Predicate<ItemStack> isGun = stack -> stack.is(FWeapons.GUN.get());
            event.register((ResourceKey<? extends Registry<Object>>) event.getRegistryKey(), Feedback.id("gun"), () -> {
                try {
                    return make.newInstance(isGun, hand, 900);
                } catch (ReflectiveOperationException broken) {
                    throw new IllegalStateException("could not build the gun loot category", broken);
                }
            });
        } catch (ReflectiveOperationException missing) {
            Feedback.LOGGER.warn("apotheosis is loaded but its loot category class was not found: no gun affixes", missing);
        }
    }
}

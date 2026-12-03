// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearWorks;

import io.redspace.ironsspellbooks.api.attribute.MagicPercentAttribute;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.registries.SoundRegistry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The nuclear school: a school of Iron's magic registered beside its nine, with its own power and resistance attributes on every living
 * thing, uranium glass as the Scroll Forge focus and Feedback's nuclear damage.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks (All Rights Reserved; addons that use it as a dependency are permitted by its licence): the
 * school and attribute registries as its API offers them. Rejected: its school figures, colours and art.
 */
final class IronsSchool {

    private IronsSchool() {
    }

    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "nuclear");

    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, Feedback.MOD_ID);
    private static final DeferredRegister<SchoolType> SCHOOLS = DeferredRegister.create(SchoolRegistry.SCHOOL_REGISTRY_KEY, Feedback.MOD_ID);

    static final DeferredHolder<Attribute, Attribute> POWER = ATTRIBUTES.register("nuclear_spell_power",
            () -> new MagicPercentAttribute("attribute.feedback.nuclear_spell_power", 1.0, -100, 100).setSyncable(true));
    static final DeferredHolder<Attribute, Attribute> RESIST = ATTRIBUTES.register("nuclear_magic_resist",
            () -> new MagicPercentAttribute("attribute.feedback.nuclear_magic_resist", 1.0, -100, 100).setSyncable(true));

    private static final TagKey<Item> FOCUS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "nuclear_focus"));

    static final DeferredHolder<SchoolType, SchoolType> NUCLEAR = SCHOOLS.register("nuclear", () -> new SchoolType(ID, FOCUS,
            Component.translatable("school.feedback.nuclear").withStyle(Style.EMPTY.withColor(0x7CFF4A)), POWER, RESIST,
            SoundRegistry.EVOCATION_CAST, NuclearWorks.MAGIC));

    static void register(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        SCHOOLS.register(modBus);
        modBus.addListener((EntityAttributeModificationEvent event) -> event.getTypes().forEach(type -> {
            for (var attribute : ATTRIBUTES.getEntries())
                if (!event.has(type, attribute))
                    event.add(type, attribute);
        }));
    }
}

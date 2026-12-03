// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.modular.type.ModularTypes;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.weapon.spell.SchoolElements;
import io.github.soundgoodizerfan.feedback.weapon.spell.SpellSide;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;

/** What the parts of a modular spellbook or staff are worth to a caster, read off their materials. Figures invented. */
final class IronsFigures {

    private IronsFigures() {
    }

    private static final String[] SCHOOLS = {"irons_spellbooks:fire", "irons_spellbooks:ice", "irons_spellbooks:lightning",
            "irons_spellbooks:holy", "irons_spellbooks:ender", "irons_spellbooks:blood", "irons_spellbooks:evocation",
            "irons_spellbooks:nature", "irons_spellbooks:eldritch", "feedback:nuclear"};

    /** A school gains this much power per point of its element's capacity above the floor. */
    private static final double SCHOOL_PER_POINT = 0.004;
    private static final int SCHOOL_FLOOR = 15;

    /** A part of the design in the named role with its material, or null. */
    record Held(ModularDesign.Part part, Material material) {
    }

    @Nullable
    static Held role(ModularDesign design, String name) {
        ModularType type = ModularTypes.known(design.type());
        if (type == null)
            return null;
        for (ModularDesign.Part part : design.parts()) {
            ModularType.Role role = type.roles().get(part.role());
            Material m = MaterialTable.get().materials().get(part.material());
            if (role != null && m != null && role.name().equals(name))
                return new Held(part, m);
        }
        return null;
    }

    /** The school power attributes {@code material} lends at {@code share} of full, by the capacity of each school's element. */
    static void schools(Material material, double share, Map<Holder<Attribute>, Double> into) {
        var materials = MaterialTable.get().materials();
        for (String school : SCHOOLS) {
            SpellSide side = SchoolElements.of(school);
            int over = AttunementField.capacity(material, side.element(), side.mirror(), materials) - SCHOOL_FLOOR;
            if (over <= 0)
                continue;
            int cut = school.indexOf(':');
            add(into, school.substring(0, cut), school.substring(cut + 1) + "_spell_power", over * SCHOOL_PER_POINT * share);
        }
    }

    static void add(Map<Holder<Attribute>, Double> into, String namespace, String path, double amount) {
        BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath(namespace, path))
                .ifPresent(attribute -> into.merge(attribute, amount, Double::sum));
    }

    static void each(Map<Holder<Attribute>, Double> from, BiConsumer<Holder<Attribute>, Double> out) {
        new LinkedHashMap<>(from).forEach((attribute, amount) -> {
            if (Math.abs(amount) > 1.0E-4)
                out.accept(attribute, amount);
        });
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Modular items held in modular items. A family that declares a {@link #nestForm} (a suit module) makes finished
 * items that a role listing that form takes whole: the Engineering Table seats the stack, {@link GearBuild.Fill#held} keeps it, and the
 * holder's bake reads the held item's own baked figures, so a held item's own held items count in turn. Nothing is flattened: the held
 * item keeps its design, wear and attunements and comes out whole when the holder is taken apart.
 *
 * <p>A held item is found like any other stack, as a {@link Material.Located} in the nest form and the material of its wearing part,
 * which is how every slot, role and audit already reads a stack.
 */
public final class ModularNest {

    private ModularNest() {
    }

    /** The forms of components a role reads the state of, as against a finished modular item held for what it is. */
    public static final java.util.Set<String> COMPONENT_FORMS = java.util.Set.of("circuit", "power_cell", "motor", "spell_core", "mounted_gun", "punch_card",
            "blob_disk", "endernet_pair", "kill_counter");

    /** The nest form of {@code stack}, or empty if it is not a finished item that can be held. */
    public static String form(ItemStack stack) {
        if (stack.isEmpty())
            return "";
        // a live circuit is a held component too, read through Circuit.of
        if (stack.has(io.github.soundgoodizerfan.feedback.registry.FDataComponents.CIRCUIT.get())
                && io.github.soundgoodizerfan.feedback.process.Circuit.of(stack).live())
            return "circuit";
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem)
            return "spell_core";
        // a disk with a blob is no program medium, though a floppy disk is a program card: held for its blob
        if (io.github.soundgoodizerfan.feedback.control.computer.ComputerApps.isApp(stack))
            return "blob_disk";
        // a counter is held for the kills on it
        if (stack.is(io.github.soundgoodizerfan.feedback.registry.FItems.KILL_COUNTER.get()))
            return "kill_counter";
        // a punch card is held for its printed program, read off the card itself
        if (stack.is(io.github.soundgoodizerfan.feedback.registry.FTags.PUNCH_CARDS))
            return "punch_card";
        // a bonded endernet upgrade is held for its pair, read off the stack
        if (stack.getItem() instanceof io.github.soundgoodizerfan.feedback.item.EndernetUpgradeItem
                && io.github.soundgoodizerfan.feedback.item.EndernetUpgradeItem.pairOf(stack) != null)
            return "endernet_pair";
        GearBuild build = ModularStacks.build(stack);
        if (build == null)
            return "";
        GearType type = GearData.known().types().get(build.type());
        String form = type == null ? "" : nestForm(type);
        // a gun is held only if it was built for a mount
        return form.equals("mounted_gun") && !io.github.soundgoodizerfan.feedback.suit.SuitMounts.gripped(stack) ? "" : form;
    }

    /** The form a finished item of {@code type} takes when held in another item's socket, or empty if it cannot be held. */
    public static String nestForm(GearType type) {
        return switch (type.behaviour()) {
            case "held_module" -> "suit_module";
            case "cell" -> "power_cell";
            case "machine" -> "motor";
            case "ranged" -> "mounted_gun";
            default -> "";
        };
    }

    public static boolean holdable(ItemStack stack) {
        return !form(stack).isEmpty();
    }

    /** {@code stack} as a located thing: its nest form and its wearing part's material. */
    public static Optional<Material.Located> locate(Map<ResourceLocation, Material> materials, ItemStack stack) {
        String form = form(stack);
        if (form.isEmpty())
            return Optional.empty();
        if (form.equals("circuit") || form.equals("spell_core") || form.equals("punch_card") || form.equals("blob_disk")
                || form.equals("endernet_pair") || form.equals("kill_counter"))
            return placeholder(materials).map(e -> new Material.Located(e.getKey(), e.getValue(), form));
        GearBuild build = ModularStacks.build(stack);
        GearData data = GearData.known();
        GearType type = data.types().get(build.type());
        GearBuild.Fill wear = build.fill(type.wearing());
        ResourceLocation id = wear == null ? null : GearBake.main(wear, data);
        Material m = id == null ? null : materials.get(id);
        return m == null ? Optional.empty() : Optional.of(new Material.Located(id, m, form));
    }

    /**
     * A circuit is made of no one material, but a located thing carries one: the table's first, by id. Nothing reads it; what a held
     * circuit is comes off the stack ({@code Circuit.of}).
     */
    private static Optional<Map.Entry<ResourceLocation, Material>> placeholder(Map<ResourceLocation, Material> materials) {
        // The loaded table is sorted by id: its first key is the minimum without a walk over every material.
        if (materials instanceof java.util.SortedMap<ResourceLocation, Material> sorted)
            return sorted.isEmpty() ? Optional.empty() : Optional.of(Map.entry(sorted.firstKey(), sorted.get(sorted.firstKey())));
        return materials.entrySet().stream().min(Map.Entry.comparingByKey());
    }

    /** The baked figures of a held item, or null if it is empty or spent. */
    public static ModularFigures figures(GearBuild.Fill part) {
        return part.held().isEmpty() || ModularStacks.broken(part.held()) ? null : ModularStacks.figures(part.held());
    }
}

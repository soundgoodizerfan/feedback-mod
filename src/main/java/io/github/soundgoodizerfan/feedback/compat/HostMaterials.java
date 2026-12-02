// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.world.item.ItemStack;

/**
 * Whether a modular item counts as another mod's own because of what it is made of: the one test every host-mod compat uses to treat a
 * Feedback item of black iron, soul-stained steel or zanite as that mod's own gear (the Aether tool-speed hook is the first). A material
 * is a mod's when it names that mod's item among its forms, so nothing here reads an item id of the Feedback item, and a mod absent from
 * the pack simply has no such material.
 *
 * <p>Taken from the Aether tool-speed compat ({@code AetherToolSpeed}): the form-namespace test. Nothing from any host mod's code.
 */
public final class HostMaterials {

    private HostMaterials() {
    }

    /** Whether {@code material} lists an item of {@code namespace} among its forms. */
    public static boolean of(Material material, String namespace) {
        return material != null && material.forms().values().stream().anyMatch(id -> namespace.equals(id.getNamespace()));
    }

    /** Whether {@code part} is made of a material of {@code namespace}. */
    public static boolean of(ModularDesign.Part part, String namespace) {
        return part != null && of(MaterialTable.get().materials().get(part.material()), namespace);
    }

    /** The material of the part of {@code stack} in {@code role}, when the stack is a modular build. */
    public static Optional<Material> material(ItemStack stack, String role) {
        ModularDesign design = ModularStacks.design(stack);
        ModularDesign.Part part = design == null ? null : design.part(role);
        return part == null ? Optional.empty() : Optional.ofNullable(MaterialTable.get().materials().get(part.material()));
    }

    /** Whether the part of {@code stack} in {@code role} is made of a material of {@code namespace}. */
    public static boolean role(ItemStack stack, String role, String namespace) {
        return material(stack, role).filter(m -> of(m, namespace)).isPresent();
    }

    /** Whether any part of {@code stack} is made of a material of {@code namespace}. */
    public static boolean any(ItemStack stack, String namespace) {
        ModularDesign design = ModularStacks.design(stack);
        return design != null && design.parts().stream().anyMatch(p -> of(p, namespace));
    }

    /** How many parts of {@code stack} are made of a material of {@code namespace} (armour sets and tier checks count pieces). */
    public static int count(ItemStack stack, String namespace) {
        ModularDesign design = ModularStacks.design(stack);
        return design == null ? 0 : (int) design.parts().stream().filter(p -> of(p, namespace)).count();
    }
}

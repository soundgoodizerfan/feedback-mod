// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;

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

    /** Whether {@code fill} is made of a material of {@code namespace}. */
    public static boolean of(GearBuild.Fill fill, String namespace) {
        return fill != null && of(MaterialTable.get().materials().get(GearBake.main(fill, GearData.known())), namespace);
    }

    /** The material of the part of {@code stack} in socket {@code role}, when the stack is a modular build. */
    public static Optional<Material> material(ItemStack stack, String role) {
        GearBuild build = ModularStacks.build(stack);
        GearBuild.Fill fill = build == null ? null : build.fill(role);
        ResourceLocation id = fill == null ? null : GearBake.main(fill, GearData.known());
        return id == null ? Optional.empty() : Optional.ofNullable(MaterialTable.get().materials().get(id));
    }

    /** Whether the part of {@code stack} in socket {@code role} is made of a material of {@code namespace}. */
    public static boolean role(ItemStack stack, String role, String namespace) {
        return material(stack, role).filter(m -> of(m, namespace)).isPresent();
    }

    /** Whether any part of {@code stack} is made of a material of {@code namespace}. */
    public static boolean any(ItemStack stack, String namespace) {
        GearBuild build = ModularStacks.build(stack);
        return build != null && build.fills().stream().anyMatch(p -> of(p, namespace));
    }

    /** How many parts of {@code stack} are made of a material of {@code namespace} (armour sets and tier checks count pieces). */
    public static int count(ItemStack stack, String namespace) {
        GearBuild build = ModularStacks.build(stack);
        return build == null ? 0 : (int) build.fills().stream().filter(p -> of(p, namespace)).count();
    }
}

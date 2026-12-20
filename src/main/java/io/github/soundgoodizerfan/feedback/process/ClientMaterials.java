// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.TreeMap;

/** The client's copy of the material table -- {@link ClientDeformations}'s own reasoning. */
public final class ClientMaterials {

    private static Map<ResourceLocation, Material> materials = Map.of();

    private ClientMaterials() {
    }

    public static void set(Map<ResourceLocation, Material> incoming) {
        materials = java.util.Collections.unmodifiableSortedMap(new TreeMap<>(incoming));
        CastingTable.get().invalidate();
        io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField.clear();
        io.github.soundgoodizerfan.feedback.modular.blueprint.FigureReach.clear();
    }

    /** The table as last received, for a recipe browser; empty until the server has sent it. */
    public static Map<ResourceLocation, Material> get() {
        return materials;
    }

    /**
     * The table this JVM knows, for code that runs on both sides without a level (a gun's figures, a tooltip): the synced copy
     * when there is one, else the server's own. A remote client has only the copy; a dedicated server only the table.
     */
    public static Map<ResourceLocation, Material> known() {
        return materials.isEmpty() ? MaterialTable.get().materials() : materials;
    }

    /** The materials as {@code level}'s side knows them, sorted by id: the server's table, or this copy. */
    public static Map<ResourceLocation, Material> on(Level level) {
        return level.isClientSide ? materials : MaterialTable.get().materials();
    }
}

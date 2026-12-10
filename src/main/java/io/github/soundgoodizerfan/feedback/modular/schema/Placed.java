// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/** One filled place of a build, as a behaviour reads it: the socket's name and definition and the part in it. */
record Placed(String name, GearType.Socket socket, GearBake.View view) {

    /** Every filled place of {@code build}, in the type's socket order; null when a part or its first material is unknown. */
    static List<Placed> all(GearBuild build, GearType type, GearData data, Map<ResourceLocation, Material> table) {
        List<Placed> placed = new ArrayList<>();
        for (Map.Entry<String, GearType.Socket> s : type.sockets().entrySet())
            for (GearBuild.Fill fill : build.sockets().getOrDefault(s.getKey(), List.of())) {
                GearBake.View v = GearBake.View.of(fill, data);
                if (v == null || v.body(table) == null)
                    return null;
                placed.add(new Placed(s.getKey(), s.getValue(), v));
            }
        return placed;
    }

    JsonObject carry() {
        return GearBake.carry(socket.carry());
    }

    String word() {
        return socket.wants().word();
    }

    /** The quantity {@code quantity} of the part, else the socket's default for it, else {@code fallback}. */
    float read(String quantity, float fallback, Map<ResourceLocation, Material> table) {
        return view.quantity(quantity, socket.reads().getOrDefault(quantity, fallback), table);
    }

    Material body(Map<ResourceLocation, Material> table) {
        return view.body(table);
    }
}

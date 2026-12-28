// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.modular.attunement.Attunements;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * One filled place of a build, as a behaviour reads it: the socket's name and definition and the part in it.
 *
 * @param flawShift flaws the attunements acting on the part add to it, or take off ({@link Attunements#flawShift}).
 */
public record Placed(String name, GearType.Socket socket, GearBake.View view, int flawShift) {

    /** Every filled place of {@code build}, in the type's socket order; null when a part or its first material is unknown. */
    public static List<Placed> all(GearBuild build, GearType type, GearData data, Map<ResourceLocation, Material> table) {
        List<Placed> placed = new ArrayList<>();
        for (Map.Entry<String, GearType.Socket> s : type.sockets().entrySet())
            for (int i = 0; i < build.sockets().getOrDefault(s.getKey(), List.of()).size(); i++) {
                GearBake.View v = GearBake.View.of(build.sockets().get(s.getKey()).get(i), data);
                if (v == null || v.body(table) == null)
                    return null;
                placed.add(new Placed(s.getKey(), s.getValue(), v, Attunements.flawShift(build, s.getKey(), type.roleOf(s.getKey(), v.part()), i, Attunements.classOf(v.part()))));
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

    /** This part as a ranged spec reads it, under the name {@code as}. */
    public io.github.soundgoodizerfan.feedback.modular.bake.SpecPart spec(String as, Map<ResourceLocation, Material> table) {
        Placed p = this;
        return new io.github.soundgoodizerfan.feedback.modular.bake.SpecPart() {
            public String name() {
                return as;
            }

            public String form() {
                return view.fill().part().getPath();
            }

            public Material material() {
                return view.body(table);
            }

            public java.util.Optional<String> variant() {
                return view.variant().map(GearPart.Variant::name);
            }

            public java.util.Optional<Map<String, Float>> variantParams() {
                return view.variant().map(GearPart.Variant::params);
            }

            public float axis(String name) {
                return view.axis(name);
            }

            public float param(String name, float fallback) {
                return view.param(name, fallback);
            }

            public float quantity(String name, float fallback) {
                return p.read(name, fallback, table);
            }

            public float mass() {
                return view.mass(p.socket(), table);
            }

            public float volume() {
                return view.volume();
            }

            public Material slot(String name) {
                return view.part().materials().containsKey(name) ? table.get(GearBake.material(view.part(), view.fill(), name)) : null;
            }
        };
    }
}

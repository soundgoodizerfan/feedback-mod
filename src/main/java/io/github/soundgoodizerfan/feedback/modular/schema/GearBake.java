// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * The bake of the new modular model: the quantities every part has whatever type holds it (mass first), worked out from the part
 * and what it was made of. Pure arithmetic over {@link GearData} and a material table: no level, no thread state.
 */
public final class GearBake {

    private GearBake() {
    }

    /** Mass of the whole build: every part in every socket. */
    public static float mass(GearBuild build, GearData data, Map<ResourceLocation, Material> table) {
        GearType type = data.types().get(build.type());
        float total = 0f;
        for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet())
            for (GearBuild.Fill fill : e.getValue())
                total += mass(fill, type == null ? null : type.sockets().get(e.getKey()), data, table);
        return total;
    }

    /**
     * Mass of one part: its volume times its density, times the share of that volume its stock form fills in the socket (mail covers
     * less than plate) and the share of the stock its shape keeps and as forged.
     */
    public static float mass(GearBuild.Fill fill, GearType.Socket socket, GearData data, Map<ResourceLocation, Material> table) {
        View v = View.of(fill, data);
        return v == null ? 0f : v.mass(socket, table);
    }

    /**
     * One part as the bake reads it: the part, the variant it was shaped in, its axes for that variant and its fill. Every figure of a
     * part's shape is read here; a variant's own figures still ride in its carry ({@code mass}, {@code reach}, {@code centre},
     * {@code section}, {@code strike}, {@code nominal}).
     */
    public record View(GearPart part, Optional<GearPart.Variant> variant, GearBuild.Fill fill, Map<String, ModularType.Axis> axes, JsonObject shape) {

        /** The view of {@code fill}; null when its part is unknown. */
        public static View of(GearBuild.Fill fill, GearData data) {
            GearPart part = data.parts().get(fill.part());
            if (part == null)
                return null;
            Optional<GearPart.Variant> v = GearBake.variant(part, fill.variant());
            return new View(part, v, fill, GearBake.axes(part, v, fill), carry(v.flatMap(GearPart.Variant::carry)));
        }

        public float mass(GearType.Socket socket, Map<ResourceLocation, Material> table) {
            return volume() * density(part, fill, table) * formShare(socket, fill.form()) * number(shape, "mass", 1f) * fill.built();
        }

        /** Litres: cells (its variant's, else its own) times litres per cell, times what its scaling axes make of it, times count. */
        public float volume() {
            float cells = variant.map(GearPart.Variant::cells).filter(c -> c > 0f).orElse(part.cells());
            float scale = 1f;
            for (Map.Entry<String, ModularType.Axis> e : axes.entrySet())
                if (e.getValue().scales() && e.getValue().def() > 0f)
                    scale *= e.getValue().scaleAt(unsetOr(e.getKey(), e.getValue()));
            return part.litres() * cells * fill.count() * scale;
        }

        /** The axis {@code name} as built, else its shape's nominal, else its variant's param, else its default; snapped to its step. */
        public float axis(String name) {
            ModularType.Axis a = axes.get(name);
            if (a == null)
                return fill.axes().getOrDefault(name, 0f);
            float fallback = number(shape.getAsJsonObject("nominal"), name, variant.map(v -> v.params().get(name)).orElse(a.def()));
            return a.snap(fill.axes().getOrDefault(name, fallback));
        }

        /** A figure the shape gives by name: its axis of that name, else its variant's param, else {@code fallback}. */
        public float param(String name, float fallback) {
            if (axes.containsKey(name))
                return axis(name);
            return variant.map(v -> v.params().getOrDefault(name, fallback)).orElse(fallback);
        }

        /** Metres the shape moves the part from the hand; a {@code length} axis adds its excess over the default, centimetres to metres. */
        public float reach() {
            return number(shape, "reach", 0f) + lengthOver() + lengthAlong(ModularType.Axis::reach);
        }

        /** Metres the shape moves its centre of mass from the hand; {@code length} moves it by a share of what it moves the tip. */
        public float centre() {
            ModularType.Axis weight = axes.get("weight");
            float heavier = weight == null ? 0f : weight.clamp(fill.axes().getOrDefault("weight", weight.def())) - weight.def();
            return number(shape, "centre", 0f) + lengthOver() * ModularTuning.AXIS_LENGTH_CENTRE_SHARE
                    + lengthAlong(ModularType.Axis::centre) + heavier * ModularTuning.AXIS_WEIGHT_CENTRE_PER_UNIT;
        }

        /** Thickness against the standard shape and as forged; a {@code thickness} axis multiplies it by {@code value / default}. */
        public float section() {
            return number(shape, "section", 1f) * fill.built() * ratio("thickness");
        }

        /** How well the shape turns a blow into damage; a {@code width} axis multiplies it by the root of {@code value / default}, kept in bounds. */
        public float strike() {
            return number(shape, "strike", 1f) * Math.min(ModularTuning.AXIS_WIDTH_STRIKE_MAX,
                    Math.max(ModularTuning.AXIS_WIDTH_STRIKE_MIN, (float) Math.sqrt(ratio("width"))));
        }

        private float unsetOr(String name, ModularType.Axis a) {
            JsonObject nominal = shape.getAsJsonObject("nominal");
            return fill.axes().getOrDefault(name, number(nominal, name, a.def()));
        }

        private float ratio(String name) {
            ModularType.Axis a = axes.get(name);
            return a == null || a.def() <= 0f ? 1f : a.clamp(unsetOr(name, a)) / a.def();
        }

        private float lengthOver() {
            ModularType.Axis a = axes.get("length");
            return a == null || a.reach() > 0f ? 0f : (a.clamp(unsetOr("length", a)) - a.def()) * ModularTuning.AXIS_LENGTH_M_PER_UNIT;
        }

        private float lengthAlong(java.util.function.Function<ModularType.Axis, Float> per) {
            ModularType.Axis a = axes.get("length");
            return a == null ? 0f : a.clamp(unsetOr("length", a)) * per.apply(a);
        }
    }

    /** The part's axes that apply to its variant, each ending where its first material ends it ({@link ModularType.Axis#limit}). */
    public static Map<String, ModularType.Axis> axes(GearPart part, Optional<GearPart.Variant> v, GearBuild.Fill fill) {
        String name = v.map(GearPart.Variant::name).orElse("");
        boolean standard = !part.variants().isEmpty() && part.variants().getFirst().name().equals(name);
        ResourceLocation main = material(part, fill, part.materials().keySet().stream().findFirst().orElse(""));
        Map<String, ModularType.Axis> out = new LinkedHashMap<>();
        part.axes().forEach((k, a) -> {
            // an axis kept to the standard shape may name it by the old empty name
            if (a.applies(name) || standard && a.applies(""))
                out.put(k, a.limit(main));
        });
        return out;
    }

    /** Density of a part: its one material's, or the share-weighted mean of its materials'. */
    static float density(GearPart part, GearBuild.Fill fill, Map<ResourceLocation, Material> table) {
        float total = 0f, sum = 0f;
        for (Map.Entry<String, GearPart.Material> m : part.materials().entrySet())
            total += m.getValue().share();
        for (Map.Entry<String, GearPart.Material> m : part.materials().entrySet()) {
            Material mat = table.get(material(part, fill, m.getKey()));
            if (mat != null)
                sum += m.getValue().share() / total * mat.density().muPerMb();
        }
        return sum;
    }

    /** What the part's material {@code name} was made of: as built, else its fixed material, else the first material's. */
    public static ResourceLocation material(GearPart part, GearBuild.Fill fill, String name) {
        ResourceLocation got = fill.materials().get(name);
        if (got != null)
            return got;
        GearPart.Material m = part.materials().get(name);
        if (m != null && !m.fixed().isEmpty())
            return ResourceLocation.parse(m.fixed());
        String first = part.materials().keySet().stream().findFirst().orElse("");
        return name.equals(first) ? null : fill.materials().get(first);
    }

    /** The variant {@code name} of {@code part}; the first (standard) one for an empty name. */
    public static Optional<GearPart.Variant> variant(GearPart part, String name) {
        if (name.isEmpty())
            return part.variants().stream().findFirst();
        return part.variant(name);
    }

    /** The share of the volume a stock form fills in the socket. shortcut: read from the socket's carry until a socket field holds it. */
    static float formShare(GearType.Socket socket, String form) {
        if (socket == null)
            return 1f;
        return number(carry(socket.carry()).getAsJsonObject("factor"), form, 1f);
    }

    static JsonObject carry(Optional<JsonElement> carry) {
        return carry.filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject).orElseGet(JsonObject::new);
    }

    static float number(JsonObject o, String key, float fallback) {
        return o != null && o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsFloat() : fallback;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.weapon.BarrelGeometry;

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
    public record View(GearPart part, Optional<GearPart.Variant> variant, GearBuild.Fill fill, Map<String, GearAxis> axes, JsonObject shape) {

        /** The view of {@code fill}; null when its part is unknown and it holds no item. */
        public static View of(GearBuild.Fill fill, GearData data) {
            GearPart part = data.parts().get(fill.part());
            if (part == null && !fill.held().isEmpty()) {
                // A held finished item (a motor, a mounted gun) is no part: a massless stand-in carries its material, and the behaviour reads the item.
                part = new GearPart(List.of(fill.part().getPath()), "", 0f, 0f,
                        Map.of("body", new GearPart.Material(List.of(), List.of(), List.of(), List.of(), 1f, "", false, List.of(), "")), List.of(), Map.of(),
                        Map.of(), List.of(), Map.of(), List.of(), Optional.empty(), "", Optional.empty(), List.of());
                return new View(part, Optional.empty(), fill, Map.of(), carry(Optional.empty()));
            }
            if (part == null)
                return null;
            Optional<GearPart.Variant> v = GearBake.variant(part, fill.variant());
            return new View(part, v, fill, GearBake.axes(part, v, fill), carry(v.flatMap(GearPart.Variant::carry)));
        }

        public float mass(GearType.Socket socket, Map<ResourceLocation, Material> table) {
            return litres() * density(part, fill, table) * formShare(socket, fill.form()) * number(shape, "mass", 1f) * fill.built();
        }

        /** What it weighs by: its volume, or for a barrel the metal in its tube (bore, outer diameter and length are what make it). */
        private float litres() {
            if (axes.containsKey(BarrelGeometry.BORE) && axes.containsKey(BarrelGeometry.OUTER) && axes.containsKey(BarrelGeometry.LENGTH))
                return new BarrelGeometry(axis(BarrelGeometry.BORE), axis(BarrelGeometry.OUTER), axis(BarrelGeometry.LENGTH)).tubeLitres() * fill.count();
            return volume();
        }

        /** Its size in stock cells: its variant's, else its own. */
        public float cells() {
            return variant.map(GearPart.Variant::cells).filter(c -> c > 0f).orElse(part.cells());
        }

        /** The stock it is cut from, in whole cells: cells times count times what its scaling axes make of it, at least 1. */
        public int stock() {
            return Math.max(1, Math.round(cells() * fill.count() * volumeScale()));
        }

        /** Litres: cells (its variant's, else its own) times litres per cell, times what its scaling axes make of it, times count. */
        public float volume() {
            float cells = variant.map(GearPart.Variant::cells).filter(c -> c > 0f).orElse(part.cells());
            return part.litres() * cells * fill.count() * volumeScale();
        }

        /** What the part's axes that scale volume make of it: the product of {@code value / default}. */
        public float volumeScale() {
            float scale = 1f;
            for (Map.Entry<String, GearAxis> e : axes.entrySet())
                if (e.getValue().scales() && e.getValue().def() > 0f)
                    scale *= e.getValue().scaleAt(unsetOr(e.getKey(), e.getValue()));
            return scale;
        }

        /** Its first material: what it is mostly made of. */
        public Material body(Map<ResourceLocation, Material> table) {
            return table.get(material(part, fill, part.materials().keySet().stream().findFirst().orElse("")));
        }

        /** The quantity {@code name} it carries ({@link GearPart#quantities}), else {@code fallback}: the socket's default. */
        public float quantity(String name, float fallback, Map<ResourceLocation, Material> table) {
            GearPart.Curve c = part.quantities().get(name);
            if (c == null)
                return fallback;
            if (c.curve().equals("fn")) {
                Fn f = FUNCTIONS.get(c.fn());
                return f == null ? fallback : f.of(this, table);
            }
            float x = input(c.of());
            return switch (c.curve()) {
                case "saturate" -> c.k() * x / (x + c.half());
                case "power" -> c.k() * (float) Math.pow(x, c.exp());
                case "threshold" -> x >= c.half() ? c.k() : 0f;
                default -> c.k() * x;
            };
        }

        /** A curve's input: 1 for none (the curve is its {@code k}), an axis, or a shape param. */
        private float input(String of) {
            if (of.isEmpty())
                return 1f;
            if (of.startsWith("axis."))
                return axis(of.substring(5));
            if (of.startsWith("param."))
                return param(of.substring(6), 0f);
            // shortcut: a material property input is not read yet; add when the first part curve over one is ported.
            throw new IllegalStateException("curve input '" + of + "' is not read yet");
        }

        /**
         * The edge zone of the part alone ({@link ModularBake#zone} of its body), with its {@code edge} material inlaid if that is
         * another material: the edge sets the hardness it bites with and its share of the toughness and wear, the body's strength
         * behind it (a katana's trick).
         */
        public ModularBake.Zone edgeZone(Map<ResourceLocation, Material> table) {
            Material body = body(table);
            ModularBake.Zone zone = ModularBake.zone(body, null, 1f, 1f);
            GearPart.Material slot = part.materials().get("edge");
            Material edge = slot == null ? null : table.get(material(part, fill, "edge"));
            if (edge == null || edge == body)
                return zone;
            float total = 0f;
            for (GearPart.Material m : part.materials().values())
                total += m.share();
            float share = slot.share() / total;
            float h = zone.hardness() + (edge.hardness().value() - zone.hardness()) * ModularTuning.EDGE_SLOT_HARDNESS_SHARE;
            return new ModularBake.Zone(h, zone.toughness() + (ModularBake.toughness(edge) - zone.toughness()) * share,
                    (float) Math.sqrt(h * ModularBake.strength(body)), zone.wear() + (ModularBake.competence(edge) - zone.wear()) * share);
        }

        /** The axis {@code name} as built, else its shape's nominal, else its variant's param, else its default; snapped to its step. */
        public float axis(String name) {
            GearAxis a = axes.get(name);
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
            return number(shape, "reach", 0f) + lengthOver() + lengthAlong(GearAxis::reach);
        }

        /** Metres the shape moves its centre of mass from the hand; {@code length} moves it by a share of what it moves the tip. */
        public float centre() {
            GearAxis weight = axes.get("weight");
            float heavier = weight == null ? 0f : weight.clamp(fill.axes().getOrDefault("weight", weight.def())) - weight.def();
            return number(shape, "centre", 0f) + lengthOver() * ModularTuning.AXIS_LENGTH_CENTRE_SHARE
                    + lengthAlong(GearAxis::centre) + heavier * ModularTuning.AXIS_WEIGHT_CENTRE_PER_UNIT;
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

        private float unsetOr(String name, GearAxis a) {
            JsonObject nominal = shape.getAsJsonObject("nominal");
            return fill.axes().getOrDefault(name, number(nominal, name, a.def()));
        }

        private float ratio(String name) {
            GearAxis a = axes.get(name);
            return a == null || a.def() <= 0f ? 1f : a.clamp(unsetOr(name, a)) / a.def();
        }

        private float lengthOver() {
            GearAxis a = axes.get("length");
            return a == null || a.reach() > 0f ? 0f : (a.clamp(unsetOr("length", a)) - a.def()) * ModularTuning.AXIS_LENGTH_M_PER_UNIT;
        }

        private float lengthAlong(java.util.function.Function<GearAxis, Float> per) {
            GearAxis a = axes.get("length");
            return a == null ? 0f : a.clamp(unsetOr("length", a)) * per.apply(a);
        }
    }

    /** A quantity worked out in Java ({@code "curve": "fn"}): physics a curve cannot say. */
    @FunctionalInterface
    public interface Fn {
        float of(View part, Map<ResourceLocation, Material> table);
    }

    /** The named quantity functions parts reference, by name. */
    public static final Map<String, Fn> FUNCTIONS = Map.of(
            // What a barrel's wall holds: the yield of its metal over its bore's radius, the pressure its hoop carries.
            "barrel_rating", (v, t) -> {
                float wall = (v.axis("outer") - v.axis("bore")) / 2f;
                return wall <= 0f ? 0f : v.body(t).mechanical().yieldStrength().map(y -> y.value()).orElse(0f) * wall / (v.axis("bore") / 2f);
            },
            // The share of a pulse the barrel's conductor takes out as heat.
            "barrel_conductive_loss", (v, t) -> io.github.soundgoodizerfan.feedback.modular.bake.ElectricGunSpec.barrelLoss(v.body(t)),
            "edge_hardness", (v, t) -> v.edgeZone(t).hardness(),
            "edge_toughness", (v, t) -> v.edgeZone(t).toughness(),
            "tip_hardness", (v, t) -> v.body(t).hardness().value(),
            // The hand holds the wrap where one is fitted, else the grip itself, and the grip's shape multiplies the hold.
            "grip_hold", (v, t) -> {
                ResourceLocation wrap = v.fill().materials().get("wrap");
                return ModularBake.grip(wrap != null && t.containsKey(wrap) ? t.get(wrap) : v.body(t)) * v.param("friction_mult", 1f);
            },
            // A binding holds by its share of its own strength, pinned (metal) or wrapped, times its wraps.
            "binding_joint", (v, t) -> {
                Material m = v.body(t);
                float wraps = v.axes().containsKey("wraps") ? 1f + ModularTuning.BINDING_JOINT_PER_WRAP * (v.axis("wraps") - 1f)
                        : v.param("joint_mult", 1f);
                return (m.kind().filter(k -> k == Material.Kind.METAL).isPresent() ? ModularTuning.PINNED_SHARE : ModularTuning.WRAPPED_SHARE)
                        * ModularBake.strength(m) * wraps;
            });

    /** The part's axes that apply to its variant, each ending where its first material ends it ({@link GearAxis#limit}). */
    public static Map<String, GearAxis> axes(GearPart part, Optional<GearPart.Variant> v, GearBuild.Fill fill) {
        String name = v.map(GearPart.Variant::name).orElse("");
        boolean standard = !part.variants().isEmpty() && part.variants().getFirst().name().equals(name);
        ResourceLocation main = material(part, fill, part.materials().keySet().stream().findFirst().orElse(""));
        Map<String, GearAxis> out = new LinkedHashMap<>();
        part.axes().forEach((k, a) -> {
            // an axis kept to the standard shape may name it by the old empty name
            if (a.applies(name) || standard && a.applies(""))
                out.put(k, a.limit(main));
        });
        return out;
    }

    /** Density of a part: its one material's, or the share-weighted mean of its materials'. */
    public static float density(GearPart part, GearBuild.Fill fill, Map<ResourceLocation, Material> table) {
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
    /** The fill's main (first) material; null when its part is unknown and it names none. */
    public static ResourceLocation main(GearBuild.Fill fill, GearData data) {
        GearPart part = data.parts().get(fill.part());
        if (part == null || part.materials().isEmpty())
            return fill.materials().values().stream().findFirst().orElse(null);
        // Stock (Fill.stock) keeps its one material under "body"; a part whose slot is named otherwise ("main") finds nothing by name.
        ResourceLocation named = material(part, fill, part.materials().keySet().iterator().next());
        return named != null ? named : fill.material();
    }

    public static ResourceLocation material(GearPart part, GearBuild.Fill fill, String name) {
        // the bench sheet asks before anything is built: no fill, so only the part's fixed material
        ResourceLocation got = fill == null ? null : fill.materials().get(name);
        if (got != null)
            return got;
        GearPart.Material m = part.materials().get(name);
        if (m != null && !m.fixed().isEmpty())
            return ResourceLocation.parse(m.fixed());
        String first = part.materials().keySet().stream().findFirst().orElse("");
        return name.equals(first) || fill == null ? null : fill.materials().get(first);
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

    public static JsonObject carry(Optional<JsonElement> carry) {
        return carry.filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject).orElseGet(JsonObject::new);
    }

    public static float number(JsonObject o, String key, float fallback) {
        return o != null && o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsFloat() : fallback;
    }
}

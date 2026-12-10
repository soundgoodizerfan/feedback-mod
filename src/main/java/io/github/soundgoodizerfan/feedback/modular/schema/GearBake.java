// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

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
        GearPart part = data.parts().get(fill.part());
        if (part == null)
            return 0f;
        Optional<GearPart.Variant> v = variant(part, fill.variant());
        return volume(part, v, fill, table) * density(part, fill, table) * formShare(socket, fill.form())
                * number(carry(v.flatMap(GearPart.Variant::carry)), "mass", 1f) * fill.built();
    }

    /** Volume of one part: cells (its variant's, else its own) times litres per cell, times what its scaling axes make of it, times count. */
    static float volume(GearPart part, Optional<GearPart.Variant> v, GearBuild.Fill fill, Map<ResourceLocation, Material> table) {
        float cells = v.map(GearPart.Variant::cells).filter(c -> c > 0f).orElse(part.cells());
        return part.litres() * cells * fill.count() * volumeScale(part, v, fill);
    }

    /** The product of {@code value / default} over the part's axes that scale volume; an axis left unset reads its variant's nominal. */
    static float volumeScale(GearPart part, Optional<GearPart.Variant> v, GearBuild.Fill fill) {
        JsonObject nominal = carry(v.flatMap(GearPart.Variant::carry)).getAsJsonObject("nominal");
        float scale = 1f;
        for (Map.Entry<String, ModularType.Axis> e : axes(part, v, fill).entrySet()) {
            ModularType.Axis a = e.getValue();
            if (a.scales() && a.def() > 0f)
                scale *= a.scaleAt(fill.axes().getOrDefault(e.getKey(), number(nominal, e.getKey(), a.def())));
        }
        return scale;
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

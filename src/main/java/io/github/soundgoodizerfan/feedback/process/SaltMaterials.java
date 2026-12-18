// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.resources.ResourceLocation;

/**
 * The salts and oxides the ion files make, as material files that no one writes: for every cation and anion a solid {@code <cation>_<anion>_salt}
 * whose colour is the cation's and whose figures are both ions' halves, and for every cation (hydrogen's oxide is water) a
 * {@code <cation>_oxide}. Run at both places materials are read, so the items exist at registration and the table has the same materials at load.
 * A pair an ion file says already exists as a material ({@code solid_with}: salt, saltpetre) is not made again.
 */
public final class SaltMaterials {

    private SaltMaterials() {}

    /** The solid of a pair: its generated id, or the existing material its cation names. */
    public static ResourceLocation saltId(Ion cation, Ion anion) {
        ResourceLocation own = cation.solidWith().get(anion.id());
        return own != null ? own : Feedback.id(cation.name() + "_" + anion.name() + "_salt");
    }

    /** The oxide a cation has as a solid: its named existing material, else the generated {@code <cation>_oxide}; empty for hydrogen (its oxide is a fluid). */
    public static java.util.Optional<ResourceLocation> oxideId(Ion cation) {
        var c = cation.cation();
        if (c.isEmpty() || c.get().oxideFluid().isPresent())
            return java.util.Optional.empty();
        return java.util.Optional.of(c.get().oxideItem().orElse(Feedback.id(cation.name() + "_oxide")));
    }

    /** Parses the raw ion files (file id injected as {@code id}), skipping and logging a bad one. */
    public static List<Ion> parse(Map<ResourceLocation, JsonElement> files) {
        List<Ion> out = new ArrayList<>();
        new TreeMap<>(files).forEach((id, element) -> {
            if (!element.isJsonObject() || !io.github.soundgoodizerfan.feedback.core.LoadConditions.passes(element))
                return;
            JsonObject copy = element.getAsJsonObject().deepCopy();
            copy.addProperty("id", id.toString());
            Ion.CODEC.parse(JsonOps.INSTANCE, copy).resultOrPartial(e -> Feedback.LOGGER.error("Bad ion {}: {}", id, e)).ifPresent(out::add);
        });
        return out;
    }

    /** The ion files of the loaded packs, by file id. */
    public static Map<ResourceLocation, JsonElement> read(net.minecraft.server.packs.resources.ResourceManager resources) {
        Map<ResourceLocation, JsonElement> out = new TreeMap<>();
        resources.listResources("ion", file -> file.getPath().endsWith(".json")).forEach((file, resource) -> {
            String path = file.getPath();
            try (var reader = resource.openAsReader()) {
                out.put(ResourceLocation.fromNamespaceAndPath(file.getNamespace(), path.substring("ion/".length(), path.length() - ".json".length())),
                        com.google.gson.JsonParser.parseReader(reader));
            } catch (Exception e) {
                Feedback.LOGGER.error("Bad ion {}: {}", file, e.toString());
            }
        });
        return out;
    }

    /** Adds the generated material files to {@code json}; a file already there under the same id wins. */
    public static void addTo(Map<ResourceLocation, JsonElement> json, Map<ResourceLocation, JsonElement> ionFiles) {
        List<Ion> ions = parse(ionFiles);
        for (Ion c : ions) {
            if (!c.isCation() || !c.ionic() || IonGrid.isHydrogen(c))
                continue;
            for (Ion a : ions) {
                if (a.anion().isEmpty() || c.solidWith().containsKey(a.id()))
                    continue;
                json.putIfAbsent(saltId(c, a), salt(c, a));
            }
            if (c.cation().get().oxideItem().isEmpty())
                json.putIfAbsent(Feedback.id(c.name() + "_oxide"), oxide(c));
        }
    }

    private static JsonObject salt(Ion c, Ion a) {
        float melt = (c.melt().value() + a.melt().value()) / 2f;
        JsonObject o = solid("salt", c.colour(), (c.weight() + a.weight()) / 2f, melt, Math.max(c.toxicity(), a.toxicity()), 2f,
                IonGrid.dissolves(c, a) ? 0.4f : 0.7f);
        // A glow cation's salts are phosphors, the way zinc sulfide is: they light a lamp panel to the cation's level.
        if (c.glow() > 0 && a.name().equals("sulfide")) {
            o.addProperty("phosphor", true);
            o.addProperty("luminance", c.glow());
        }
        return o;
    }

    private static JsonObject oxide(Ion c) {
        // The oxide's melting point climbs with how stable it is; its colour is the cation's, darkened.
        float stability = -c.cation().get().oxide().at(25f);
        int dark = ((c.colour() >> 16 & 0xFF) * 3 / 4) << 16 | ((c.colour() >> 8 & 0xFF) * 3 / 4) << 8 | (c.colour() & 0xFF) * 3 / 4;
        return solid("oxide", dark, c.weight() + 1.5f, 1200f + stability * 4f, c.toxicity(), 6f, 0.9f);
    }

    private static JsonObject solid(String kind, int colour, float density, float melt, float toxicity, float hardness, float corrosionResistance) {
        JsonObject o = new JsonObject();
        o.addProperty("color", String.format("#%06x", colour & 0xFFFFFF));
        o.addProperty("kind", kind);
        o.addProperty("hardness", hardness);
        o.addProperty("density", round(density));
        JsonObject thermal = new JsonObject();
        thermal.addProperty("expansion", 4e-5);
        thermal.addProperty("melting_point", round(melt));
        thermal.addProperty("cooling_rate", 2);
        thermal.addProperty("conductivity", 0.0015);
        thermal.addProperty("boiling_point", round(melt * 1.8f));
        thermal.addProperty("specific_heat", 0.9);
        thermal.addProperty("latent_heat_fusion", 450);
        thermal.addProperty("latent_heat_vaporisation", 2800);
        thermal.addProperty("oxidation_temperature", round(melt));
        thermal.addProperty("service_temperature", round(melt * 0.6f));
        o.add("thermal", thermal);
        JsonObject mech = new JsonObject();
        mech.addProperty("friction", 0.5);
        mech.addProperty("abrasiveness", 0.1);
        mech.addProperty("yield_strength", 0.5);
        mech.addProperty("toughness", 0.5);
        o.add("mechanical", mech);
        JsonObject sep = new JsonObject();
        sep.addProperty("reflectivity", 0.4);
        o.add("separation", sep);
        o.addProperty("corrosion_resistance", corrosionResistance);
        o.addProperty("toxicity", round(toxicity));
        JsonObject molten = new JsonObject();
        molten.addProperty("viscosity", 100);
        molten.addProperty("density", round(density * 0.9f));
        molten.addProperty("shear_thickening", 0);
        o.add("molten", molten);
        return o;
    }

    private static float round(float v) {
        return Math.round(v * 100f) / 100f;
    }
}

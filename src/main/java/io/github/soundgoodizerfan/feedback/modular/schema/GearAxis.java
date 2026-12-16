// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.process.Material;
import net.minecraft.resources.ResourceLocation;

/**
 * A measured size of a part (a blade's length, a barrel's bore): its range, default, grain and unit, and how the part's volume follows it.
 *
 * @param unit lang key tail for the unit ({@code modular.feedback.unit.<unit>}), e.g. {@code mm}.
 * @param def  its value on a part no machine has touched.
 * @param step the grain the Blueprint Table moves it in; 0 for a fifth-of-the-range default.
 * @param when for a figure that exists only on some shapes: the shape param ({@code gears}) that must reach {@code atLeast}.
 * @param scales whether the part's volume (and so its stock, mass and cost) follows this axis in proportion to {@code value / default}.
 * @param variants the shapes of the part this axis belongs to (empty: every shape).
 * @param reach   for a {@code length} that places the part by its whole length (a blade): metres a unit its tip sits up from the part's place.
 * @param centre  as {@code reach}, for its centre of mass.
 * @param inverse for a measure of spacing: the part's volume follows {@code default / value} instead, so closer is more.
 * @param bands  named ranges of the value, ascending by {@code max}: labels, never switches.
 * @param maxBy  for an axis whose most depends on the part's material: the name of that figure; empty for none.
 * @param table  the named table of stops the value snaps to ({@code calibre}: {@link io.github.soundgoodizerfan.feedback.weapon.Calibres}); empty for none.
 */
public record GearAxis(float min, float max, String unit, float def, float step, String when, float atLeast, boolean scales, List<Band> bands,
                   List<String> variants, boolean inverse, float reach, float centre, String maxBy, String table) {
    public static final Codec<GearAxis> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("min").forGetter(GearAxis::min),
            Codec.FLOAT.fieldOf("max").forGetter(GearAxis::max),
            Codec.STRING.optionalFieldOf("unit", "").forGetter(GearAxis::unit),
            Codec.FLOAT.fieldOf("default").forGetter(GearAxis::def),
            Codec.FLOAT.optionalFieldOf("step", 0f).forGetter(GearAxis::step),
            Codec.STRING.optionalFieldOf("when", "").forGetter(GearAxis::when),
            Codec.FLOAT.optionalFieldOf("at_least", 0f).forGetter(GearAxis::atLeast),
            Codec.BOOL.optionalFieldOf("scales", false).forGetter(GearAxis::scales),
            Band.CODEC.listOf().optionalFieldOf("bands", List.of()).forGetter(GearAxis::bands),
            Codec.STRING.listOf().optionalFieldOf("variants", List.of()).forGetter(GearAxis::variants),
            Codec.BOOL.optionalFieldOf("inverse", false).forGetter(GearAxis::inverse),
            Codec.FLOAT.optionalFieldOf("reach", 0f).forGetter(GearAxis::reach),
            Codec.FLOAT.optionalFieldOf("centre", 0f).forGetter(GearAxis::centre),
            Codec.STRING.optionalFieldOf("max_by", "").forGetter(GearAxis::maxBy),
            Codec.STRING.optionalFieldOf("table", "").forGetter(GearAxis::table)
    ).apply(instance, GearAxis::new));

    /** This axis as a part of {@code material} has it: itself, unless its most is read off the material ({@link #maxBy}) and the material is known. */
    public GearAxis limit(ResourceLocation material) {
        if (maxBy.isEmpty() || material == null)
            return this;
        Map<ResourceLocation, Material> mats = io.github.soundgoodizerfan.feedback.process.ClientMaterials.known();
        Material m = mats.get(material);
        if (m == null)
            return this;
        float most = Math.max(min, Math.min(max, io.github.soundgoodizerfan.feedback.modular.bake.MagicGear.axisMost(maxBy, m, mats)));
        return new GearAxis(min, most, unit, def, step, when, atLeast, scales, bands, variants, inverse, reach, centre, maxBy, table);
    }

    /** What a part's volume is multiplied by at {@code value}: {@code value / default}, or {@code default / value} for an inverse axis. */
    public float scaleAt(float value) {
        float v = clamp(value);
        return inverse ? def / Math.max(v, 1e-3f) : v / def;
    }

    /** Whether the axis belongs to a part shaped in {@code variant}. */
    public boolean applies(String variant) {
        return variants.isEmpty() || variants.contains(variant);
    }

    /** The band {@code value} falls in, or null for an axis with none. */
    public Band band(float value) {
        for (Band b : bands)
            if (b.max() <= 0f || value <= b.max())
                return b;
        return bands.isEmpty() ? null : bands.get(bands.size() - 1);
    }

    /** The grain a stepper moves it in. */
    public float grain() {
        return step > 0 ? step : (max - min) / 20f;
    }

    /** The value one stepper press from {@code now}: a grain on, or the next stop of a table (a grain from a stop may snap back to it). */
    public float stepped(float now, int dir) {
        if (table.equals("calibre"))
            return clamp(io.github.soundgoodizerfan.feedback.weapon.Calibres.next(now, dir));
        return clamp(now + dir * grain());
    }

    public float clamp(float v) {
        return Math.min(max, Math.max(min, v));
    }

    /** {@code v} clamped and, for an axis with a {@code step}, snapped to it from {@code min} (a bore lands on a whole eighth of a texel). */
    public float snap(float v) {
        float c = clamp(v);
        if (table.equals("calibre"))
            return clamp(io.github.soundgoodizerfan.feedback.weapon.Calibres.nearest(c));
        return step > 0 ? clamp(min + Math.round((c - min) / step) * step) : c;
    }

    /** A named range of an axis's value: a label for names and tooltips, with a trait and params where physics has no model. */
    public record Band(String name, float max, String trait, Map<String, Float> params) {
        static final Codec<Band> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Band::name),
                Codec.FLOAT.optionalFieldOf("max", 0f).forGetter(Band::max),
                Codec.STRING.optionalFieldOf("trait", "").forGetter(Band::trait),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("params", Map.of()).forGetter(Band::params)
        ).apply(instance, Band::new));
    }
}

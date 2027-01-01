// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

/**
 * A part of the new modular model ({@code data/<ns>/modular/part/<id>.json}): a thing defined once, whatever type it ends up in.
 * It says what it physically is (its materials, its shape, the words a socket may ask for) and the quantities it carries, worked
 * out from its materials and shape. A type never reads a part's materials or id, only its quantities ({@link GearType.Socket#reads}).
 *
 * @param answers    the words a socket may ask for ({@link GearType.Socket#wants}); a part answers to its own id among them.
 * @param item       the part item a bench makes it as; empty for a part only plain stock fills ({@link #stockFills}).
 * @param cells      its size in stock cells at the bench.
 * @param litres     volume of one cell, for mass.
 * @param materials  its named materials, in order; a one-material part has one.
 * @param variants   its named arrangements; the first is the standard shape. Every variant is stored by name, never as an empty string.
 * @param axes       its continuous measurements, by name.
 * @param quantities what it carries, by quantity name ({@link GearData#quantities}), each a {@link Curve} over its materials and shape.
 * @param features   behaviours it brings to whatever holds it (a tank's fluid handler, a spring's cocking), by trait id.
 * @param params     numbers its features and curves read, by name.
 * @param requires   words some other part in the same item must answer to (a box feed needs a bolt).
 * @param stockFills the plain stock that fills this part as it is, so a stick reads exactly as a bench-made haft of wood.
 * @param school     the treatise volume ({@code domain:tier}) that gates it; empty for none.
 * @param carry      keys of the old model not yet placed in this one; shortcut: emptied as each reader is ported, then removed.
 * @param grants     technique ids it gives whoever wears the whole thing it is part of.
 */
public record GearPart(List<String> answers, String item, float cells, float litres, Map<String, Material> materials, List<Variant> variants,
                       Map<String, GearAxis> axes, Map<String, Curve> quantities, List<String> features, Map<String, Float> params,
                       List<String> requires, Optional<StockFill> stockFills, String school, Optional<JsonElement> carry,
                       List<net.minecraft.resources.ResourceLocation> grants) {

    public static final Codec<GearPart> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("answers").forGetter(GearPart::answers),
            Codec.STRING.optionalFieldOf("item", "").forGetter(GearPart::item),
            Codec.FLOAT.optionalFieldOf("cells", 1f).forGetter(GearPart::cells),
            Codec.FLOAT.optionalFieldOf("litres", 0f).forGetter(GearPart::litres),
            Codec.unboundedMap(Codec.STRING, Material.CODEC).fieldOf("materials").forGetter(GearPart::materials),
            Variant.CODEC.listOf().optionalFieldOf("variants", List.of()).forGetter(GearPart::variants),
            Codec.unboundedMap(Codec.STRING, GearAxis.CODEC).optionalFieldOf("axes", Map.of()).forGetter(GearPart::axes),
            Codec.unboundedMap(Codec.STRING, Curve.CODEC).optionalFieldOf("quantities", Map.of()).forGetter(GearPart::quantities),
            Codec.STRING.listOf().optionalFieldOf("features", List.of()).forGetter(GearPart::features),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("params", Map.of()).forGetter(GearPart::params),
            Codec.STRING.listOf().optionalFieldOf("requires", List.of()).forGetter(GearPart::requires),
            StockFill.CODEC.optionalFieldOf("stock_fills").forGetter(GearPart::stockFills),
            Codec.STRING.optionalFieldOf("school", "").forGetter(GearPart::school),
            ExtraCodecs.JSON.optionalFieldOf("carry").forGetter(GearPart::carry),
            net.minecraft.resources.ResourceLocation.CODEC.listOf().optionalFieldOf("grants", List.of()).forGetter(GearPart::grants)
    ).apply(i, GearPart::new));

    /** The variant named {@code name}, if the part has it. */
    public Optional<Variant> variant(String name) {
        return variants.stream().filter(v -> v.name().equals(name)).findFirst();
    }

    /**
     * One named material of a part.
     *
     * @param takes    stock shapes it is cut from (a form, or a shape class such as {@code @lump}).
     * @param needs    property needs every one of which the material must meet ({@code MaterialNeeds}).
     * @param anyNeeds property needs one of which is enough.
     * @param kinds    material kinds it is limited to; empty for any.
     * @param share    its share of the part's cells against the part's other materials.
     * @param fixed    a material id when it is a cost line and not a choice; empty when the builder picks.
     * @param optional whether it may be left empty (it is then cut from the part's first material).
     * @param variants the shapes it exists on; empty for every shape.
     * @param defaultMaterial the ordinary material an inventor reaches for in this slot (a material id), drawn when nothing else chooses; empty for none.
     */
    public record Material(List<String> takes, List<String> needs, List<String> anyNeeds, List<String> kinds, float share, String fixed,
                           boolean optional, List<String> variants, String defaultMaterial) {
        public static final Codec<Material> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.listOf().optionalFieldOf("takes", List.of()).forGetter(Material::takes),
                Codec.STRING.listOf().optionalFieldOf("needs", List.of()).forGetter(Material::needs),
                Codec.STRING.listOf().optionalFieldOf("any_needs", List.of()).forGetter(Material::anyNeeds),
                Codec.STRING.listOf().optionalFieldOf("kinds", List.of()).forGetter(Material::kinds),
                Codec.FLOAT.optionalFieldOf("share", 1f).forGetter(Material::share),
                Codec.STRING.optionalFieldOf("fixed", "").forGetter(Material::fixed),
                Codec.BOOL.optionalFieldOf("optional", false).forGetter(Material::optional),
                Codec.STRING.listOf().optionalFieldOf("variants", List.of()).forGetter(Material::variants),
                Codec.STRING.optionalFieldOf("default_material", "").forGetter(Material::defaultMaterial)
        ).apply(i, Material::new));
    }

    /**
     * One named arrangement of a part. It may change curve numbers and add features; it never adds materials.
     *
     * @param cells    its size in stock cells, or 0 for the part's own.
     * @param answers  words it answers to on top of the part's own (a bolt's {@code break} answers {@code break_action}).
     * @param features behaviours it adds, by trait id.
     * @param school   the treatise volume that gates it; empty for none.
     * @param params   numbers it sets for the part's features and curves.
     * @param carry    keys of the old model not yet placed; shortcut: emptied as each reader is ported, then removed.
     * @param grants   technique ids it gives on top of the part's own.
     */
    public record Variant(String name, float cells, List<String> answers, List<String> features, String school, Map<String, Float> params,
                          Optional<JsonElement> carry, List<net.minecraft.resources.ResourceLocation> grants) {
        public static final Codec<Variant> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Variant::name),
                Codec.FLOAT.optionalFieldOf("cells", 0f).forGetter(Variant::cells),
                Codec.STRING.listOf().optionalFieldOf("answers", List.of()).forGetter(Variant::answers),
                Codec.STRING.listOf().optionalFieldOf("features", List.of()).forGetter(Variant::features),
                Codec.STRING.optionalFieldOf("school", "").forGetter(Variant::school),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("params", Map.of()).forGetter(Variant::params),
                ExtraCodecs.JSON.optionalFieldOf("carry").forGetter(Variant::carry),
                net.minecraft.resources.ResourceLocation.CODEC.listOf().optionalFieldOf("grants", List.of()).forGetter(Variant::grants)
        ).apply(i, Variant::new));
    }

    /**
     * The plain stock that fills a part as it is.
     *
     * @param forms stock shapes (a form or a shape class) whose items fill it.
     * @param count how many such items one part takes (a spring is four wires).
     */
    public record StockFill(List<String> forms, int count) {
        public static final Codec<StockFill> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.listOf().fieldOf("forms").forGetter(StockFill::forms),
                Codec.INT.optionalFieldOf("count", 1).forGetter(StockFill::count)
        ).apply(i, StockFill::new));
    }

    /**
     * A named curve over one input: how a part works out a quantity, and how a type adds a quantity into a stat.
     *
     * @param curve the shape: {@code linear}, {@code saturate} ({@code x/(x+half)}), {@code power}, {@code threshold}, or {@code fn}.
     * @param of    the input: {@code <material>.<property>} or {@code axis.<name>} on a part, {@code <socket>.<quantity>} on a type.
     * @param k     the factor.
     * @param half  the half-point of a saturating curve, or the step of a threshold.
     * @param exp   the exponent of a power curve.
     * @param fn    the named Java function a {@code fn} curve calls.
     */
    public record Curve(String curve, String of, float k, float half, float exp, String fn) {
        public static final List<String> SHAPES = List.of("linear", "saturate", "power", "threshold", "fn");

        public static final Codec<Curve> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("curve", "linear").forGetter(Curve::curve),
                Codec.STRING.optionalFieldOf("of", "").forGetter(Curve::of),
                Codec.FLOAT.optionalFieldOf("k", 1f).forGetter(Curve::k),
                Codec.FLOAT.optionalFieldOf("half", 1f).forGetter(Curve::half),
                Codec.FLOAT.optionalFieldOf("exp", 1f).forGetter(Curve::exp),
                Codec.STRING.optionalFieldOf("fn", "").forGetter(Curve::fn)
        ).apply(i, Curve::new));
    }
}

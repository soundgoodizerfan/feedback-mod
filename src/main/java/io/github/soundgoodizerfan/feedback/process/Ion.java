// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.Units;

import net.minecraft.resources.ResourceLocation;

/**
 * One ion of the chemistry grid, from {@code data/<namespace>/ion/<id>.json}. A cation (hydrogen, sodium, copper) and an anion (chloride,
 * sulfate, hydroxide) pair into a salt that nobody writes by hand: {@link SaltMaterials} makes the solid, {@link IonGrid} says what a mixed
 * solution does. Hydrogen is a cation and hydroxide an anion, so acids, bases and water come from the same grid.
 *
 * @param id         the file id; the key an {@link IonLedger} counts the ion under.
 * @param colour     the colour of its salts and solutions (RGB).
 * @param flame      the colour a salt of it burns with on a fire, absent for an ion that gives none.
 * @param solubility the ion's half of the solubility score: a pair dissolves when both halves sum to at least {@link IonGrid#SOLUBLE_LINE}.
 * @param weight     density it adds to a salt (a salt's is the mean of its two ions').
 * @param melt       melting point it adds to a salt, Tu (the mean again).
 * @param toxicity   toxicity it adds to a salt (the greater of the two).
 * @param glow       light level (0 to 15) a salt of it gives as a phosphor; 0 for none (glowstone with sulfide, like zinc sulfide).
 * @param ionic      false for an element that has an oxide line but forms no salts here (carbon, a reducer only).
 * @param tags       cation tags an anion's {@code drops_out_with} may name (an override of the score; tags, never ids).
 * @param material   the element it is the ion of (the metal), if any.
 * @param solidWith  the existing material a pair with the named partner already is as a solid (sodium with chloride is salt), so none is generated.
 * @param fluidWith  the fluid a pair with the named partner is in the world already (hydrogen with chloride is hydrochloric acid, sodium with
 *                   hydroxide is lye): both a way to put a stock fluid into the ledger and the fluid a solution of only that pair settles back to.
 * @param cation     the figures only a cation has.
 * @param anion      the figures only an anion has.
 * @param reducer    present when the element takes oxygen off a hotter-held oxide ({@link ChemistryRules#redox}): what it is fed as and what it leaves as.
 */
public record Ion(ResourceLocation id, int colour, Optional<Integer> flame, float solubility, float weight, Tu melt, float toxicity, boolean ionic, int glow, List<String> tags,
                  Optional<ResourceLocation> material, Map<ResourceLocation, ResourceLocation> solidWith, Map<ResourceLocation, ResourceLocation> fluidWith, Optional<Cation> cation, Optional<Anion> anion, Optional<Reducer> reducer) {

    /**
     * @param potential  the electrode potential in volts, for a cation that has none in the material tables (the series is {@link IonSeries}, read from the materials' own volts).
     * @param oxide      the oxide's stability line over temperature (the Ellingham line): {@code stability + slope * Tu}, lower is more stable.
     * @param oxideItem  an existing oxide material to use instead of the generated {@code <id>_oxide}.
     * @param oxideFluid the fluid its oxide is when it is a fluid (hydrogen's is water).
     * @param plates     the material that comes out of a solution of it when it is reduced or electrolysed, if not the ion's {@code material} (iron: pure iron, where the material is the cast alloy).
     * @param residue    the item a piece of its material leaves undissolved when it goes into solution (the carbon of cast iron).
     */
    public record Cation(Optional<Float> potential, Oxide oxide, Optional<ResourceLocation> oxideItem, Optional<ResourceLocation> oxideFluid,
                         Optional<ResourceLocation> plates, Optional<ResourceLocation> residue) {
        public static final Codec<Cation> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("potential").forGetter(Cation::potential),
                Oxide.CODEC.fieldOf("oxide").forGetter(Cation::oxide),
                ResourceLocation.CODEC.optionalFieldOf("oxide_item").forGetter(Cation::oxideItem),
                ResourceLocation.CODEC.optionalFieldOf("oxide_fluid").forGetter(Cation::oxideFluid),
                ResourceLocation.CODEC.optionalFieldOf("plates").forGetter(Cation::plates),
                ResourceLocation.CODEC.optionalFieldOf("residue").forGetter(Cation::residue)).apply(i, Cation::new));
    }

    /**
     * What a reducer is fed as and gives off, read by the oxide-reduction rule: a fluid in and out (hydrogen to steam, carbon monoxide to carbon dioxide),
     * and/or an item tag (coals), or neither for a metal fed as its own dust (aluminium).
     */
    public record Reducer(Optional<ResourceLocation> fluidIn, Optional<ResourceLocation> fluidOut, Optional<ResourceLocation> itemTag) {
        public static final Codec<Reducer> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.optionalFieldOf("fluid_in").forGetter(Reducer::fluidIn),
                ResourceLocation.CODEC.optionalFieldOf("fluid_out").forGetter(Reducer::fluidOut),
                ResourceLocation.CODEC.optionalFieldOf("item_tag").forGetter(Reducer::itemTag)).apply(i, Reducer::new));
    }

    /** The line of an oxide's stability against temperature; a reducer wins wherever its own line is lower than the metal's. */
    public record Oxide(float stability, float slope) {
        public static final Codec<Oxide> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.fieldOf("stability").forGetter(Oxide::stability),
                Codec.FLOAT.fieldOf("slope").forGetter(Oxide::slope)).apply(i, Oxide::new));

        public float at(float tu) {
            return stability + slope * tu;
        }
    }

    /** A fluid and its millibuckets: what a salt gives off when it comes apart. */
    public record Gas(ResourceLocation fluid, int mb) {
        public static final Codec<Gas> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("fluid").forGetter(Gas::fluid),
                Codec.intRange(1, 1000).fieldOf("mb").forGetter(Gas::mb)).apply(i, Gas::new));
    }

    /**
     * @param decomposesAt  the temperature (Tu) a salt of it comes apart at, shifted by the cation's own oxide stability; absent for one that holds.
     * @param decomposesTo  what it gives off beside the oxide (carbon dioxide from a carbonate).
     * @param oxidiser      strength as an oxidiser, for redox and the organic ladder; 0 for none.
     * @param acidStrength  how readily its hydrogen salt gives up the hydrogen: a strong acid displaces a weaker one from its salt, and below
     *                      {@link IonGrid#WEAK_LINE} the hydrogen salt does not stay dissolved at all (water, carbonic acid).
     * @param dropsOutWith  cation tags it falls out of solution with whatever the score says.
     * @param roastsTo      the gas a salt of it gives when roasted in air, beside the oxide (sulfide gives sulfur dioxide); absent for one that does not roast.
     * @param element       the fluid it leaves at the anode of an electrolysis (chloride gives chlorine); oxygen when absent (water gives it up instead).
     */
    public record Anion(Optional<Tu> decomposesAt, List<Gas> decomposesTo, float oxidiser, float acidStrength, List<String> dropsOutWith,
                       Optional<ResourceLocation> element, Optional<ResourceLocation> roastsTo) {
        public static final Codec<Anion> CODEC = RecordCodecBuilder.create(i -> i.group(
                Units.codec(Tu::new).optionalFieldOf("decomposes_at").forGetter(Anion::decomposesAt),
                Gas.CODEC.listOf().optionalFieldOf("decomposes_to", List.of()).forGetter(Anion::decomposesTo),
                Codec.FLOAT.optionalFieldOf("oxidiser", 0f).forGetter(Anion::oxidiser),
                Codec.FLOAT.fieldOf("acid_strength").forGetter(Anion::acidStrength),
                Codec.STRING.listOf().optionalFieldOf("drops_out_with", List.of()).forGetter(Anion::dropsOutWith),
                ResourceLocation.CODEC.optionalFieldOf("element").forGetter(Anion::element),
                ResourceLocation.CODEC.optionalFieldOf("roasts_to").forGetter(Anion::roastsTo)).apply(i, Anion::new));
    }

    public static final Codec<Ion> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(Ion::id),
            Codec.INT.fieldOf("colour").forGetter(Ion::colour),
            Codec.INT.optionalFieldOf("flame_colour").forGetter(Ion::flame),
            Codec.FLOAT.fieldOf("solubility").forGetter(Ion::solubility),
            Codec.FLOAT.optionalFieldOf("weight", 2f).forGetter(Ion::weight),
            Units.codec(Tu::new).optionalFieldOf("melt", new Tu(800f)).forGetter(Ion::melt),
            Codec.FLOAT.optionalFieldOf("toxicity", 0.5f).forGetter(Ion::toxicity),
            Codec.BOOL.optionalFieldOf("ionic", true).forGetter(Ion::ionic),
            Codec.intRange(0, 15).optionalFieldOf("glow", 0).forGetter(Ion::glow),
            Codec.STRING.listOf().optionalFieldOf("tags", List.of()).forGetter(Ion::tags),
            ResourceLocation.CODEC.optionalFieldOf("material").forGetter(Ion::material),
            Codec.unboundedMap(ResourceLocation.CODEC, ResourceLocation.CODEC).optionalFieldOf("solid_with", Map.of()).forGetter(Ion::solidWith),
            Codec.unboundedMap(ResourceLocation.CODEC, ResourceLocation.CODEC).optionalFieldOf("fluid_with", Map.of()).forGetter(Ion::fluidWith),
            Cation.CODEC.optionalFieldOf("cation").forGetter(Ion::cation),
            Anion.CODEC.optionalFieldOf("anion").forGetter(Ion::anion),
            Reducer.CODEC.optionalFieldOf("reducer").forGetter(Ion::reducer)).apply(i, Ion::new));

    /** The path of the id: {@code copper}, {@code sulfate}. */
    public String name() {
        return id.getPath();
    }

    public boolean isCation() {
        return cation.isPresent();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.Density;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.LatentHeat;
import io.github.soundgoodizerfan.feedback.core.unit.Qu;
import io.github.soundgoodizerfan.feedback.core.unit.SpecificHeat;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Ru;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

/**
 * What a substance <em>is</em>, as a table of figures. Everything about how it can be worked is
 * computed from these on reload by {@link FormTable}; no recipe names a material.
 *
 * <h2>Every figure for its phase, in every file</h2>
 * The world resolves on truth, not measurement, so a file that lacks a figure its phase has is unfinished
 * (author 2026-11-13); {@code scripts/check_material_complete.py} lists such files. The codec stays tolerant
 * (every field but hardness is optional) so a datapack material loads while it is being written, and a shared
 * kind template ({@code "template": true}, named as {@code parent}) supplies the figures a family has in common.
 * A behaviour block (combustion, neutron, catalyst, potion) is omitted only when the thing truly has none of it.
 * This is the shape GregTech's {@code Material} uses, minus its flag layer, which a form's existence in
 * {@link #forms} makes redundant.
 *
 * <h2>Hardness belongs to the state, so hardened steel is its own material</h2>
 * Quenched steel is harder than steel, and removal reads hardness from the material. Rather than
 * letting a form override it, a quench maps one material's item to another's, which is what
 * actually happened to the metal.
 *
 * @param hardness       see {@link Deformation} -- the floor and the divisor.
 * @param minTemperature how hot a workpiece must be to be deformed, in Tu. Zero for cold-workable.
 *                       Removal ignores it.
 * @param maxTemperature how hot it may be and still be deformed. Unbounded unless stated.
 * @param forms          form name to the item that is this material in that form, for forms
 *                       whose item already exists (vanilla's copper ingot, or a name that was
 *                       registered before forms were generated). A form step names forms, never
 *                       items.
 * @param density        how heavy the stuff is, whatever shape it takes (an engine's metal, later
 *                       plates and tubes). Optional, like everything but hardness: zero means a
 *                       material nobody has weighed yet, and a consumer that needs it refuses it.
 * @param exclude        forms this material does not have. Every form a step names is generated
 *                       for every material unless it is listed in {@link #forms} or here --
 *                       absence is the thing that is stated, so a new form reaches every
 *                       material without editing any of them.
 * @param kind           what sort of stuff it is, qualitatively -- the adjective a player would
 *                       use before owning any instrument (§8).
 * @param traits         further qualitative observations, each one a yes/no a person could make
 *                       by handling it.
 * @param thermal        see {@link Thermal}.
 * @param mechanical     see {@link Mechanical}.
 * @param molten         see {@link Molten}.
 * @param separation     see {@link Separation}.
 * @param ampacity       current a conductor of it carries before it melts, as a fraction of
 *                       copper's. A ratio because resistance is not modelled (§17) and {@code Eu}
 *                       has no type yet; retype it when {@code Eu} gets one.
 * @param electrical     see {@link Electrical}.
 * @param corrosionResistance 0 to 1: how well it survives water and acid. Corrosion may only ever
 *                       follow misuse, never time -- wear is caused by mistakes.
 * @param composition    an alloy's constituent materials and their shares, for what dissolving it
 *                       puts into a solution (see {@link #constituents}). Empty for a pure
 *                       material. The alloy table's windows say what a melt must be to <em>be</em>
 *                       brass; this says what a given piece of brass is.
 * @param bears          the metals this material is an ore of, each with how many ingots one piece yields
 *                       (1 is a full ingot, 0.5 a poor ore). A bearer is its own material, with its own
 *                       hardness, magnetism and colour, but by default it smelts into its metal at that
 *                       metal's melting point (see {@code ThermalProcessTable}) and gets ore, deepslate ore
 *                       and lump forms generated. Only the largest share smelts so far.
 * @param neutron        how it meets neutrons in a reactor core (absent: inert).
 * @param radioactivity  the dose rate one ingot's volume of it gives at point blank, in Ru (absent: none).
 *                       Read by {@code Radiation} for every item, block and modular part made of it.
 * @param combustion     see {@link Combustion}: what burning it does, in a fire and in a chamber.
 * @param perks          what a part of it does to a blow, by perk and level -- see {@link Perk}. Empty
 *                       for most. Qualitative only: a figure (lead's density) is a stat, never a perk.
 * @param color          RGB it is drawn in, written {@code "#rrggbb"}. Absent means nobody chose one:
 *                       the client then averages the texture of its ingot or block item, and
 *                       failing that takes its kind's grey. Only the client ever draws it.
 *
 * <h2>Units come from their definitions</h2>
 * {@code Tu} is degrees Celsius, density is kg/L, heat figures are kJ-based ({@code FTuning.JOULES_PER_WORK}),
 * thermal conductivity is real W/(m K) over 4010 (copper 0.1), hardness is 0.1 GPa Vickers per {@code St}, yield
 * 20 MPa per {@code St}, toughness 1 MPa sqrt(m) per {@code St}. {@code docs/material_figures.md} gives every figure's
 * real definition and what reads it.
 *
 * <h2>Generated items</h2>
 * Items are registered before a datapack exists, so {@link FormItems} reads the mod's own
 * material and form-type files from the jar at registration. A {@link FormType} whose kinds
 * include this material's, and that it neither lists nor excludes, is the generated item
 * {@code <namespace>:<material>_<form>}, resolved at compile by {@link #items}. A datapack
 * material can retune figures and name existing items, but cannot mint new ones.
 *
 * <h2>Any other form name is an association</h2>
 * {@code forms} may name anything made of the stuff -- iron's {@code horse_armor}, sculk's
 * {@code sensor} -- under a name no form type declares. Those generate nothing and are only there
 * so {@link #find} can say what an item is made of.
 */
public record Material(St hardness, Tu minTemperature, Tu maxTemperature,
                       Map<String, ResourceLocation> forms, List<String> exclude, Density density,
                       Optional<Kind> kind, List<Trait> traits, Thermal thermal, Mechanical mechanical,
                       Molten molten, Separation separation, Optional<Float> ampacity,
                       Optional<Float> corrosionResistance, Optional<Combustion> combustion,
                       Electrical electrical, Map<ResourceLocation, Float> composition,
                       Map<AttunementElement, Integer> attuningElements, Optional<Integer> color,
                       Map<Perk, Integer> perks, Optional<Attuning> attunement, Optional<Food> food,
                       Map<ResourceLocation, Float> bears, Optional<Ru> radioactivity, Optional<Catalyst> catalyst,
                       Optional<Potion> potion, boolean storesXp,
                       Optional<Integer> luminance, boolean phosphor, Optional<Neutron> neutron, Optional<Integer> fastener,
                       Optional<Float> toxicity, Optional<Float> corrosivity, Optional<Float> abundance, Optional<Float> ph, Optional<Float> attenuation,
                       Optional<Float> transition, Optional<Float> refractiveIndex,
                       Map<String, List<String>> accepts, Optional<String> tag, Optional<Relic> relic,
                       Optional<ResourceLocation> setIn, Optional<Float> conduit, Optional<Additive> additive,
                       Optional<Float> manaCapacity, Optional<Float> manaFlow,
                       Optional<Float> structuralOrder, Optional<Float> soul, List<AttunementElement> nullElements,
                       Optional<Boolean> dyeable) {

    /** Whether a part of it takes dye: the file's own {@code dyeable} when it says, else whether it is {@link Trait#CLOTH}. */
    public boolean dyes() {
        return dyeable.orElse(traits.contains(Trait.CLOTH));
    }

    /**
     * What a piece of it does when it is added to a process (author 2026-12-02; every figure optional, absent meaning none): a
     * {@code quench} additive lets a bath harden stock that has cooled that many Tu below the window, a {@code draft} additive gives
     * that many mB of air to a firebox it is burned in, a {@code purify} additive takes that many grades of slag out of a bloom.
     * Each is spent on use. The consumers are {@code Quenching}, {@code FireboxBlockEntity} and {@code process/Purifying}.
     */
    public record Additive(float quench, float draft, float purify) {
        public static final Additive NONE = new Additive(0f, 0f, 0f);
        public static final Codec<Additive> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.floatRange(0f, 2000f).optionalFieldOf("quench", 0f).forGetter(Additive::quench),
                Codec.floatRange(0f, 100_000f).optionalFieldOf("draft", 0f).forGetter(Additive::draft),
                Codec.floatRange(0f, 3f).optionalFieldOf("purify", 0f).forGetter(Additive::purify)
        ).apply(i, Additive::new));
    }

    /** The additive figures of this material, all zero when it states none. */
    public Additive additiveOrNone() {
        return additive.orElse(Additive.NONE);
    }

    /**
     * The name this material goes by in the common {@code c:<form>s/<name>} tags: its own {@code tag} when the file states one, else the end of its id.
     * A bare name is reserved for the plain material (cast iron is {@code iron}; pure iron is {@code pure_iron}), so a tag with no adjective never
     * names two materials.
     */
    public String tagName(ResourceLocation id) {
        return tag.orElse(id.getPath());
    }

    /**
     * The tag name for one form: the rock, ore and ore-ladder forms (an ore, a raw lump, a loose rock, crushed ore) are the mineral that bears the
     * metal and keep the id's own name ({@code c:ores/iron} is iron's ore whichever iron it is smelted to), every other form uses {@link #tagName(ResourceLocation)}.
     */
    public String tagName(ResourceLocation id, String form) {
        var type = io.github.soundgoodizerfan.feedback.registry.FormItems.types().get(form);
        boolean rock = form.startsWith("raw") || form.endsWith("ore") || form.equals("loose_rock") || OreLadder.LADDER_FORMS.contains(form)
                || type != null && type.bearing();
        return rock ? id.getPath() : tagName(id);
    }

    /**
     * How a material meets neutrons in a reactor core (fission spec 2.5): {@code fissile} is what a rod of it gives per neutron
     * (1 for natural uranium fuel), {@code fertile} what it breeds toward fissile while it sits in a running core, {@code moderation}
     * how much it slows neutrons so neighbouring fuel runs hotter, {@code absorption} how much it soaks them up. Read by the core
     * from the item's material, never from an id; a pack adds a fuel, moderator or absorber by writing this block.
     */
    public record Neutron(float fissile, float fertile, float moderation, float absorption, boolean fast) {
        public static final Codec<Neutron> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.optionalFieldOf("fissile", 0f).forGetter(Neutron::fissile),
                Codec.FLOAT.optionalFieldOf("fertile", 0f).forGetter(Neutron::fertile),
                Codec.FLOAT.optionalFieldOf("moderation", 0f).forGetter(Neutron::moderation),
                Codec.FLOAT.optionalFieldOf("absorption", 0f).forGetter(Neutron::absorption),
                Codec.BOOL.optionalFieldOf("fast", false).forGetter(Neutron::fast)
        ).apply(i, Neutron::new));
    }

    /**
     * How a material holds and carries experience (progression roadmap L2, 6.8). {@code topLevel} is the level a
     * container of it reaches when full, whatever its size; {@code capacitance} is its points per unit of container
     * size, so the ceiling is size times capacitance. {@code conductance} is how many points per tick a wire of it moves
     * per level of difference (0 is no wire at all) and {@code leak} the share of what moves that escapes as orbs.
     * The figures in the material files are invented and unplayed.
     */
    public record XpCapacity(float topLevel, float capacitance, float conductance, float leak) {
    }

    /**
     * What it stores of experience, worked out from its elements: a crystal, or a material marked {@code stores_xp}, with any
     * Thelema. Thelema sets the top level and capacitance, Fulgur the conductance, and Moros beyond Thelema the leak.
     */
    public Optional<XpCapacity> xpStore() {
        if (!storesXp && kind.orElse(null) != Kind.CRYSTAL)
            return Optional.empty();
        int top = Math.round(ModularTuning.XP_TOP_AT_FULL * Math.max(0f, -AttunementField.ownLean(this, AttunementElement.MOROS)));
        if (top <= 0)
            return Optional.empty();
        float leak = Math.max(0f, Math.min(ModularTuning.XP_LEAK_MOST, ModularTuning.XP_LEAK_PER_MOROS * (AttunementField.decay(this) - top)));
        return Optional.of(new XpCapacity(top, ModularTuning.XP_CAPACITANCE_PER_THELEMA * top, ModularTuning.XP_CONDUCTANCE_PER_FULGUR * AttunementField.own(this, AttunementElement.FULGUR, false), leak));
    }

    /**
     * What a plant does on the brewing stand's map (potions spec 15): a segment of the path, found by the material, never by item.
     *
     * @param family  a compound class id: its colour and taste, the dud draught's hint and the recipe browser's label. No angle.
     * @param heading degrees, 0 is +x and 90 is +y: where the segment's net displacement goes.
     * @param reach   the net displacement length at full cut and heat, in map units.
     * @param shape   the curve it walks; absent in data is a line.
     * @param pull    a stabiliser: tightens the marker toward the nearest effect node along one axis, never rescues a wild miss.
     */
    public record Potion(String family, float heading, float reach, io.github.soundgoodizerfan.feedback.potion.PotionShape shape, Optional<Pull> pull) {
        static final Codec<Potion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("family").forGetter(Potion::family),
                Codec.FLOAT.optionalFieldOf("heading", 0f).forGetter(Potion::heading),
                Codec.floatRange(0f, 4f).fieldOf("reach").forGetter(Potion::reach),
                io.github.soundgoodizerfan.feedback.potion.PotionShape.CODEC.optionalFieldOf("shape", io.github.soundgoodizerfan.feedback.potion.PotionShape.LINE).forGetter(Potion::shape),
                Pull.CODEC.optionalFieldOf("pull").forGetter(Potion::pull)
        ).apply(instance, Potion::new));
    }

    /** @param axisX true for the x axis (strength), false for y (duration) */
    public record Pull(boolean axisX, float amount) {
        static final Codec<Pull> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.xmap(a -> a.equals("x"), x -> x ? "x" : "y").fieldOf("axis").forGetter(Pull::axisX),
                Codec.floatRange(0f, 1f).fieldOf("amount").forGetter(Pull::amount)
        ).apply(instance, Pull::new));
    }

    /**
     * What a bed of it does as a catalyst (petrochemistry spec 7.4): a material property, the way fuel is.
     *
     * @param activity               how much faster it makes a reaction than a row's baseline: 1 is a plain bed.
     * @param sulfurTolerance        how much sulfur-weighted feed it takes before it loses the same activity: above 1 poisons slower.
     * @param regenerationTemperature the Tu a bed must hold to be regenerated.
     * @param sinterTemperature      held over this it sinters, permanently.
     * @param bath                   a material whose melt, held at the regeneration temperature, reactivates a bed of this: each piece of it in the vessel's hopper is spent clearing fouling ({@code ReactorTuning.REACTOR_BATH_CLEAR_PER_PIECE}); empty for a bed regenerated by gas.
     */
    public record Catalyst(float activity, float sulfurTolerance, Tu regenerationTemperature, Tu sinterTemperature, Optional<ResourceLocation> bath) {
        static final Codec<Catalyst> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("activity", 1f).forGetter(Catalyst::activity),
                Codec.FLOAT.optionalFieldOf("sulfur_tolerance", 1f).forGetter(Catalyst::sulfurTolerance),
                Units.codec(Tu::new).fieldOf("regeneration_temperature").forGetter(Catalyst::regenerationTemperature),
                Units.codec(Tu::new).fieldOf("sinter_temperature").forGetter(Catalyst::sinterTemperature),
                ResourceLocation.CODEC.optionalFieldOf("bath").forGetter(Catalyst::bath)
        ).apply(instance, Catalyst::new));
    }

    /** The broad class of stuff. One per material, and every material has one -- a Minecraft-native stuff is classed by its physical behaviour like any other, never as an "exotic" exception; the finer observations are {@link Trait}s. */
    public enum Kind implements StringRepresentable {
        METAL, MINERAL, CRYSTAL, CERAMIC, GLASS, GRANULAR, ORGANIC,
        /** Silicon: an element that is neither metal nor salt, shaped and cast like a metal but brittle and a poor conductor. */
        METALLOID,
        /** Petroleum and its cuts (petrochemistry spec 4.1): a fluid whose properties ride on its material, keyed by the fluid's id. */
        FLUID,
        /** Plastics and rubbers (spec 11): shaped by the form, mould and casting systems like a metal. */
        POLYMER,
        /** A stuff that holds two others together by sticking to both (hide glue; the slime ball is sticky without being one): its `glue` form is a fixing the Engineering Table spends. */
        ADHESIVE,
        /** Two stuffs bonded into one body that is neither (fibre in resin, veneers in glue): fibreglass, carbon fibre, plywood. */
        COMPOSITE,
        /** Foodstuffs are classed as finely as stone and metal are, by what they are: */
        GRAIN, VEGETABLE, FRUIT, FUNGUS, ANIMAL, SEAFOOD, DOUGH, DISH,
        /** What an animal gives without dying: milk and what is made of it (butter). Its fat is the useful part. */
        DAIRY,
        /** Plants that carry a path for the brewing stand (potions spec 15): a flower, and a herb or fern. */
        FLOWER, HERB;

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** A yes/no a person could tell by handling it. Never a stand-in for identity (§11). */
    public enum Trait implements StringRepresentable {
        /** Rolls into plate whatever its kind (sculk: a gun's sculk jacket); a {@link FormType}'s {@code traits} list names the forms such a trait opens. */
        ROLLABLE,
        /** A stone worth cutting (ruby, garnet, jade): a {@link FormType}'s {@code traits} list opens the {@code gem} form to it, whatever its kind. */
        GEMSTONE,
        /** Moulded into a tire (a rubber): a {@link FormType}'s {@code traits} list opens the {@code tire} form to it, whatever its kind; a hub carries one and rolls on its figures. */
        TIRE,
        /** A metal that holds an edge under repeated blows (the steels, tungsten and its carbide, bronze, cast and wrought iron): a die form type's {@code traits} list opens its form to it and to nothing else ({@code Dies}). */
        DIE_STOCK,
        ALLOY, FLAMMABLE, FIREPROOF, TRANSPARENT, LUMINOUS,
        /** Gives off light when hot enough to glow (every metal does; other materials opt in). */
        INCANDESCENT, FIBROUS, POROUS, STICKY,
        /** Woven or spun fibre (wool, linen, canvas, a synthetic cloth): takes dye unless its file says {@code "dyeable": false} ({@link Material#dyes}). */
        CLOTH,
        /** Timber: grown wood a saw cuts across the grain (a form type's {@code traits} opens {@code shaving} to it; kerf falls as shavings). */
        WOODY,
        /** An acid or a base: eats a vessel whose corrosion resistance is below {@code HazardTuning.CORROSIVE_BITE} (core/hazard/Corrosion). */
        CORROSIVE,
        /** Carries ions (a dissolved salt, acid or base, or an ionic organic solvent): what a battery's electrolyte must be. Whether it is a water solution is {@code ph}. */
        ELECTROLYTE,
        /** A joining alloy: its melting point is a joint's liquidus (basic electronics phase 3). */
        SOLDER,
        /** A dust that sets as a conductive trace when printed on a substrate (phase 3). */
        PASTE,
        /** What a dish's roles are told apart by (dish spec 2.1): a grain or tuber, meat or fish, a plant, a strong small addition. */
        STARCHY, PROTEIN, VEGETAL, SEASONING,
        /** A root or tuber (modular foods spec 2): what names a cut potato fries and a mashed one mash. */
        TUBER,
        /** Sharp and wet (modular foods spec 2): what lets a minced vegetable in a bowl be a salsa. */
        ACIDIC,
        /** Strands of dough (noodles, pasta): what a noodle dish's base is told by. */
        NOODLE,
        /** What a part votes for when a dish picks its naming pattern (foods spec 7); a tie names no cuisine. */
        ITALIAN, EAST_ASIAN, MEXICAN, EASTERN_EUROPEAN,
        /** A root vegetable (beet, turnip): what a root stew is built on. */
        ROOT,
        /** A mushroom: what makes a forager's stew a hunter's. */
        FUNGAL,
        /** Cures food by drawing its water out (food spec 8): what the salting recipe takes, by this and not by what it is called. */
        SALINE,
        /** Dough that gains gluten under the hand (food spec 6): what the Prep Table's Knead takes. */
        KNEADABLE,
        /** A baked sheet a dish is wrapped in (dish spec 2.1): what a wrap's container role takes. */
        WRAPPER,
        /** Dough that bakes to a pie's shell and lid (modular foods spec, pies): what a pie's container and top roles take. */
        PASTRY,
        /** Worked into a dough to make it rich (egg, sugar, honey): what a bread's enrichment roles take, and what names a loaf enriched, not lean (foods spec 10). */
        ENRICHING,
        /** A fat (butter, lard): what lets a dough be laminated. */
        FAT,
        /** A pot serving (broth, stew) a soup is poured from: what a soup's base role takes. */
        BROTH,
        /** A tunnelling-active fluid not yet damped (ender spec 2): loose or over its boiling point it undergoes premature spatial transitions that hop whatever stands near (core/hazard/SpatialHop). */
        SPATIAL,
        /** A made assembly (a clad fuel rod), not bulk stock: no modular part is built from it. */
        ASSEMBLY,
        /** A drawn filament whose texture grows with each draw-then-anneal cycle (process/WorkHardening): the superconductor's. Opts in to work hardening at any ductility. */
        TEXTURED,
        /**
         * An ore whose oxide or silicate a furnace cannot reduce by heat alone (ilmenite, dolomite, beryl): it still {@code bears} its metal (so the
         * ore forms and the ladder exist) but has no derived direct melt; only an authored reducing row (Kroll, Pidgeon, fluoride reduction) makes the metal.
         */
        REFRACTORY,
        /** Reacts violently with water (an alkali metal): where it meets water in a vessel it blasts ({@code CoolantPortBlockEntity#meet}). */
        WATER_REACTIVE;

        public static final Codec<Trait> CODEC = StringRepresentable.fromEnum(Trait::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * A trait a material grants, where a variant or an axis would grant it otherwise (author 2026-11-27): a qualitative thing a part of
     * this material does, in the hand, worn, or in a machine head. Not only a blow: a perk may be a stance (anchor), a sense (shroud) or a
     * price (rapport). The first fourteen are read by {@code MaterialPerks}; the rest each have a {@code ModularTrait} registered under
     * their serialized name, which {@code ModularTraits.actives} adds for any part of a material that lists the perk. The level is the
     * vanilla enchantment's, applied free; a perk is never a number the material was missing.
     */
    public enum Perk implements StringRepresentable {
        /** Extra damage to the undead: silver's old repute. */
        SMITE,
        /** Sets the target alight; the part is a flame, so a bare hand pays ({@code core/hazard}). */
        FIRE_ASPECT,
        /** Extra damage to any target, not only the wet ones. */
        IMPALING,
        /** A struck target rings back and is outlined for a few seconds. */
        ECHO,
        /** The part counts as lighter in the hand: swing inertia and balance see less of its mass than it has. */
        FEATHERLIGHT,
        /** A struck target is chilled: freezing builds on it as powder snow's does. */
        CHILL,
        /** A struck target is poisoned for a few seconds. */
        TOXIC,
        /** A struck target is thrown upward, as off slime. */
        BOUNCE,
        /** A struck target is slowed, as in honey. */
        CLING,
        /** A struck target is irradiated: it withers for a few seconds and is outlined as it glows. */
        RADIANT,
        /** A kill yields a little extra experience. */
        SIPHON,
        /** A kill carries the wielder into the victim's place. */
        BLINK,
        /** What a part of it holds stays warm: a dish on it is held above the warm point wherever it is. */
        WARMING,
        /** A struck target rings: it is slowed by the sound, and hostile mobs near it turn on the one who struck. */
        RING,
        /** A needle of the dowse attunements made of it reaches this many times {@code DowseKinds.REACH_PER_LEVEL} blocks further. */
        DOWSE_REACH,
        // Traits a material grants (each a ModularTrait of the same id). Blow perks: held, hit back when worn, and in a machine head.
        /** A struck target is soaked: its fire goes out, and a water-shy one (blaze, enderman) is hurt. */
        DRENCH,
        /** A blow strips one beneficial effect from the target. */
        DISPEL,
        /** A blow ignores a share of the target's armour. */
        ETCH,
        /** A struck mob forgets its attacker for a while. */
        PLACATE,
        /** A struck mob flees from its attacker. */
        DREAD,
        /** A struck target bleeds: damage over a few seconds. */
        REND,
        /** A struck target is withered. */
        WITHER,
        /** A struck target cannot shoot or cast for a few seconds. */
        STIFLE,
        /** A struck target is weakened, dealing less damage. */
        HEX,
        /** A struck target is blinded. */
        DAZZLE,
        /** A struck target's harmful effects spread to the mobs around it. */
        CONTAGION,
        /** A struck target is dragged toward the wielder, harder the more armour it wears. */
        YANK,
        /** The wielder reads the target's health and armour on a hit. */
        INSIGHT,
        /** A blow heals the wielder a little. */
        LEECH,
        /** A blow swaps the wielder's place with the target's. */
        EXCHANGE,
        /** A blow arcs to creatures beside the target. */
        ARC,
        /** A blow gives a moment of resistance (worn: when struck). */
        BRACE,
        /** A blow gives a burst of speed. */
        SWIFT,
        /** A swing at less than full charge lands at full strength. */
        EXACT,
        /** Blows on the same target in quick succession hit harder. */
        RATCHET,
        /** A blow passes through a raised shield. */
        PHASE,
        // Kill, break and stance perks.
        /** A kill rolls the victim's loot once more. */
        COVET,
        /** A kill resets the attack cooldown. */
        RELENTLESS,
        /** A kill sprouts plants where the victim fell. */
        VERDANT,
        /** A kill bursts into shards that cut the creatures beside it. */
        SHARD,
        /** A block broken with it drops itself, whole. */
        SALVAGE,
        /** The tool digs every block a pickaxe, axe, shovel or hoe would. */
        VERSATILE,
        /** Worn: no knockback. */
        ANCHOR,
        /** Worn: sneak in the air to fall slowly. */
        GLIDE,
        /** Worn: creatures notice the wearer less in the dark. */
        SHROUD,
        /** Held or worn: villagers sell at a lower price. */
        RAPPORT,
        /** A kill by the wielder yields more soul energy where Goety is present (nothing without it). */
        SOUL_DRINK,
        /** Worn: a share of the soul energy a Goety spell costs is not paid, per piece, the level in percent (nothing without Goety). */
        SOUL_DISCOUNT,
        /** A blow with it exposes the target's soul where Malum is present (nothing without it): the soul shatters and drops spirits on a kill. */
        SOUL_EDGE,
        /** A full-strength swing sends a beam of the wielder's blow down the line of sight, paid for in mana from the wielder's mana items (Botania). */
        BEAM,
        /** A blow, or a swing at a block beside a creature, calls a star down on it, paid for in mana (Botania). */
        STARS,
        /** The build holds Iron's raise hell spell (nothing without Iron's). */
        HELLFIRE,
        /** The build holds Iron's wither skull spell. */
        SKULLFIRE,
        /** The build holds Iron's frostbite spell. */
        RIME,
        /** The build holds Iron's volt strike spell. */
        VOLT,
        /** Held use, let go: Iron's thrown spear leaves the hand. */
        GALE,
        /** Worn: the wearer's Iron's fire magic stacks immolate on what it hurts. */
        IMMOLATE,
        /** As an armour lining: Iron's nuclear spell power, ward and mana, and the lining's own weight shields from radiation ({@code core/hazard/Radiation}). */
        NUCLEAR_WEAVE,
        /** Held or worn: more Iron's mana, 30 a level. */
        MANA_WELL,
        /** Held or worn: Iron's mana comes back faster, 5 percent a level. */
        MANA_FLOW,
        /** Held or worn: Iron's spells hit harder, 2 percent a level. */
        SPELL_FORCE,
        /** Held or worn: one point of armor a level. */
        GUARD,
        /** Held or worn: blows land 5 percent weaker a level. */
        FEEBLE,
        /** Use to hop back, or charge while sprinting; a full swing throws a void slash; blows mark the struck to take double (Goety's void slash and mark). */
        ENDER,
        /** A full swing throws a flying scythe slash; blows sap (Goety). */
        DEATH_SLASH,
        /** A full blow smashes everything beside the struck creature. */
        QUAKE,
        /** A full blow drags everything near the struck creature in toward it. */
        PULL;

        public static final Codec<Perk> CODEC = StringRepresentable.fromEnum(Perk::values);

        /** Whether a {@code ModularTrait} of this perk's id carries it (the perks from DRENCH on) rather than {@code MaterialPerks}. */
        public boolean isTrait() {
            return ordinal() >= DRENCH.ordinal();
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * The temperature at which stuff made of it fails in a fire: what burns (organic, polymer, plant and food kinds, anything with
     * a {@code combustion} block) burns up at its oxidation temperature; metal, ceramic, mineral and the rest hold until they melt or
     * decompose, so iron scales in lava rather than burning away (author 2026-11-13).
     */
    public Optional<Tu> failureTemperature() {
        boolean burns = combustion.isPresent() || kind.map(k -> switch (k) {
            case ORGANIC, POLYMER, FLOWER, HERB, GRAIN, VEGETABLE, FRUIT, FUNGUS, ANIMAL, SEAFOOD, DOUGH, DISH, DAIRY -> true;
            default -> false;
        }).orElse(false);
        return burns ? thermal.oxidationTemperature().or(thermal::meltingPoint) : thermal.meltingPoint().or(thermal::oxidationTemperature);
    }

    /** Whether stuff made of it survives lava: its failure temperature is above lava's fire. Such an item is {@code fire_resistant}, as vanilla netherite is. */
    public boolean survivesLava() {
        return failureTemperature().map(t -> t.value() > ThermalTuning.FIRE_TU_LAVA.value()).orElse(false);
    }

    /** How fast a loose workpiece of it sheds heat: its figure, else the stock rate for anything that states none. */
    public TuRate looseCooling() {
        return thermal.coolingRate().orElse(ThermalTuning.ITEM_COOLING_TU_PER_TICK);
    }

    /**
     * The hottest an electrode of this material can run, or empty if it cannot be one: graphite sublimes
     * ({@code sublimation_temperature}); a conducting metal (one with an ampacity) boils.
     */
    public Optional<Tu> electrodeLimit() {
        return thermal().sublimationTemperature().or(() -> ampacity().isPresent() ? thermal().boilingPoint() : Optional.empty());
    }

    /**
     * How it takes, holds and survives heat.
     *
     * @param meltingPoint         where it turns liquid. Should agree with any {@code thermal_process}
     *                             melt of it.
     * @param boilingPoint         where the liquid boils off (distillation).
     * @param coolingRate          how fast a loose workpiece of it cools, replacing
     *                             {@code ThermalTuning.ITEM_COOLING_TU_PER_TICK} per material once read
     *                             (mechanics §2.2's open item).
     * @param conductivity         conductance of a one-block wall of it, on the scale where copper's
     *                             is {@code FTuning.HEAT_EXCHANGER_CONDUCTANCE}.
     * @param oxidationTemperature above this, held in air, it scales (metal) or burns (organic).
     * @param annealTemperature    heating past this undoes work hardening.
     * @param serviceTemperature   the hottest a machine body of it may run before it softens and wears.
     * @param specificHeat         Work to warm one Mu by one Tu (real kJ/(kg K)); a body's thermal mass is this times its mass.
     * @param latentHeatFusion     Work per Mu a melt or freeze absorbs or gives up at the melting point, the temperature holding.
     * @param latentHeatVaporisation Work per Mu a boil or condensation absorbs or gives up at the boiling point.
     */
    /**
     * The thermal figures. {@code shockLimit}: the sudden jump in temperature, in Tu, a body of it takes without crazing (real critical
     * thermal-shock difference: soda-lime glass about 100, borosilicate about 170, silica glass about 1000). Absent is not rated.
     * {@code expansion}: linear thermal expansion, the share of its length it gains per Tu (real: steel about 1.2e-5, aluminium 2.3e-5,
     * invar 1.2e-6, silica glass 5.5e-7, aramid along its fibre -4e-6); every solid states it. A bare float, like {@code refractive_index}: it is a dimensionless
     * ratio per Tu, read only by the bake, never added to or compared with a Tu.
     */
    public record Thermal(Optional<Tu> meltingPoint, Optional<Tu> boilingPoint, Optional<TuRate> coolingRate,
                          Optional<Conductance> conductivity, Optional<Tu> oxidationTemperature,
                          Optional<Tu> annealTemperature, Optional<Tu> serviceTemperature,
                          Optional<Tu> sublimationTemperature, Optional<SpecificHeat> specificHeat,
                          Optional<LatentHeat> latentHeatFusion, Optional<LatentHeat> latentHeatVaporisation,
                          Optional<Tu> shockLimit, Optional<Float> expansion) {
        static final Thermal NONE = new Thermal(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

        static final Codec<Thermal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Units.codec(Tu::new).optionalFieldOf("melting_point").forGetter(Thermal::meltingPoint),
                Units.codec(Tu::new).optionalFieldOf("boiling_point").forGetter(Thermal::boilingPoint),
                Units.codec(TuRate::new).optionalFieldOf("cooling_rate").forGetter(Thermal::coolingRate),
                Units.codec(Conductance::new).optionalFieldOf("conductivity").forGetter(Thermal::conductivity),
                Units.codec(Tu::new).optionalFieldOf("oxidation_temperature").forGetter(Thermal::oxidationTemperature),
                Units.codec(Tu::new).optionalFieldOf("anneal_temperature").forGetter(Thermal::annealTemperature),
                Units.codec(Tu::new).optionalFieldOf("service_temperature").forGetter(Thermal::serviceTemperature),
                Units.codec(Tu::new).optionalFieldOf("sublimation_temperature").forGetter(Thermal::sublimationTemperature),
                Units.codec(SpecificHeat::new).optionalFieldOf("specific_heat").forGetter(Thermal::specificHeat),
                Units.codec(LatentHeat::new).optionalFieldOf("latent_heat_fusion").forGetter(Thermal::latentHeatFusion),
                Units.codec(LatentHeat::new).optionalFieldOf("latent_heat_vaporisation").forGetter(Thermal::latentHeatVaporisation),
                Units.codec(Tu::new).optionalFieldOf("shock_limit").forGetter(Thermal::shockLimit),
                Codec.floatRange(-1e-4f, 1e-3f).optionalFieldOf("expansion").forGetter(Thermal::expansion)
        ).apply(instance, Thermal::new));
    }

    /**
     * How it answers force. All strengths are on the hammer's {@code St} scale, so a figure reads
     * directly against a crank's two numbers.
     *
     * @param toughness     one blow above this cracks it. Below the hardness floor means any blow
     *                      that could move it breaks it instead -- brittle.
     * @param ductility     cold deformation steps it survives before cracking.
     * @param workHardening hardness gained per cold step, until annealed.
     * @param yieldStrength load a part of it takes before it bends (frames, shafts, engines).
     * @param friction      sliding coefficient, for brakes, clutches, bearings and tires.
     * @param abrasiveness  0 to 1: how fast cutting it spends a grinding wheel's grit.
     * @param hardenable    whether a quench hardens it rather than merely cooling it.
     * @param crushEnergy   Work one litre of it absorbs crushing at its plateau (a foam, a honeycomb); real figure in kJ per litre
     *                      (aluminium foam about 10). Absent means it only bends or breaks. Read by an armour lining
     *                      ({@code ModularBake}) as padding beyond its competence.
     * @param permeability  mB of gas a full 1000 mB cell wrapped in a skin of this passes each tick at rest, within its
     *                      stretch (absent or 0 is gas-tight). Read by {@code vehicle/air/Skin}.
     */
    public record Mechanical(Optional<St> toughness, Optional<Integer> ductility, Optional<St> workHardening,
                             Optional<St> yieldStrength, Optional<Float> friction, Optional<Float> abrasiveness,
                             boolean hardenable, Optional<Damping> damping, Optional<Float> permeability,
                             Optional<Hydrogen> hydrogen, Optional<Float> crushEnergy,
                             Optional<Float> elasticModulus, Optional<Float> lossFactor) {
        /**
         * How a metal soaks hydrogen: {@code uptake} is the volumes of gas (at the pressure a pipe holds, ambient) one volume of the metal takes at
         * saturation (real: palladium 900, magnesium about 1300, titanium about 400), {@code release} the Tu above which it gives the gas back (real
         * desorption temperatures). A bed of it stores gas densely at low pressure and gives it back when heated.
         */
        public record Hydrogen(float uptake, Tu release) {
            static final Codec<Hydrogen> CODEC = RecordCodecBuilder.create(i -> i.group(
                    Codec.FLOAT.fieldOf("uptake").forGetter(Hydrogen::uptake),
                    Units.codec(Tu::new).fieldOf("release_temperature").forGetter(Hydrogen::release)
            ).apply(i, Hydrogen::new));
        }


        /**
         * How a material stores a barrel's vibration when shrunk on as its jacket: cold, the group tightens to {@code coldSpread}; once the barrel
         * has heated past {@code spoilAt} (a share of the way from the room to the round's ignition) the stored vibration goes bad and the group
         * opens to {@code spoiledSpread}.
         */
        public record Damping(float coldSpread, float spoilAt, float spoiledSpread) {
            static final Codec<Damping> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.FLOAT.fieldOf("cold_spread").forGetter(Damping::coldSpread),
                    Codec.floatRange(0f, 1f).fieldOf("spoil_at").forGetter(Damping::spoilAt),
                    Codec.FLOAT.fieldOf("spoiled_spread").forGetter(Damping::spoiledSpread)
            ).apply(instance, Damping::new));
        }

        static final Mechanical NONE = new Mechanical(Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), false, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

        static final Codec<Mechanical> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Units.codec(St::new).optionalFieldOf("toughness").forGetter(Mechanical::toughness),
                Codec.INT.optionalFieldOf("ductility").forGetter(Mechanical::ductility),
                Units.codec(St::new).optionalFieldOf("work_hardening").forGetter(Mechanical::workHardening),
                Units.codec(St::new).optionalFieldOf("yield_strength").forGetter(Mechanical::yieldStrength),
                Codec.FLOAT.optionalFieldOf("friction").forGetter(Mechanical::friction),
                Codec.FLOAT.optionalFieldOf("abrasiveness").forGetter(Mechanical::abrasiveness),
                Codec.BOOL.optionalFieldOf("hardenable", false).forGetter(Mechanical::hardenable),
                Damping.CODEC.optionalFieldOf("damping").forGetter(Mechanical::damping),
                Codec.FLOAT.optionalFieldOf("permeability").forGetter(Mechanical::permeability),
                Hydrogen.CODEC.optionalFieldOf("hydrogen").forGetter(Mechanical::hydrogen),
                Codec.FLOAT.optionalFieldOf("crush_energy").forGetter(Mechanical::crushEnergy),
                // A suspension spring's stiffness (GPa, real) and the damping ratio its bounce dies at.
                Codec.FLOAT.optionalFieldOf("elastic_modulus").forGetter(Mechanical::elasticModulus),
                Codec.FLOAT.optionalFieldOf("loss_factor").forGetter(Mechanical::lossFactor)
        ).apply(instance, Mechanical::new));
    }

    /**
     * The liquid, for whatever melts.
     *
     * @param viscosity relative to water (1). §3 names viscosity as not yet earning its place; it is
     *                  recorded for a misrun in a mold, and stays unread until that is a decision.
     * @param density   liquid density -- slag floats off a heavier melt.
     * @param shearThickening how much its viscosity multiplies by at the reference flow ({@code FTuning.SHEAR_REFERENCE_MB_PER_TICK}):
     *                  0 is Newtonian (water), above 0 it stiffens the faster it is pushed (cornstarch in water; soul oil).
     * @param immiscible materials this one will not dissolve in as a liquid; either side naming the other is enough. An off-ratio mix
     *                  holding such a pair settles into layers ({@link AlloyMix#layers}).
     */
    public record Molten(Optional<Float> viscosity, Optional<Density> density, Optional<Float> shearThickening,
                         java.util.List<ResourceLocation> immiscible) {
        static final Molten NONE = new Molten(Optional.empty(), Optional.empty(), Optional.empty(), java.util.List.of());

        static final Codec<Molten> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("viscosity").forGetter(Molten::viscosity),
                Units.codec(Density::new).optionalFieldOf("density").forGetter(Molten::density),
                Codec.floatRange(0f, Float.MAX_VALUE).optionalFieldOf("shear_thickening").forGetter(Molten::shearThickening),
                ResourceLocation.CODEC.listOf().optionalFieldOf("immiscible", java.util.List.of()).forGetter(Molten::immiscible)
        ).apply(instance, Molten::new));
    }

    /**
     * What §11's separators can tell apart. Density is the material's own top-level figure.
     *
     * @param magnetism        0 to 1, how strongly a magnet takes it, iron as 1; 0 is not pulled. Scales the electromagnet's pull,
     *                         magnet cores and yokes, and an induction stove's coupling.
     * @param curieTemperature above this it stops being magnetic -- hot iron passes the drum.
     * @param reflectivity     0 to 1, what an optical sorter sees. Two materials that look alike
     *                         should read alike, so the sorter is genuinely fooled.
     * @param gangue           for a bearer (an ore): the host rock its grains are locked in. Ore separation reads the
     *                         contrast between this material's density, magnetism and reflectivity and the bearer's
     *                         ({@code OreLadder}); absent means {@code feedback:stone}.
     * @param diamagnetism     0 to 1, how hard a field pushes it away: real volume susceptibility over bismuth's (-1.7e-4, the
     *                         strongest of the metals), so graphite is 0.9, gold 0.2, copper 0.06. Every material is repelled a little in real life; 0 is
     *                         a material left unmeasured here. Read by the electromagnet, the levitation plate and the levitation sleeve.
     */
    public record Separation(float magnetism, Optional<Tu> curieTemperature, Optional<Float> reflectivity,
                             Optional<ResourceLocation> gangue, float diamagnetism) {
        static final Separation NONE = new Separation(0f, Optional.empty(), Optional.empty(), Optional.empty(), 0f);

        /** Whether a magnet takes it at all. */
        public boolean magnetic() {
            return magnetism > 0f;
        }

        static final Codec<Separation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.floatRange(0f, 1f).optionalFieldOf("magnetism", 0f).forGetter(Separation::magnetism),
                Units.codec(Tu::new).optionalFieldOf("curie_temperature").forGetter(Separation::curieTemperature),
                Codec.FLOAT.optionalFieldOf("reflectivity").forGetter(Separation::reflectivity),
                ResourceLocation.CODEC.optionalFieldOf("gangue").forGetter(Separation::gangue),
                Codec.FLOAT.optionalFieldOf("diamagnetism", 0f).forGetter(Separation::diamagnetism)
        ).apply(instance, Separation::new));
    }

    /**
     * What a material does as a gun's charge: not stored, read off {@link Combustion}'s chamber by
     * {@link #propellant()}, so every gun system reads one view and none of them knows which block it came from.
     *
     * @param ignitionTemperature a round left chambered in a barrel this hot goes off by itself
     *                     (cook-off, {@code docs/specs/feedback_guns_spec.md} 3.4): the material's oxidation
     *                     temperature.
     */
    public record Propellant(Pu peakPressure, float burnRate, Tu ignitionTemperature, float oxygenBalance) {
    }

    /** This material as a gun's charge, if it is one: its combustion's chamber. */
    public Optional<Propellant> propellant() {
        return combustion.flatMap(c -> c.chamber().map(ch -> new Propellant(ch.peakPressure(), ch.burnRate(),
                thermal.oxidationTemperature().orElse(new Tu(FTuning.GUN_PROPELLANT_IGNITION_TU)),
                c.oxygenBalance())));
    }

    /**
     * What burning it does: one set of figures for every fire it is in, open or confined
     * A firebox reads the open half through {@link Fuel}, a
     * gun's chamber the confined half through {@link #propellant}. Its ignition point is not here:
     * the material already states it as {@code thermal.oxidation_temperature}, above which, held
     * in air, it burns. Absent means it does not burn.
     *
     * @param flameTemperature how hot an open fire of it burns. A hard ceiling on anything it
     *                         heats -- a vessel approaches its fire and never passes it, so a fuel
     *                         too cool for a process is a real impossibility (philosophy 8). With
     *                         {@code burnTicks}, it makes the stuff a fuel.
     * @param burnTicks        how long one piece of it burns; other forms by how much stuff they
     *                         are ({@link Fuel#pieces}). Independent of the temperature on purpose:
     *                         charcoal hot and brief, wood cool and brief, coal hot and long.
     * @param spread           how much the flame varies, as a fraction, rolled once per piece and
     *                         held for its burn: philosophy 10's noise floor, entering as something
     *                         true (charcoal is not all the same).
     * @param oxygenBalance    oxygen it brings beyond what its own fuel needs, per item: positive
     *                         an oxidizer (gunpowder's nitrate), negative a fuel that needs one
     *                         (blaze powder's carbon and sulfur). A blend in a case burns
     *                         completely only when the sum is not negative.
     * @param oxygenFraction   the share of this gas that is breathable oxygen, 0 to 1: what a lung (a sculk culture)
     *                         takes from it. Air 0.21, oxygen 1. Independent of {@code oxygenBalance}, which is
     *                         about burning.
     * @param chamber          what it does confined in a case; present makes it a propellant.
     * @param flashPoint       a liquid's flash point (petrochemistry spec 4.2): above this temperature it
     *                         gives off enough vapour to ignite. Absent means it gives off none.
     */
    public record Combustion(Optional<Tu> flameTemperature, Optional<Integer> burnTicks, float spread,
                             float oxygenBalance, float oxygenFraction, Optional<Chamber> chamber, Optional<Tu> flashPoint) {
        static final Codec<Combustion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Units.codec(Tu::new).optionalFieldOf("flame_temperature").forGetter(Combustion::flameTemperature),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("burn_ticks").forGetter(Combustion::burnTicks),
                Codec.FLOAT.optionalFieldOf("spread", 0.06f).forGetter(Combustion::spread),
                Codec.FLOAT.optionalFieldOf("oxygen_balance", 0f).forGetter(Combustion::oxygenBalance),
                Codec.floatRange(0f, 1f).optionalFieldOf("oxygen_fraction", 0f).forGetter(Combustion::oxygenFraction),
                Chamber.CODEC.optionalFieldOf("chamber").forGetter(Combustion::chamber),
                Units.codec(Tu::new).optionalFieldOf("flash_point").forGetter(Combustion::flashPoint)
        ).apply(instance, Combustion::new));
    }

    /**
     * A burn confined in a case ({@code docs/specs/feedback_guns_spec.md} 3.6): two independent numbers, as
     * Create Big Cannons has them.
     *
     * @param peakPressure the gas pressure a nominal charge makes in a case, before the round's
     *                     own loading and before any barrel is asked about.
     * @param burnRate     how much of a barrel's length it takes to burn, per metre: the fraction
     *                     burned by the muzzle is {@code burnRate x barrel length}, capped at 1.
     */
    public record Chamber(Pu peakPressure, float burnRate) {
        static final Codec<Chamber> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Units.codec(Pu::new).fieldOf("peak_pressure").forGetter(Chamber::peakPressure),
                Codec.floatRange(0.01f, 1000f).fieldOf("burn_rate").forGetter(Chamber::burnRate)
        ).apply(instance, Chamber::new));
    }

    /**
     * How it carries and makes electricity. A conductor's current rating is the
     * top-level {@code ampacity}; this holds the other figures. Resistance is not modelled, so
     * {@code drop} is stated directly as the thing it would have been derived to be.
     *
     * @param drop               Eu lost from each packet per block of a wire of it, before the
     *                           gauge and {@code ElectricMachineTuning#CABLE_LOSS_EU_PER_DROP} (6.4). A
     *                           path loses the sum over its blocks, whatever the current.
     * @param electrodePotential how noble a cell electrode of it is against a common reference (never
     *                           shown as volts). A galvanic cell's band follows the difference between
     *                           its two electrodes' figures, and an electrolytic bath plates the noblest
     *                           first, so no cell names a voltage.
     * @param conductivity       how well a body of it passes current, copper 1. Read by {@code Exposure}
     *                           (what a worn plate or a floor does to a shock); absent, the kind decides
     *                           there: a metal conducts, an organic insulates.
     * @param insulation         the highest voltage band a coat of it holds off when put on a wire
     *                           (6.4): above it the coat burns off. Absent, it is no insulator.
     * @param piezoCoupling      how strongly a plate of it rings when squeezed and squeezes when rung, 0-1
     *                           (6.17). A mass probe's crystal must have some; absent, it does not ring.
     * @param rectifying         how good a spot a cat's whisker can find on it, 0-1 (6.18). Absent, it has none.
     * @param secondaryCell      the plate figures of a rechargeable cell made with this metal as its plates (the lead-acid
     *                           battery's lead). Absent, it is no battery plate.
     * @param coreLoss           the share, 0 to 1, of the power through a machine's core of it that is lost as heat in
     *                           the core (hysteresis and eddy currents). Absent, {@code FTuning.CORE_LOSS_DEFAULT}.
     * @param quenchDrop         a superconductor's drop once it quenches (current past its ampacity). Absent, the
     *                           conductor never quenches: it only heats when overloaded.
     * @param seebeck            microvolts a kelvin of difference across a junction of it drives, signed (real thermocouple tables:
     *                           copper +1.9, iron +19, constantan -35). A thermopile's return follows the gap between its two metals.
     *                           Absent, the seat estimates one from {@code electrodePotential} ({@code seebeckOrEstimate}).
     * @param pyroCoupling       0 to 1, how much charge a plate of it gives for a change in its temperature: real pyroelectric coefficient over
     *                           tourmaline's (about 4 uC per square metre per kelvin, the strongest common crystal). A plate answers only to
     *                           change, never to a steady heat. Absent is none.
     */
    public record Electrical(Optional<Float> drop, Optional<Float> electrodePotential, Optional<Float> conductivity,
                             Optional<VoltageBand> insulation,
                             Optional<Float> piezoCoupling, Optional<Float> rectifying,
                             Optional<SecondaryCell> secondaryCell, Optional<Float> coreLoss, Optional<Float> quenchDrop,
                             Optional<Float> seebeck, Optional<Float> pyroCoupling) {
        static final Electrical NONE = new Electrical(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

        /** The Seebeck figure (µV/K): the file's own, else an estimate from the electrode potential, else 0. */
        public float seebeckOrEstimate() {
            return seebeck.orElseGet(() -> electrodePotential.map(v -> v * io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.EGUN_PILE_EST_UV_PER_POTENTIAL).orElse(0f));
        }

        static final Codec<Electrical> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("drop").forGetter(Electrical::drop),
                Codec.FLOAT.optionalFieldOf("electrode_potential").forGetter(Electrical::electrodePotential),
                Codec.FLOAT.optionalFieldOf("conductivity").forGetter(Electrical::conductivity),
                VoltageBand.CODEC.optionalFieldOf("insulation").forGetter(Electrical::insulation),
                Codec.FLOAT.optionalFieldOf("piezo_coupling").forGetter(Electrical::piezoCoupling),
                Codec.FLOAT.optionalFieldOf("rectifying").forGetter(Electrical::rectifying),
                SecondaryCell.CODEC.optionalFieldOf("secondary_cell").forGetter(Electrical::secondaryCell),
                Codec.FLOAT.optionalFieldOf("core_loss").forGetter(Electrical::coreLoss),
                Codec.FLOAT.optionalFieldOf("quench_drop").forGetter(Electrical::quenchDrop),
                Codec.FLOAT.optionalFieldOf("seebeck").forGetter(Electrical::seebeck),
                Codec.FLOAT.optionalFieldOf("pyro_coupling").forGetter(Electrical::pyroCoupling)
        ).apply(instance, Electrical::new));
    }

    /**
     * Plate figures of a secondary (rechargeable) cell, per cell. A chemistry is one more material file with this block.
     *
     * @param emptyShare       the share of its rated current a cell still gives when empty: it holds full to the knee, ten per cent charge, then falls to this (the cliff).
     * @param coldFactor       the share of capacity left at the coldest ambient; 1 at room temperature.
     * @param chargeEfficiency the share of charged work kept; the rest heats the case.
     * @param gassing          whether overcharge electrolyses water into hydrogen; false for a cell that shrugs it off.
     * @param euPerIngot       charge one ingot of plate holds per cell, in Eu, when the chemistry states it. Absent, the pair's capacity is
     *                         derived from the gap between the anode's {@code hostPotential} and the cathode's electrode potential.
     * @param hostPotential    the potential the anode effectively sits at (graphite hosting lithium sits at lithium's), volts; absent for an
     *                         anode whose own plate is the active metal.
     * @param runawayTu        the case temperature at which the cell heats itself; absent for a cell that never runs away.
     * @param runawayHeat      the share of stored Eu that leaves as heat once a cell runs away (0 for none).
     * @param sealed           whether water in the case ruins the cell (rain, flooding, a bucket).
     * @param chargeFloorTu    the body temperature under which a charge plates the cell instead of filling it; absent for a cell that does not mind.
     */
    public record SecondaryCell(float emptyShare, Optional<Float> euPerIngot, float coldFactor,
                                float chargeEfficiency, boolean gassing,
                                Optional<Float> hostPotential, Optional<Float> runawayTu, float runawayHeat,
                                boolean sealed, Optional<Float> chargeFloorTu) {
        static final Codec<SecondaryCell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("empty_share", 1f).forGetter(SecondaryCell::emptyShare),
                Codec.FLOAT.optionalFieldOf("eu_per_ingot").forGetter(SecondaryCell::euPerIngot),
                Codec.FLOAT.optionalFieldOf("cold_factor", 1f).forGetter(SecondaryCell::coldFactor),
                Codec.FLOAT.optionalFieldOf("charge_efficiency", FTuning.BATTERY_CHARGE_EFFICIENCY).forGetter(SecondaryCell::chargeEfficiency),
                Codec.BOOL.optionalFieldOf("gassing", true).forGetter(SecondaryCell::gassing),
                Codec.FLOAT.optionalFieldOf("host_potential").forGetter(SecondaryCell::hostPotential),
                Codec.FLOAT.optionalFieldOf("runaway_tu").forGetter(SecondaryCell::runawayTu),
                Codec.FLOAT.optionalFieldOf("runaway_heat", 0f).forGetter(SecondaryCell::runawayHeat),
                Codec.BOOL.optionalFieldOf("sealed", false).forGetter(SecondaryCell::sealed),
                Codec.FLOAT.optionalFieldOf("charge_floor_tu").forGetter(SecondaryCell::chargeFloorTu)
        ).apply(instance, SecondaryCell::new));
    }

    /** {@code "#rrggbb"} (the hash optional) as a 24-bit int. */
    static final Codec<Integer> HEX = Codec.STRING.comapFlatMap(str -> {
        try {
            String h = str.startsWith("#") ? str.substring(1) : str;
            if (h.length() != 6)
                return DataResult.error(() -> "color must be #rrggbb: " + str);
            return DataResult.success(Integer.parseInt(h, 16));
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "color must be #rrggbb: " + str);
        }
    }, rgb -> String.format("#%06x", rgb & 0xFFFFFF));

    /** An id whose namespace may be left out ({@code feedback}). */
    private static final Codec<ResourceLocation> FEEDBACK_ID = Codec.STRING.comapFlatMap(str -> {
        try {
            return DataResult.success(str.contains(":") ? ResourceLocation.parse(str) : ResourceLocation.fromNamespaceAndPath("feedback", str));
        } catch (RuntimeException e) {
            return DataResult.error(() -> "not an id: " + str);
        }
    }, id -> id.getNamespace().equals("feedback") ? id.getPath() : id.toString());

    /** Hardness divides, so zero or less is refused at load rather than turning into Infinity Wu. */
    static final Codec<St> HARDNESS_CODEC = Units.codec(St::new).validate(st -> st.value() > 0
            ? DataResult.success(st) : DataResult.error(() -> "hardness must be positive: " + st.value()));

    public static final Codec<Material> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            HARDNESS_CODEC.fieldOf("hardness").forGetter(Material::hardness),
            Units.codec(Tu::new).optionalFieldOf("min_temperature", new Tu(0f)).forGetter(Material::minTemperature),
            Units.codec(Tu::new).optionalFieldOf("max_temperature", new Tu(Float.MAX_VALUE)).forGetter(Material::maxTemperature),
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC).optionalFieldOf("forms", Map.of()).forGetter(Material::forms),
            Codec.STRING.listOf().optionalFieldOf("exclude", List.of()).forGetter(Material::exclude),
            Units.codec(Density::new).optionalFieldOf("density", new Density(0f)).forGetter(Material::density),
            Kind.CODEC.optionalFieldOf("kind").forGetter(Material::kind),
            Trait.CODEC.listOf().optionalFieldOf("traits", List.of()).forGetter(Material::traits),
            Thermal.CODEC.optionalFieldOf("thermal", Thermal.NONE).forGetter(Material::thermal),
            Mechanical.CODEC.optionalFieldOf("mechanical", Mechanical.NONE).forGetter(Material::mechanical),
            Molten.CODEC.optionalFieldOf("molten", Molten.NONE).forGetter(Material::molten),
            Separation.CODEC.optionalFieldOf("separation", Separation.NONE).forGetter(Material::separation),
            Codec.FLOAT.optionalFieldOf("ampacity").forGetter(Material::ampacity),
            Codec.FLOAT.optionalFieldOf("corrosion_resistance").forGetter(Material::corrosionResistance),
            Combustion.CODEC.optionalFieldOf("combustion").forGetter(Material::combustion),
            // Sixteen is RecordCodecBuilder's ceiling, so the last keys ride as one group. The
            // JSON is unchanged: they stay plain top-level keys.
            Tail.CODEC.forGetter(m -> new Tail(m.electrical(), m.composition(), m.attuningElements(), new Magic(m.manaCapacity(), m.manaFlow(), m.structuralOrder(), m.soul(), m.nullElements()), m.color(), m.perks(), m.attunement(), m.food(), m.bears(), m.radioactivity(), m.catalyst(), m.potion(), m.storesXp(), m.neutron(), m.dyeable(), new Extras(m.luminance(), m.phosphor(), m.fastener(), m.toxicity(), m.corrosivity(), m.abundance(), m.ph(), m.attenuation(), m.transition(), m.refractiveIndex(), m.accepts(), m.tag(), m.relic(), m.setIn(), m.conduit(), m.additive())))
    ).apply(instance, (hardness, min, max, forms, exclude, density, kind, traits, thermal, mechanical,
                       molten, separation, ampacity, corrosion, combustion, tail) -> new Material(
            hardness, min, max, forms, exclude, density, kind, traits, thermal, mechanical, molten,
            separation, ampacity, corrosion, combustion, tail.electrical(), tail.composition(),
            tail.attuningElements(), tail.color(), tail.perks(), tail.attunement(), tail.food().map(f -> f.heated(thermal.specificHeat())), tail.bears(), tail.radioactivity(), tail.catalyst(), tail.potion(), tail.storesXp(), tail.luminance(), tail.phosphor(), tail.neutron(), tail.fastener(), tail.toxicity(), tail.corrosivity(), tail.abundance(), tail.ph(), tail.attenuation(), tail.transition(), tail.refractiveIndex(), tail.accepts(), tail.tag(), tail.relic(), tail.setIn(), tail.conduit(), tail.additive(), tail.magic().manaCapacity(), tail.magic().manaFlow(), tail.magic().structuralOrder(), tail.magic().soul(), tail.magic().nullElements(), tail.dyeable())));

    /**
     * The keys that did not fit the codec's sixteen.
     *
     * @param luminance block light (0 to 15) a lit lamp panel of this phosphor gives at full; absent, none.
     * @param phosphor  whether it glows under an electric current (an electroluminescent lamp panel can be made of it).
     * @param fastener coarse quality, 1 to 5, of a screw, bolt or rivet made of it (the Engineering Table's fasteners): strength, corrosion
     *                 and fit in one figure. Absent for a material that makes no fastener.
     * @param conduit how well the stuff carries a caster's mana when it lines a worn piece: above 0 it raises the wearer's mana regeneration
     *                (mithril), below 0 it soaks a spell and raises spell resistance (arcane cloth); absent for nearly everything. Read by the Iron's
     *                Spells interop ({@code compat/irons}).
     * @param setIn the metal body a converted vanilla tool or armour of this crystal is made of, the crystal set in it ({@code ModularConvert});
     *              absent, {@link io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning#CRYSTAL_BODY}. Only read on a crystal-kind material.
     * @param structuralOrder how ordered and binding its structure is, 0 to 1, for Desmos; absent, read off a crystal's hardness.
     * @param soul how much of a soul persists in it, 0 to 1, for Eidolon; absent, none.
     * @param nullElements the elements it takes no part in: it holds neither side of them and resists both.
     * @param manaCapacity how much mana a magic part of it holds (a spellbook cover), on the attunement capacities' scale; absent, the mean of
     *                     those capacities ({@code AttunementField.manaCapacity}).
     * @param manaFlow how fast it passes mana (a spellbook clasp, a staff rod), on the same scale; absent as {@code manaCapacity}.
     * @param attuningElements where it leans on each element's pair, -100 (wholly the mirror) to 100 ({@code AttunementField.lean});
     *                       an element not listed is derived from the other figures.
     */
    private record Tail(Electrical electrical, Map<ResourceLocation, Float> composition, Map<AttunementElement, Integer> attuningElements,
                        Magic magic, Optional<Integer> color,
                        Map<Perk, Integer> perks, Optional<Attuning> attunement, Optional<Food> food,
                        Map<ResourceLocation, Float> bears, Optional<Ru> radioactivity, Optional<Catalyst> catalyst, Optional<Potion> potion, boolean storesXp,
                        Optional<Neutron> neutron, Optional<Boolean> dyeable, Extras extras) {
        Optional<Integer> luminance() { return extras.luminance(); }
        boolean phosphor() { return extras.phosphor(); }
        Optional<Integer> fastener() { return extras.fastener(); }
        Optional<Float> toxicity() { return extras.toxicity(); }
        Optional<Float> corrosivity() { return extras.corrosivity(); }
        Optional<Float> abundance() { return extras.abundance(); }
        Optional<Float> ph() { return extras.ph(); }
        Optional<Float> attenuation() { return extras.attenuation(); }
        Optional<Float> transition() { return extras.transition(); }
        Optional<Float> refractiveIndex() { return extras.refractiveIndex(); }
        Map<String, List<String>> accepts() { return extras.accepts(); }
        Optional<String> tag() { return extras.tag(); }
        Optional<Relic> relic() { return extras.relic(); }
        Optional<ResourceLocation> setIn() { return extras.setIn(); }
        Optional<Float> conduit() { return extras.conduit(); }
        Optional<Additive> additive() { return extras.additive(); }

        static final com.mojang.serialization.MapCodec<Tail> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Electrical.CODEC.optionalFieldOf("electrical", Electrical.NONE).forGetter(Tail::electrical),
                Codec.unboundedMap(ResourceLocation.CODEC, Codec.FLOAT).optionalFieldOf("composition", Map.of()).forGetter(Tail::composition),
                Codec.unboundedMap(AttunementElement.CODEC, Codec.intRange(-100, 100)).optionalFieldOf("attuning_elements", Map.of()).forGetter(Tail::attuningElements),
                Magic.CODEC.forGetter(Tail::magic),
                HEX.optionalFieldOf("color").forGetter(Tail::color),
                Codec.unboundedMap(Perk.CODEC, Codec.intRange(1, 5)).optionalFieldOf("perks", Map.of()).forGetter(Tail::perks),
                Attuning.CODEC.optionalFieldOf("attuning").forGetter(Tail::attunement),
                Food.CODEC.optionalFieldOf("food").forGetter(Tail::food),
                Codec.unboundedMap(ResourceLocation.CODEC, Codec.FLOAT).optionalFieldOf("bears", Map.of()).forGetter(Tail::bears),
                Units.codec(Ru::new).optionalFieldOf("radioactivity").forGetter(Tail::radioactivity),
                Catalyst.CODEC.optionalFieldOf("catalyst").forGetter(Tail::catalyst),
                Potion.CODEC.optionalFieldOf("potion").forGetter(Tail::potion),
                Codec.BOOL.optionalFieldOf("stores_xp", false).forGetter(Tail::storesXp),
                Neutron.CODEC.optionalFieldOf("neutron").forGetter(Tail::neutron),
                Codec.BOOL.optionalFieldOf("dyeable").forGetter(Tail::dyeable),
                Extras.CODEC.forGetter(Tail::extras)
        ).apply(instance, Tail::new));
    }

    /** The magic figures, grouped only because a record codec stops at sixteen; the JSON keeps them top level. */
    private record Magic(Optional<Float> manaCapacity, Optional<Float> manaFlow, Optional<Float> structuralOrder, Optional<Float> soul,
                         List<AttunementElement> nullElements) {
        static final com.mojang.serialization.MapCodec<Magic> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.floatRange(0f, 100f).optionalFieldOf("mana_capacity").forGetter(Magic::manaCapacity),
                Codec.floatRange(0f, 100f).optionalFieldOf("mana_flow").forGetter(Magic::manaFlow),
                Codec.floatRange(0f, 1f).optionalFieldOf("structural_order").forGetter(Magic::structuralOrder),
                Codec.floatRange(0f, 1f).optionalFieldOf("soul").forGetter(Magic::soul),
                AttunementElement.CODEC.listOf().optionalFieldOf("null_elements", List.of()).forGetter(Magic::nullElements)
        ).apply(instance, Magic::new));
    }

    /**
     * What a relic file is: the part it is, and the techniques a built thing holding that part grants. A file with nothing to grant
     * writes the form alone ({@code "relic": "blade"}). {@code repair} lists the items that mend a worn part of it, an eighth of its life each
     * (the Engineering Table's Repair tab); empty, nothing mends it.
     */
    public record Relic(String form, List<ResourceLocation> grants, List<ResourceLocation> repair, Optional<Build> build) {
        public Relic(String form, List<ResourceLocation> grants, List<ResourceLocation> repair) {
            this(form, grants, repair, Optional.empty());
        }

        static final Codec<Relic> CODEC = Codec.withAlternative(RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("form").forGetter(Relic::form),
                ResourceLocation.CODEC.listOf().optionalFieldOf("grants", List.of()).forGetter(Relic::grants),
                ResourceLocation.CODEC.listOf().optionalFieldOf("repair", List.of()).forGetter(Relic::repair),
                Build.CODEC.optionalFieldOf("build").forGetter(Relic::build)
        ).apply(i, Relic::new)), Codec.STRING.xmap(form -> new Relic(form, List.of(), List.of()), Relic::form));
    }

    /**
     * The one finished item a found relic becomes ({@code modular/item/RelicBuilds}): its type and what fills each socket, authored so the
     * relic is a specific named thing and never a roll of its family's shapes. The socket with no {@code part} holds the relic part itself
     * (its part is the relic's {@code form}, its material the relic); an optional socket not listed is left empty.
     *
     * @param type    the modular type id.
     * @param sockets socket name to what fills it.
     */
    public record Build(ResourceLocation type, Map<String, BuildSocket> sockets) {
        static final Codec<Build> CODEC = RecordCodecBuilder.create(i -> i.group(
                FEEDBACK_ID.fieldOf("type").forGetter(Build::type),
                Codec.unboundedMap(Codec.STRING, BuildSocket.CODEC).fieldOf("sockets").forGetter(Build::sockets)
        ).apply(i, Build::new));
    }

    /**
     * One socket of a {@link Build}.
     *
     * @param part      the part id (the stock part for a socket of raw stock); absent for the relic part's own socket.
     * @param variant   the variant by name; empty for the part's first (a part with none is made one way).
     * @param axes      measured axes, in the axis's own unit; each must lie within its range and apply to the variant.
     * @param material  the material every slot of the part is made of; absent for the relic's own socket (the relic).
     * @param materials slots overriding {@code material} (a part's edge or lining), by slot name.
     * @param count     how many (lengths of haft, studs); within the socket's count.
     * @param dye       the RGB the part is dyed or painted, any part.
     * @param form      the stock form the part was cut from (the relic's own part: {@code ingot} unless it is cloth, {@code string}); absent, the first form the socket takes.
     */
    public record BuildSocket(Optional<ResourceLocation> part, String variant, Map<String, Float> axes, Optional<ResourceLocation> material,
                              Map<String, ResourceLocation> materials, int count, Optional<Integer> dye, Optional<String> form) {
        static final Codec<BuildSocket> CODEC = RecordCodecBuilder.create(i -> i.group(
                FEEDBACK_ID.optionalFieldOf("part").forGetter(BuildSocket::part),
                Codec.STRING.optionalFieldOf("variant", "").forGetter(BuildSocket::variant),
                Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("axes", Map.of()).forGetter(BuildSocket::axes),
                FEEDBACK_ID.optionalFieldOf("material").forGetter(BuildSocket::material),
                Codec.unboundedMap(Codec.STRING, FEEDBACK_ID).optionalFieldOf("materials", Map.of()).forGetter(BuildSocket::materials),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(BuildSocket::count),
                HEX.optionalFieldOf("dye").forGetter(BuildSocket::dye),
                Codec.STRING.optionalFieldOf("form").forGetter(BuildSocket::form)
        ).apply(i, BuildSocket::new));
    }

    /**
     * The last small keys, grouped only because a record codec stops at sixteen; the JSON keeps them top level.
     *
     * @param toxicity how harmful it is swallowed: a log-compressed index of the real oral LD50 in mg/kg (author 2026-11-13);
     *                 0 is harmless to eat, higher is deadlier. The index and its constants are in {@code docs/material_figures.md}.
     * @param corrosivity how hard it eats flesh and metal on contact: the distance of a working solution's pH from neutral (7), so
     *                    0 is neutral and a strong acid or a strong base is about 7. Not how poisonous it is: hydrofluoric acid
     *                    is a weak acid and a deadly poison. The index is in {@code docs/material_figures.md}.
     * @param ph the pH of a working aqueous solution, 0 (strong acid) to 14 (strong base), 7 neutral; absent for a fluid that is not a water solution
     *           (an organic electrolyte, an oil). {@code corrosivity} is its distance from 7; this says which way. A battery's fluid reads it with {@link Trait#ELECTROLYTE}.
     * @param attenuation how much light a metre of a fibre drawn from it loses, in dB per metre (real: soda-lime glass about 1, optical
     *                    glass 0.1, silica glass 0.0002); absent means it carries no light (opaque or tinted). Read by the optical
     *                    terminal's fibre links ({@code control/data/DataWires}).
     * @param transition the temperature (Tu) at which a shape-memory metal returns to the shape it was set in (real: nitinol about 60 C); absent for
     *                   a material that has none. Read by the thermal valve's spring.
     * @param refractiveIndex how strongly it bends light, 1 (vacuum) to about 2.5 (real: glass 1.5, quartz 1.55, diamond 2.42); absent for an
     *                        opaque material. Read by a telescope's lens parts.
     * @param accepts foreign items that are this material in a form, by form name: each entry an item id ({@code thaumaturge:cluster_copper}) or a
     *                {@code #tag}, or an item told apart by a component, {@code item[component={"field":"id"}]} ({@link ComponentItem}), for another
     *                mod's one item that holds many stuffs (an essentia crystal of each aspect). Only {@link #find}, a derived crystal melt and the recipe browser read it; nothing is generated from it and no step outputs
     *                it, so it is the compat key for another mod's mercury, cluster or finished gear. An id or tag nothing registers is ignored.
     * @param relic the shaped part this is (its form, for example {@code blade}, and what it grants) when the file is a relic, loaded from a {@code relic} folder
     *             instead of {@code material/}: a modular part that is its own thing, not a shape cut from a stock material. It carries the full figure
     *             set like any material, but has no stock forms, so no picker lists it and no item is generated; the part is found through its {@code MadeOf}.
     *             Absent for every ordinary material. See {@code docs/specs/relic_parts_spec.md}.
     * @param abundance how much of the crust is this stuff, in parts per million by mass (Earth's crust, bent for play where
     *                  the game's rock differs). Only on a material a vein yields: it sets the default weight of that
     *                  material's deposits ({@code worldgen/OreVein}), so a common ore is common and a rare one rare without a
     *                  hand-set number per file. Absent on a material that is not mined.
     */
    private record Extras(Optional<Integer> luminance, boolean phosphor, Optional<Integer> fastener, Optional<Float> toxicity,
                          Optional<Float> corrosivity, Optional<Float> abundance, Optional<Float> ph, Optional<Float> attenuation,
                          Optional<Float> transition, Optional<Float> refractiveIndex,
                          Map<String, List<String>> accepts, Optional<String> tag, Optional<Relic> relic,
                          Optional<ResourceLocation> setIn, Optional<Float> conduit, Optional<Additive> additive) {
        static final com.mojang.serialization.MapCodec<Extras> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.intRange(0, 15).optionalFieldOf("luminance").forGetter(Extras::luminance),
                Codec.BOOL.optionalFieldOf("phosphor", false).forGetter(Extras::phosphor),
                Codec.intRange(1, 5).optionalFieldOf("fastener").forGetter(Extras::fastener),
                Codec.floatRange(0f, Float.MAX_VALUE).optionalFieldOf("toxicity").forGetter(Extras::toxicity),
                Codec.floatRange(0f, 14f).optionalFieldOf("corrosivity").forGetter(Extras::corrosivity),
                Codec.floatRange(0f, 1_000_000f).optionalFieldOf("abundance").forGetter(Extras::abundance),
                Codec.floatRange(0f, 14f).optionalFieldOf("ph").forGetter(Extras::ph),
                Codec.floatRange(0f, Float.MAX_VALUE).optionalFieldOf("attenuation").forGetter(Extras::attenuation),
                Codec.floatRange(-273f, Float.MAX_VALUE).optionalFieldOf("transition").forGetter(Extras::transition),
                Codec.floatRange(1f, 10f).optionalFieldOf("refractive_index").forGetter(Extras::refractiveIndex),
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("accepts", Map.of()).forGetter(Extras::accepts),
                Codec.STRING.optionalFieldOf("tag").forGetter(Extras::tag),
                Relic.CODEC.optionalFieldOf("relic").forGetter(Extras::relic),
                ResourceLocation.CODEC.optionalFieldOf("set_in").forGetter(Extras::setIn),
                Codec.floatRange(-1f, 1f).optionalFieldOf("conduit").forGetter(Extras::conduit),
                Additive.CODEC.optionalFieldOf("additive").forGetter(Extras::additive)
        ).apply(instance, Extras::new));
    }

    /**
     * What it is as food ({@code docs/specs/feedback_food_spec.md} 3). Hunger and saturation are not
     * here: they are the vanilla figures of the {@code cooked} form's item, read off it, so a
     * modded food joins by naming its forms.
     *
     * @param moisture   fraction of the item that is water. Cooking drives it off; a food that has
     *                   lost much of it is dried.
     * @param pathogen   live-organism load a raw item carries, as a strength (the data is in Qu, up to
     *                   {@link ProcessTuning#FOOD_QU_PER_STRENGTH}). Heat kills a fraction of it each
     *                   tick, scaled by cooking speed ({@code Cooking.tick}).
     * @param toxin      stable-toxin load, a strength as {@code pathogen}. Heat does not touch it.
     * @param fat        0 to 1: slow absorption. With {@code fibre}, delays and stretches what its compounds do.
     * @param fibre      0 to 1: as {@code fat}.
     * @param compounds  named actives and a strength each (the data is Qu per item); what each does is a {@link Compound}.
     * @param perks      traits specific to this food, a potency each (Qu per item); what each does is a {@link FoodPerk}.
     * @param shelf      1 or more: how many times longer than a wet food it takes to rot (dry grain keeps).
     * @param mass       one item's heft against a middling piece (1): a thick cut takes {@code mass} times as long to cook and to dry
     *                   through, and its core lags a pan {@code mass} times as long. One temperature for the item; mass sets the rate.
     * @param charTemperature where it burns; absent, the material's {@code oxidation_temperature},
     *                   else {@link FTuning#FOOD_CHAR_TU}.
     */
    public record Food(float moisture, float pathogen, float toxin, Optional<Tu> charTemperature,
                       float fat, float fibre, Map<String, Float> compounds, Map<String, Float> perks, float shelf, float mass) {
        /**
         * An amount of an active in Qu on disk, a strength in memory: the one read site of
         * {@link ProcessTuning#FOOD_QU_PER_STRENGTH}. Over a full strength's worth is refused.
         */
        private static final Codec<Float> QU_AS_STRENGTH = Units.codec(Qu::new)
                .validate(q -> q.value() >= 0f && q.value() <= ProcessTuning.FOOD_QU_PER_STRENGTH + 1e-6f
                        ? DataResult.success(q) : DataResult.error(() -> "amount " + q.value() + " Qu is not within 0 to " + ProcessTuning.FOOD_QU_PER_STRENGTH))
                .xmap(q -> q.value() / ProcessTuning.FOOD_QU_PER_STRENGTH, strength -> new Qu(strength * ProcessTuning.FOOD_QU_PER_STRENGTH));

        /**
         * This food with its heft scaled by its specific heat against a wet food's ({@code FTuning.FOOD_REFERENCE_SPECIFIC_HEAT}): the
         * file states how big a piece is, the material states how much heat that piece takes, and a dry grain warms and dries faster
         * than a wet cut of the same size.
         */
        public Food heated(Optional<SpecificHeat> cp) {
            if (cp.isEmpty())
                return this;
            float heft = Math.max(0.2f, Math.min(10f, mass * cp.get().workPerMuPerTu() / FTuning.FOOD_REFERENCE_SPECIFIC_HEAT));
            return new Food(moisture, pathogen, toxin, charTemperature, fat, fibre, compounds, perks, shelf, heft);
        }

        /** A strength (the held figure) as the Qu it stands for, for display. */
        public static Qu qu(float strength) {
            return new Qu(strength * ProcessTuning.FOOD_QU_PER_STRENGTH);
        }

        static final Codec<Food> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.floatRange(0f, 1f).optionalFieldOf("moisture", 0.7f).forGetter(Food::moisture),
                QU_AS_STRENGTH.optionalFieldOf("pathogen", 0f).forGetter(Food::pathogen),
                QU_AS_STRENGTH.optionalFieldOf("toxin", 0f).forGetter(Food::toxin),
                Units.codec(Tu::new).optionalFieldOf("char_tu").forGetter(Food::charTemperature),
                Codec.floatRange(0f, 1f).optionalFieldOf("fat", 0f).forGetter(Food::fat),
                Codec.floatRange(0f, 1f).optionalFieldOf("fibre", 0f).forGetter(Food::fibre),
                Codec.unboundedMap(Codec.STRING, QU_AS_STRENGTH).optionalFieldOf("compounds", Map.of()).forGetter(Food::compounds),
                Codec.unboundedMap(Codec.STRING, QU_AS_STRENGTH).optionalFieldOf("perks", Map.of()).forGetter(Food::perks),
                Codec.floatRange(1f, 1000f).optionalFieldOf("shelf", 1f).forGetter(Food::shelf),
                Codec.floatRange(0.2f, 10f).optionalFieldOf("mass", 1f).forGetter(Food::mass)
        ).apply(instance, Food::new));

        /** Compounds and perks as one map, perks under {@code perk:<id>}: the blends and the dose carry both the same way. */
        public Map<String, Float> actives() {
            if (perks.isEmpty())
                return compounds;
            Map<String, Float> out = new java.util.HashMap<>(compounds);
            perks.forEach((id, potency) -> out.put(FoodPerk.PREFIX + id, potency));
            return out;
        }
    }

    /**
     * Where and how it takes an attunement (enchanting, {@code docs/specs/feedback_enchanting_spec.md} 3-4): the field acts only
     * while the part is under {@code temperature} and over {@code lock}; {@code coercive} is the field below which
     * nothing moves, {@code loopWidth} how wide the swing past it is, {@code lag} the ticks polarization takes to follow.
     * {@code cold}: the material is worked without heat (anything but a metal), so it is attuned without it -- it
     * needs no heat to start and does not cool during the game, sitting at {@code temperature} throughout.
     */
    public record Attuning(Tu temperature, Tu lock, float coercive, float loopWidth, float lag, boolean cold) {
        static final Codec<Attuning> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Units.codec(Tu::new).fieldOf("temperature").forGetter(Attuning::temperature),
                Units.codec(Tu::new).fieldOf("lock").forGetter(Attuning::lock),
                Codec.floatRange(0.05f, 0.9f).fieldOf("coercive").forGetter(Attuning::coercive),
                Codec.floatRange(0.05f, 1f).fieldOf("loop_width").forGetter(Attuning::loopWidth),
                Codec.floatRange(1f, 40f).fieldOf("lag").forGetter(Attuning::lag),
                Codec.BOOL.optionalFieldOf("cold", false).forGetter(Attuning::cold)
        ).apply(instance, Attuning::new));
    }

    /**
     * Its attuning figures: the file's, else every material can be attuned. shortcut: the
     * fallback borrows the cold end of the working window (a cold-worked material a flat point) and one loop
     * for all; give a material a {@code attuning} block when it should play differently.
     */
    public Attuning attuning() {
        return attunement.orElseGet(() -> {
            float top = minTemperature.value() > 0 ? minTemperature.value()
                    : io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.ENCHANT_COLD_POINT_TU;
            return new Attuning(new Tu(top), new Tu(top - io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.ENCHANT_WINDOW_TU),
                    io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.ENCHANT_COERCIVE,
                    io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.ENCHANT_LOOP_WIDTH,
                    io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.ENCHANT_LAG_TICKS,
                    kind.orElse(null) != Kind.METAL);
        });
    }

    /**
     * What dissolving this material puts into a solution: its constituent materials and their
     * shares. An alloy says so ({@code composition} in its file, e.g. brass is copper and zinc); a
     * pure material has none and dissolves as itself. Shares are normalised here, so a file may
     * write them as fractions or as parts.
     */
    public Map<ResourceLocation, Float> constituents(ResourceLocation id) {
        if (composition.isEmpty())
            return Map.of(id, 1f);
        float total = 0f;
        for (float share : composition.values())
            total += share;
        Map<ResourceLocation, Float> out = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, Float> e : composition.entrySet())
            out.put(e.getKey(), e.getValue() / total);
        return out;
    }

    /**
     * The form types that apply to this material's kind and that it has no explicit item for and
     * does not exclude.
     */
    public Set<String> generated(Map<String, FormType> types) {
        Set<String> out = new TreeSet<>();
        types.forEach((form, type) -> {
            if (generates(form, type))
                out.add(form);
        });
        return out;
    }

    /** Whether {@link #generated} holds {@code form}: one form's check, without building and sorting the whole set (the JEI part-bench cards ask this per material per option). */
    private boolean generates(String form, FormType type) {
        return type.appliesTo(this) && !forms.containsKey(form) && !exclude.contains(form)
                && type.needs().stream().allMatch(needed -> forms.containsKey(needed) || !exclude.contains(needed));
    }

    /** Every form another mod's item may be this material in by its common tag: the forms it has, and every whole-item form type that applies to it. */
    public Set<String> tagForms() {
        Set<String> out = new TreeSet<>(generated(FormItems.types()));
        FormItems.types().forEach((form, type) -> {
            if (!type.part() && type.appliesTo(this))
                out.add(form);
        });
        out.addAll(forms.keySet());
        return out;
    }

    /** Where an item sits in the material table: which material, in which form. */
    public record Located(ResourceLocation id, Material material, String form) {}

    /** The material and form {@code item} is, if any material lists or generated it. */
    public static Optional<Located> find(Map<ResourceLocation, Material> materials, Item item) {
        // A shaped part is one item for every material: it is told by its MadeOf, not its item.
        if (item instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem)
            return Optional.empty();
        Index index = index(materials);
        Located own = index.items().get(item);
        if (own != null)
            return Optional.of(own);
        // A foreign item (another mod's alchemical brass ingot) is the material and form its common tag names: tagged brass ingot, it is brass.
        // Only a listed or generated item of ours wins over the tag, so our own forms never change.
        return item.builtInRegistryHolder().tags()
                .map(t -> index.tags().get(t.location()))
                .filter(java.util.Objects::nonNull)
                .findFirst();
    }

    /**
     * Item to where it sits, common tag to where it points, and item to the materials its components choose between,
     * first material in table order winning.
     */
    private record Index(Map<Item, Located> items, Map<ResourceLocation, Located> tags, Map<Item, List<Keyed>> keyed) {}

    private record Keyed(ComponentItem entry, Located at) {}

    /** Whether {@code item} is a different material for different components, so that only its stack says which. */
    public static boolean componentKeyed(Map<ResourceLocation, Material> materials, Item item) {
        return index(materials).keyed().containsKey(item);
    }

    /** The stacks {@code accepts} names for {@code form}: plain foreign items, and component-told ones with the component set. */
    public List<net.minecraft.world.item.ItemStack> acceptedStacks(String form) {
        List<net.minecraft.world.item.ItemStack> out = new java.util.ArrayList<>();
        for (String entry : accepts().getOrDefault(form, List.of())) {
            var keyed = ComponentItem.parse(entry);
            if (keyed.isPresent()) {
                keyed.get().stack().ifPresent(out::add);
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(entry);
            if (id != null)
                BuiltInRegistries.ITEM.getOptional(id).ifPresent(i -> out.add(new net.minecraft.world.item.ItemStack(i)));
        }
        return out;
    }

    /** Every stack the recipe browser shows as this material: its own items, then other mods'. */
    public List<net.minecraft.world.item.ItemStack> shownStacks(ResourceLocation id) {
        java.util.Set<Item> plain = new java.util.LinkedHashSet<>(items(id).values());
        plain.addAll(foreignItems(id));
        List<net.minecraft.world.item.ItemStack> out = new java.util.ArrayList<>();
        plain.forEach(i -> out.add(new net.minecraft.world.item.ItemStack(i)));
        accepts().values().forEach(entries -> entries.forEach(entry ->
                ComponentItem.parse(entry).flatMap(ComponentItem::stack).ifPresent(out::add)));
        return out;
    }

    /** Rebuilt only when the table instance changes (a reload or sync). */
    private static final Map<Map<ResourceLocation, Material>, Index> INDEXES = new java.util.IdentityHashMap<>();

    private static synchronized Index index(Map<ResourceLocation, Material> materials) {
        Index have = INDEXES.get(materials);
        if (have != null)
            return have;
        // The client and the server each hold a table; a few stale ones after reloads are dropped rather than tracked.
        if (INDEXES.size() >= 4)
            INDEXES.clear();
        Map<Item, Located> built = new java.util.IdentityHashMap<>();
        Map<ResourceLocation, Located> tags = new java.util.HashMap<>();
        for (Map.Entry<ResourceLocation, Material> e : materials.entrySet())
            for (Map.Entry<String, Item> form : e.getValue().items(e.getKey()).entrySet()) {
                Located at = new Located(e.getKey(), e.getValue(), form.getKey());
                built.putIfAbsent(form.getValue(), at);
                tags.putIfAbsent(ResourceLocation.fromNamespaceAndPath("c",
                        io.github.soundgoodizerfan.feedback.data.FormData.tagFolder(form.getKey()) + "/" + e.getValue().tagName(e.getKey(), form.getKey())), at);
            }
        // Another mod's nugget, plate or block of a material whose file lists no such form is still that material in that form: any form type
        // that applies to the material is read from its common tag, after every own form so none is displaced.
        for (Map.Entry<ResourceLocation, Material> e : materials.entrySet())
            for (String form : e.getValue().tagForms())
                tags.putIfAbsent(ResourceLocation.fromNamespaceAndPath("c",
                        io.github.soundgoodizerfan.feedback.data.FormData.tagFolder(form) + "/" + e.getValue().tagName(e.getKey(), form)),
                        new Located(e.getKey(), e.getValue(), form));
        // Foreign items a file names under `accepts` come after every own form, so they never displace one.
        Map<Item, List<Keyed>> keyed = new java.util.IdentityHashMap<>();
        for (Map.Entry<ResourceLocation, Material> e : materials.entrySet())
            e.getValue().accepts().forEach((form, entries) -> {
                Located at = new Located(e.getKey(), e.getValue(), form);
                for (String entry : entries) {
                    var component = ComponentItem.parse(entry);
                    if (component.isPresent()) {
                        BuiltInRegistries.ITEM.getOptional(component.get().item())
                                .ifPresent(item -> keyed.computeIfAbsent(item, i -> new java.util.ArrayList<>()).add(new Keyed(component.get(), at)));
                        continue;
                    }
                    boolean tag = entry.startsWith("#");
                    ResourceLocation id = ResourceLocation.tryParse(tag ? entry.substring(1) : entry);
                    if (id == null)
                        continue;
                    if (tag)
                        tags.putIfAbsent(id, at);
                    else
                        BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> built.putIfAbsent(item, at));
                }
            });
        Index made = new Index(built, tags, keyed);
        INDEXES.put(materials, made);
        return made;
    }

    /**
     * What {@code stack} is: a shaped part by its {@link io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill} (in the form named by the part's
     * item, {@code pickaxe_head}), anything else by its item.
     */
    public static Optional<Located> find(Map<ResourceLocation, Material> materials, net.minecraft.world.item.ItemStack stack) {
        // A thing another item holds whole (a suit module, a live circuit, a spell core) is found by its nest form.
        if (stack.has(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get())
                || stack.has(io.github.soundgoodizerfan.feedback.registry.FDataComponents.CIRCUIT.get())
                || stack.getItem() instanceof io.github.soundgoodizerfan.feedback.weapon.spell.SpellCoreItem) {
            Optional<Located> held = io.github.soundgoodizerfan.feedback.modular.type.ModularNest.locate(materials, stack);
            if (held.isPresent())
                return held;
        }
        io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill made = stack.get(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get());
        // Raw stock the enchanting table stamped (a rod, a grip) is still found by its item: the stamp only carries the attunement.
        if (made == null || !(stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem)) {
            for (Keyed k : index(materials).keyed().getOrDefault(stack.getItem(), List.of()))
                if (k.entry().matches(stack))
                    return Optional.of(k.at());
            return find(materials, stack.getItem());
        }
        Material m = materials.get(made.material());
        return m == null ? Optional.empty()
                : Optional.of(new Located(made.material(), m, BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()));
    }

    /**
     * The item that is this material in {@code form} -- its ingot, its plate -- if it has one: the
     * explicit entry, else the generated item unless the form is excluded. For a consumer that
     * needs one form (an engine's cost in ingots) rather than the whole map.
     */
    public java.util.Optional<Item> item(ResourceLocation id, String form) {
        if (forms.containsKey(form))
            return BuiltInRegistries.ITEM.getOptional(forms.get(form));
        // A part form's item is shared by every material, so the registry alone says yes for air's cylinder: ask the form type too.
        FormType type = FormItems.types().get(form);
        if (exclude.contains(form) || type == null || !generates(form, type))
            return java.util.Optional.empty();
        return BuiltInRegistries.ITEM.getOptional(FormItems.itemId(id, form));
    }

    /**
     * One piece of {@code form} as a stack: the form's item, and for a shaped part the
     * fill that makes it this material's. What a form step produces.
     */
    public java.util.Optional<net.minecraft.world.item.ItemStack> stack(ResourceLocation id, String form) {
        return item(id, form).map(i -> {
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(i);
            if (i instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem)
                stack.set(io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get(), io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill.stock(id, PART_STOCK, 1));
            return stack;
        });
    }

    /** What a form step takes: the item, and for a shaped part also its material, so copper's cylinder is not steel's. */
    public java.util.Optional<net.minecraft.world.item.crafting.Ingredient> ingredient(ResourceLocation id, String form) {
        var own = item(id, form).map(i -> i instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem
                ? net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(false,
                io.github.soundgoodizerfan.feedback.registry.FModular.FILL.get(), io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.Fill.stock(id, PART_STOCK, 1), i)
                : net.minecraft.world.item.crafting.Ingredient.of(i));
        // A form that is only another mod's component-told item (an essentia crystal) is asked for by material and form.
        if (own.isPresent() || !componentForm(form))
            return own;
        return java.util.Optional.of(new MaterialIngredient(java.util.Optional.of(form), java.util.Optional.empty(), java.util.Optional.empty(),
                Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, java.util.Optional.of(id), List.of()).toVanilla());
    }

    private boolean componentForm(String form) {
        return accepts().getOrDefault(form, List.of()).stream().anyMatch(e -> ComponentItem.parse(e).isPresent());
    }

    /** The forms this material can be stock in: those it has items of, and those that are only a component-told item. */
    public java.util.Set<String> stockForms(ResourceLocation id) {
        java.util.Set<String> out = new java.util.LinkedHashSet<>(items(id).keySet());
        accepts().keySet().stream().filter(this::componentForm).forEach(out::add);
        return out;
    }

    /** {@code count} of this material in {@code form} as a stack: its own item, else the accepted one that stands for it. */
    public java.util.Optional<net.minecraft.world.item.ItemStack> stockStack(ResourceLocation id, String form, int count) {
        return stack(id, form).or(() -> componentForm(form) ? acceptedStacks(form).stream().findFirst() : java.util.Optional.empty())
                .map(s -> s.copyWithCount(Math.min(count, s.getMaxStackSize())));
    }

    /** The stock a machined part is recorded as made of: what mends it, and what a form step makes. */
    private static final String PART_STOCK = "ingot";

    /**
     * Every item that is this material in some form but is not one this file lists or generates: whatever other mods tag
     * {@code c:<folder>/<material>} for a form the material has, and what {@code accepts} names. Exactly the items {@link #find} resolves
     * to this material through its fallbacks; the recipe browser's item box lists them beside {@link #items}.
     */
    public java.util.Set<Item> foreignItems(ResourceLocation id) {
        java.util.Set<Item> out = new java.util.LinkedHashSet<>();
        for (String form : tagForms())
            tagItems(out, ResourceLocation.fromNamespaceAndPath("c",
                    io.github.soundgoodizerfan.feedback.data.FormData.tagFolder(form) + "/" + tagName(id, form)));
        accepts.values().forEach(entries -> {
            for (String entry : entries) {
                boolean tag = entry.startsWith("#");
                ResourceLocation at = ResourceLocation.tryParse(tag ? entry.substring(1) : entry);
                if (at == null)
                    continue;
                if (tag)
                    tagItems(out, at);
                else
                    BuiltInRegistries.ITEM.getOptional(at).ifPresent(out::add);
            }
        });
        out.removeAll(items(id).values());
        return out;
    }

    private static void tagItems(java.util.Set<Item> out, ResourceLocation tag) {
        BuiltInRegistries.ITEM.getTagOrEmpty(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, tag))
                .forEach(holder -> out.add(holder.value()));
    }

    /**
     * Form name to item, explicit entries and generated ones together. A form whose item is not
     * registered is left out rather than failing: a step then simply does not apply.
     */
    public Map<String, Item> items(ResourceLocation id) {
        Map<String, Item> out = new LinkedHashMap<>();
        forms.forEach((form, item) -> BuiltInRegistries.ITEM.getOptional(item).ifPresent(i -> out.put(form, i)));
        for (String form : generated(FormItems.types()))
            BuiltInRegistries.ITEM.getOptional(FormItems.itemId(id, form)).ifPresent(i -> out.put(form, i));
        return out;
    }
}

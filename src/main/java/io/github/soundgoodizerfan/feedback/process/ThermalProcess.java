// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.core.unit.Units;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What a set of materials becomes when held in a temperature band for long enough.
 *
 * <h2>The same claim {@link Deformation} makes</h2>
 * This is a property of the materials, not a recipe belonging to a machine. The crucible never
 * consults a list of things it can make; it holds items at whatever temperature its fire and its
 * mass produce, and what happens to them is their own business. A crucible asked what it makes
 * has no answer, which is correct.
 *
 * <h2>Completion is TPu, not elapsed time</h2>
 * A flat {@code holdTicks} is replaced by {@code requiredTpu}: a process
 * needs a quantity of progress, not a duration, and how fast that progress accrues is a property
 * of the current thermal conditions rather than the recipe. {@code requiredTpu} is expressed in
 * the same units the old field was -- ticks-equivalent, at perfect conditions -- so a process
 * held exactly at {@link #optimalTemperature} completes in exactly {@code requiredTpu} ticks, the
 * same number that used to be a flat countdown. Drift off the optimum and it takes longer; drift
 * out of the band entirely and it starts giving ground back (see {@link #suitability}). This is
 * what lets a better vessel, a hotter fire, or simply better aim finish the same transformation
 * faster, which a flat tick count could never express.
 *
 * <h2>Four numbers, four different kinds of failure</h2>
 * Philosophy 7 wants overrun to have a character rather than to be a timer running out, and the
 * shape of that is in these fields:
 * <ul>
 *   <li><b>Below {@code minTemperature}</b> -- no TPu accumulates, and what has already been
 *       gained decays gently ({@code FTuning.TPU_DECAY_PER_TICK}) rather than resetting outright.
 *       The player may fail safely in this direction all day; they only pay for how long they
 *       stayed there.</li>
 *   <li><b>Above {@code maxTemperature}</b> -- the same decay, but now they are climbing towards
 *       the expensive direction and have no way of knowing how close they are.</li>
 *   <li><b>Above {@code spoilTemperature}</b> -- the inputs are destroyed, immediately, and turn
 *       into {@code spoiled}. This is the overrun, and it is the same idea as a plate being
 *       hammered into foil: the machine did not stop, so it kept doing what it does.</li>
 *   <li><b>Changing faster than {@code maxRateTuPerTick}, in either direction</b> -- the process
 *       will not take, and accumulated TPu decays the same as being out of band. Nothing is
 *       destroyed; the player simply cannot work out why it is not working, which is the one
 *       failure that instruments genuinely fix. It is also what makes a large vessel
 *       <em>necessary</em> rather than merely nicer: a small crucible on a full fire climbs at
 *       29 Tu/t and can never satisfy a 25 Tu/t limit. Symmetrically, annealing's slow-cool
 *       requirement is this same bound applied to the way down.</li>
 * </ul>
 *
 * <h2>Tempering: a hold that only counts on the way down</h2>
 * {@code requireCooling} is the one thing tempering needed that carburizing did not. Philosophy 14
 * says an actuator is a switch, never a dial, so there is no rate to store here -- the only lever
 * a Damper gives the player is on/off, timed by hand or by a controller, exactly like the Bellows/
 * Bimetallic-Strip thermostat. So the process asks for a direction instead of a rate: while this is
 * true, a tick where the body is flat or heating neither accumulates nor decays TPu -- paused, not
 * lost, unlike the out-of-band case above -- until the body is actually cooling in-band. The
 * player still has to get it there by reheating past the band first and then shutting the fire off
 * or opening a Damper; nothing new is needed for that half, it falls out of the existing fire/leak
 * model.
 * <p>
 * That "no rate to store" is about the <em>actuator</em> -- a Damper stays on/off regardless.
 * The <em>recipe</em> is a different contract: annealing pairs {@code requireCooling} with a tight
 * {@link #maxRateTuPerTick}, so a process can still demand a slow cool without the mod ever
 * inventing a rate the player dials. They get there by timing the same on/off switch more
 * patiently -- a thicker vessel or a slower damper cycle, not a new kind of control.
 *
 * @param inputs              everything that must be present. Ingredients, so tags work and no
 *                            identity is ever named.
 * @param minTemperature      bottom of the band, in Tu. For a melt, this is the melt point and
 *                            the only number that matters -- see the class doc.
 * @param optimalTemperature  where TPu accumulates fastest (suitability 1.0), in Tu.
 * @param maxTemperature      top of the band, in Tu.
 * @param requiredTpu         how much progress the transformation needs, in ticks-equivalent at
 *                            {@link #optimalTemperature}. {@link #NO_HOLD} for a pooled
 *                            vanilla-fallback card with no honest figure to publish; {@code 0}
 *                            (a melt) completes the instant it is in band, regardless of
 *                            suitability.
 * @param maxRateTuPerTick    fastest the temperature may be changing, in either direction, while
 *                            TPu accumulates. Originally heating-only ({@code max_heating}),
 *                            widened when annealing turned up needing the same bound on the way
 *                            down: a cool that outruns this is a quench, not an anneal, and the
 *                            physical mistake is the same shape either direction -- one field
 *                            covers both rather than a second one covering the mirror case. See
 *                            §3.3's own note on {@code CrucibleBlockEntity}/{@code
 *                            ThermalVesselBlockEntity} disagreeing about a shared rule; this was a
 *                            second instance the audit that widened this field turned up (the
 *                            crucible checked heating only, the vessel already checked both ways
 *                            by accident) rather than a new design decision.
 * @param result              what the inputs become, if it is an item. Empty for a melt, where
 *                            {@link #resultFluid} is the real output instead.
 * @param spoilTemperature    above this the batch is ruined. Same as {@code maxTemperature} would
 *                            make the safe direction unsafe, so it always sits well above it.
 * @param spoiled             what is left when it is.
 * @param resultFluid         what the inputs become, if it is a fluid -- a melt. Empty for every
 *                            ordinary process. Never both this and {@link #result} at once.
 * @param requireCooling      tempering's flag -- see above. False for every ordinary process.
 *                            Annealing is this same flag plus a tight {@link #maxRateTuPerTick}:
 *                            no new mechanic, just both existing knobs turned at once.
 * @param airless             the row only runs in a sealed vessel with no air blowing in (charcoal is
 *                            wood heated without air; in an open fire it just burns). False for every
 *                            ordinary process. Read by {@link ThermalProcessTable#find(List, boolean)}.
 * @param atmosphere          a gas the vessel's tank must hold for the batch to come out right (sintering in
 *                            nitrogen). A batch finished without it yields {@link #spoiled} instead of
 *                            {@link #result} and the gas is spent only when it was there. Absent for every
 *                            ordinary process.
 * @param phase               a liquid boiling to its gas, or the gas condensing back ({@link PhaseChange}): the row's
 *                            {@code min_temperature} is the boiling point. Such a row is read by {@link ThermalProcessTable#boiling}
 *                            and {@code condensing}, never matched against items, and is not in {@code entries()}.
 * @param quench              a quench (optional {@code medium}, a fluid id, soul_oil for a tank quench; water when absent): {@code inputs} are what is quenched, {@code min_temperature} how hot it must still be when it enters water, {@code result}
 *                            what it becomes. Read by {@code Quenching} on a thrown item in water, never held by a vessel; not in {@code entries()}.
 * @param dip                 an item meeting a bath ({@link Dip}): bleach, dye, stain, wash, enamel, a hot dip, an imbue. Read by {@code Dipping} on a held
 *                            item against a vessel's tank, never held by a vessel; not in {@code entries()}.
 * @param reaction            the widening petrochemistry spec 7 asks for: fluids in and out, a pressure
 *                            window, a catalyst, a side product. Absent for every item-and-heat process,
 *                            which is what keeps this one schema (memory: widen, do not fork). A row
 *                            that carries one is read by the reactor, never by a crucible or vessel
 *                            ({@code ThermalProcessTable#find} skips it); its {@code inputs} may be empty.
 */
public record ThermalProcess(List<Ingredient> inputs,
                             Tu minTemperature,
                             Tu optimalTemperature,
                             Tu maxTemperature,
                             float requiredTpu,
                             TuRate maxRateTuPerTick,
                             ItemStack result,
                             Tu spoilTemperature,
                             ItemStack spoiled,
                             FluidStack resultFluid,
                             boolean requireCooling,
                             Optional<Reaction> reaction,
                             boolean airless,
                             Optional<Amount> atmosphere,
                             Special special) {

    /**
     * The four kinds of row a vessel never runs: a phase ({@link PhaseChange}), a quench, a dip, an electrolysis and a freeze ({@link Casting}, derived, sent to the client only). Also holds {@code fire}, the one a vessel does run (a coat fired onto the first input; the row stays in {@code entries()}). Kept in one record so the row's own
     * codec stays inside the sixteen fields a record codec takes; each is still a top-level key of the row's JSON.
     */
    public record Special(Optional<PhaseChange.Phase> phase, boolean quench, Optional<Dip> dip, Optional<Electrolysis> electrolysis,
                          Optional<Casting> freeze, Optional<Dip.Coat> fire, Optional<net.minecraft.resources.ResourceLocation> medium,
                          boolean agnostic, Optional<Rabble> rabble, int takes) {
        /** The row's working shape with a rabble and one piece taken per result: the arity every earlier caller uses. */
        public Special(Optional<PhaseChange.Phase> phase, boolean quench, Optional<Dip> dip, Optional<Electrolysis> electrolysis,
                       Optional<Casting> freeze, Optional<Dip.Coat> fire, Optional<net.minecraft.resources.ResourceLocation> medium, boolean agnostic,
                       Optional<Rabble> rabble) {
            this(phase, quench, dip, electrolysis, freeze, fire, medium, agnostic, rabble, 1);
        }

        /** The row's working shape without a rabble: the arity every earlier caller uses. */
        public Special(Optional<PhaseChange.Phase> phase, boolean quench, Optional<Dip> dip, Optional<Electrolysis> electrolysis,
                       Optional<Casting> freeze, Optional<Dip.Coat> fire, Optional<net.minecraft.resources.ResourceLocation> medium, boolean agnostic) {
            this(phase, quench, dip, electrolysis, freeze, fire, medium, agnostic, Optional.empty(), 1);
        }

        public static final Special NONE = new Special(Optional.empty(), false, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), false);

        /** The same with the form-agnostic flag set: what goes over the wire, since an ingredient reaches the client as a plain list of stacks. */
        public Special withAgnostic(boolean value) {
            return new Special(phase, quench, dip, electrolysis, freeze, fire, medium, value, rabble, takes);
        }

        public static final com.mojang.serialization.MapCodec<Special> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                PhaseChange.Phase.CODEC.optionalFieldOf("phase").forGetter(Special::phase),
                Codec.BOOL.optionalFieldOf("quench", false).forGetter(Special::quench),
                Dip.CODEC.optionalFieldOf("dip").forGetter(Special::dip),
                Electrolysis.CODEC.optionalFieldOf("electrolysis").forGetter(Special::electrolysis),
                Casting.CODEC.optionalFieldOf("freeze").forGetter(Special::freeze),
                Dip.Coat.CODEC.optionalFieldOf("fire").forGetter(Special::fire),
                net.minecraft.resources.ResourceLocation.CODEC.optionalFieldOf("medium").forGetter(Special::medium),
                // Computed from the inputs on the server and set only for the wire; never authored.
                Codec.BOOL.optionalFieldOf("agnostic", false).forGetter(Special::agnostic),
                Rabble.CODEC.optionalFieldOf("rabble").forGetter(Special::rabble),
                // Pieces of the single input one finished hold takes for one result (two logs make one hard charcoal).
                Codec.intRange(1, 64).optionalFieldOf("takes", 1).forGetter(Special::takes)
        ).apply(i, Special::new));
    }

    /**
     * A row that needs a charge stirred while it works (puddling): the vessel's rabble must turn within this band of RPM or the hold does
     * not advance. A vessel with no shaft never turns one, so the row runs only in a kind that has one.
     */
    public record Rabble(float minRpm, float maxRpm) {
        public static final Codec<Rabble> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.FLOAT.fieldOf("min_rpm").forGetter(Rabble::minRpm),
                Codec.FLOAT.fieldOf("max_rpm").forGetter(Rabble::maxRpm)
        ).apply(i, Rabble::new));

        public boolean holds(float rpm) {
            return rpm >= minRpm && rpm <= maxRpm;
        }
    }

    public Optional<Rabble> rabble() {
        return special.rabble();
    }

    public Optional<PhaseChange.Phase> phase() {
        return special.phase();
    }

    public boolean quench() {
        return special.quench();
    }

    /** The fluid a quench row is done in (a fluid id); absent means water. */
    public Optional<net.minecraft.resources.ResourceLocation> medium() {
        return special.medium();
    }

    public Optional<Dip> dip() {
        return special.dip();
    }

    public Optional<Electrolysis> electrolysis() {
        return special.electrolysis();
    }

    public Optional<Casting> freeze() {
        return special.freeze();
    }

    /** A coat fired onto the first input (enamel in a kiln): the first input comes out carrying it, whole. A vessel runs this row. */
    public Optional<Dip.Coat> fire() {
        return special.fire();
    }

    /** A melt freezing in a mold, as the row the recipe browser draws: never authored, never run by a vessel. */
    public static ThermalProcess freezing(Casting casting) {
        Tu at = casting.solidifyTemperature();
        return new ThermalProcess(List.of(), at, at, new Tu(Float.MAX_VALUE), NO_HOLD, new TuRate(Float.MAX_VALUE), casting.result(),
                new Tu(Float.MAX_VALUE), ItemStack.EMPTY, FluidStack.EMPTY, false, Optional.empty(), false, Optional.empty(),
                new Special(Optional.empty(), false, Optional.empty(), Optional.empty(), Optional.of(casting), Optional.empty(), Optional.empty(), false));
    }

    /** The item-and-heat special case: no reaction. Existing callers and files are this. */
    public ThermalProcess(List<Ingredient> inputs, Tu minTemperature, Tu optimalTemperature, Tu maxTemperature,
                          float requiredTpu, TuRate maxRateTuPerTick, ItemStack result, Tu spoilTemperature,
                          ItemStack spoiled, FluidStack resultFluid, boolean requireCooling) {
        this(inputs, minTemperature, optimalTemperature, maxTemperature, requiredTpu, maxRateTuPerTick, result,
                spoilTemperature, spoiled, resultFluid, requireCooling, Optional.empty(), false, Optional.empty(), Special.NONE);
    }

    /**
     * A fluid quantity in a row: a fluid id (or, written {@code "#ns:path"} in a row, a fluid tag) and millibuckets. A tag input takes any
     * fluid in the tag, so a chemistry that is the same for every strong acid names {@code feedback:strong_acid} and not one acid.
     */
    public record Amount(ResourceLocation fluid, int mb, boolean tag, IonLedger ions, String ester) {
        public Amount(ResourceLocation fluid, int mb) {
            this(fluid, mb, false, IonLedger.EMPTY, "");
        }

        public Amount(ResourceLocation fluid, int mb, boolean tag) {
            this(fluid, mb, tag, IonLedger.EMPTY, "");
        }

        public Amount(ResourceLocation fluid, int mb, boolean tag, IonLedger ions) {
            this(fluid, mb, tag, ions, "");
        }

        /** The ester of an acid and an alcohol: {@code feedback:ester} carrying the pair, named from both. */
        public static Amount ester(int mb, ResourceLocation acid, ResourceLocation alcohol) {
            return new Amount(ResourceLocation.fromNamespaceAndPath("feedback", "ester"), mb, false, IonLedger.EMPTY, acid + "|" + alcohol);
        }

        /** A made solution: {@code mb} of {@code feedback:solution} whose ledger is per {@link IonMixing#PER_MB} mB. */
        public static Amount solution(int mb, IonLedger ions) {
            return new Amount(IonMixing.SOLUTION, mb, false, ions);
        }

        public static final Codec<Amount> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("fluid").forGetter(a -> a.tag ? "#" + a.fluid : a.fluid.toString()),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("mb").forGetter(Amount::mb),
                IonLedger.CODEC.optionalFieldOf("ions", IonLedger.EMPTY).forGetter(Amount::ions),
                Codec.STRING.optionalFieldOf("ester", "").forGetter(Amount::ester)
        ).apply(i, (name, mb, ions, ester) -> name.startsWith("#") ? new Amount(ResourceLocation.parse(name.substring(1)), mb, true, ions, ester)
                : new Amount(ResourceLocation.parse(name), mb, false, ions, ester)));

        /** The stack this amount makes: a solution carries its ledger. */
        public FluidStack stack() {
            FluidStack out = new FluidStack(net.minecraft.core.registries.BuiltInRegistries.FLUID.get(fluid), mb);
            if (!ions.isEmpty())
                out.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.SOLUTION.get(), ions);
            if (!ester.isEmpty())
                out.set(io.github.soundgoodizerfan.feedback.registry.FDataComponents.ESTER.get(), ester);
            return out;
        }

        /** Whether the fluid registered as {@code id} satisfies this input. */
        public boolean matches(ResourceLocation id) {
            if (!tag)
                return fluid.equals(id);
            return net.minecraft.core.registries.BuiltInRegistries.FLUID.get(id).builtInRegistryHolder().is(TagKey.create(Registries.FLUID, fluid));
        }

        /** Every fluid that satisfies this input (one, or the tag's members), for a recipe screen. */
        public List<net.minecraft.world.level.material.Fluid> fluids() {
            if (!tag)
                return List.of(net.minecraft.core.registries.BuiltInRegistries.FLUID.get(fluid));
            return java.util.stream.StreamSupport.stream(net.minecraft.core.registries.BuiltInRegistries.FLUID.getTagOrEmpty(TagKey.create(Registries.FLUID, fluid)).spliterator(), false)
                    .map(net.minecraft.core.Holder::value).toList();
        }
    }

    /**
     * What makes a thermal process a reaction (spec 7.3).
     *
     * @param fluidInputs   consumed whole per batch, failed batches included.
     * @param fluidOutputs  made per batch.
     * @param minPu         below this a gas-phase reaction does nothing (a physical impossibility).
     * @param optimalPu     the pressure the process is fastest at; absent means pressure does not matter.
     * @param catalyst      an item tag a bed must be made of; absent means uncatalysed.
     * @param activityFloor bed activity below which the bed does nothing; rate scales with activity above it.
     * @param overTu        what a batch makes instead when held over {@code max_temperature} (coke, char).
     * @param heat          Work per batch, positive for exothermic, only read if present.
     * @param medium        a fluid that must be in an input tank and is not consumed (a solvent, an acid catalyst).
     * @param light         the least light level at the vessel (ultraviolet for a halogenation).
     * @param byproducts    further items a finished batch leaves beside {@code result}, each with the chance it appears (a leach's slimes, a roast's sulfur).
     */
    public record Byproduct(ItemStack stack, float chance) {
        public static final Codec<Byproduct> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.CODEC.fieldOf("item").forGetter(Byproduct::stack),
                Codec.floatRange(0f, 1f).optionalFieldOf("chance", 1f).forGetter(Byproduct::chance)
        ).apply(i, Byproduct::new));
    }

    public record Reaction(List<Amount> fluidInputs, List<Amount> fluidOutputs, Optional<Pu> minPu,
                           Optional<Pu> optimalPu, Optional<TagKey<Item>> catalyst, float activityFloor,
                           List<Amount> overTu, Optional<Float> heat, List<Byproduct> byproducts, float bedWear,
                           Optional<Amount> medium, int light) {
        /** A row with neither a medium nor a light condition. */
        public Reaction(List<Amount> fluidInputs, List<Amount> fluidOutputs, Optional<Pu> minPu, Optional<Pu> optimalPu, Optional<TagKey<Item>> catalyst,
                        float activityFloor, List<Amount> overTu, Optional<Float> heat, List<Byproduct> byproducts, float bedWear) {
            this(fluidInputs, fluidOutputs, minPu, optimalPu, catalyst, activityFloor, overTu, heat, byproducts, bedWear, Optional.empty(), 0);
        }

        public static final Codec<Reaction> CODEC = RecordCodecBuilder.create(i -> i.group(
                Amount.CODEC.listOf().optionalFieldOf("fluid_inputs", List.of()).forGetter(Reaction::fluidInputs),
                Amount.CODEC.listOf().optionalFieldOf("fluid_outputs", List.of()).forGetter(Reaction::fluidOutputs),
                Units.codec(Pu::new).optionalFieldOf("min_pu").forGetter(Reaction::minPu),
                Units.codec(Pu::new).optionalFieldOf("optimal_pu").forGetter(Reaction::optimalPu),
                TagKey.codec(Registries.ITEM).optionalFieldOf("catalyst").forGetter(Reaction::catalyst),
                Codec.FLOAT.optionalFieldOf("activity_floor", 0f).forGetter(Reaction::activityFloor),
                Amount.CODEC.listOf().optionalFieldOf("over_tu", List.of()).forGetter(Reaction::overTu),
                Codec.FLOAT.optionalFieldOf("heat").forGetter(Reaction::heat),
                Byproduct.CODEC.listOf().optionalFieldOf("byproducts", List.of()).forGetter(Reaction::byproducts),
                // Activity the bed loses for every batch, whatever the feed: a bed that works wears (a seed, not a cracking catalyst).
                Codec.FLOAT.optionalFieldOf("bed_wear", 0f).forGetter(Reaction::bedWear),
                // Conditions the vessel supplies (spec axes): a fluid that must stand in a tank and is not used up (the solvent, an acid catalyst), and the least light at the vessel.
                Amount.CODEC.optionalFieldOf("medium").forGetter(Reaction::medium),
                Codec.intRange(0, 15).optionalFieldOf("light", 0).forGetter(Reaction::light)
        ).apply(i, Reaction::new));
    }

    public static final Codec<ThermalProcess> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Ingredient.CODEC.listOf().fieldOf("inputs").forGetter(ThermalProcess::inputs),
            Units.codec(Tu::new).fieldOf("min_temperature").forGetter(ThermalProcess::minTemperature),
            Units.codec(Tu::new).fieldOf("optimal_temperature").forGetter(ThermalProcess::optimalTemperature),
            // Open by default -- a melt has a floor and nothing else, the same open-ended shape
            // the pooled vanilla-fallback cards already draw as "800+ Tu" (see
            // ThermalProcessCategory). An ordinary band-and-hold process still states both ends.
            Units.codec(Tu::new).optionalFieldOf("max_temperature", new Tu(Float.MAX_VALUE)).forGetter(ThermalProcess::maxTemperature),
            Codec.FLOAT.fieldOf("required_tpu").forGetter(ThermalProcess::requiredTpu),
            Units.codec(TuRate::new).optionalFieldOf("max_rate", new TuRate(Float.MAX_VALUE)).forGetter(ThermalProcess::maxRateTuPerTick),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("result", ItemStack.EMPTY).forGetter(ThermalProcess::result),
            Units.codec(Tu::new).optionalFieldOf("spoil_temperature", new Tu(Float.MAX_VALUE)).forGetter(ThermalProcess::spoilTemperature),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("spoiled", ItemStack.EMPTY).forGetter(ThermalProcess::spoiled),
            FluidStack.OPTIONAL_CODEC.optionalFieldOf("result_fluid", FluidStack.EMPTY).forGetter(ThermalProcess::resultFluid),
            Codec.BOOL.optionalFieldOf("require_cooling", false).forGetter(ThermalProcess::requireCooling),
            Reaction.CODEC.optionalFieldOf("reaction").forGetter(ThermalProcess::reaction),
            Codec.BOOL.optionalFieldOf("airless", false).forGetter(ThermalProcess::airless),
            Amount.CODEC.optionalFieldOf("atmosphere").forGetter(ThermalProcess::atmosphere),
            Special.MAP_CODEC.forGetter(ThermalProcess::special)
    ).apply(instance, ThermalProcess::new));

    /**
     * For printing on the client. Philosophy 10: a requirement is published data and costs nothing.
     * <p>
     * Written out rather than composed, because {@code StreamCodec.composite} stops at six fields
     * and this record has eleven. Splitting the record to fit a helper would be letting the wire
     * format dictate the design.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, ThermalProcess> STREAM_CODEC =
            new StreamCodec<>() {

                private static final StreamCodec<RegistryFriendlyByteBuf, List<Ingredient>> INPUTS =
                        Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list());

                @Override
                public ThermalProcess decode(RegistryFriendlyByteBuf buffer) {
                    return new ThermalProcess(
                            INPUTS.decode(buffer),
                            new Tu(buffer.readFloat()),
                            new Tu(buffer.readFloat()),
                            new Tu(buffer.readFloat()),
                            buffer.readFloat(),
                            new TuRate(buffer.readFloat()),
                            ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                            new Tu(buffer.readFloat()),
                            ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                            FluidStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                            buffer.readBoolean(),
                            ByteBufCodecs.optional(ByteBufCodecs.fromCodecWithRegistries(Reaction.CODEC)).decode(buffer),
                            buffer.readBoolean(),
                            ByteBufCodecs.optional(ByteBufCodecs.fromCodecWithRegistries(Amount.CODEC)).decode(buffer),
                            ByteBufCodecs.fromCodecWithRegistries(Special.MAP_CODEC.codec()).decode(buffer));
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buffer, ThermalProcess process) {
                    INPUTS.encode(buffer, process.inputs());
                    buffer.writeFloat(process.minTemperature().value());
                    buffer.writeFloat(process.optimalTemperature().value());
                    buffer.writeFloat(process.maxTemperature().value());
                    buffer.writeFloat(process.requiredTpu());
                    buffer.writeFloat(process.maxRateTuPerTick().tuPerTick());
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, process.result());
                    buffer.writeFloat(process.spoilTemperature().value());
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, process.spoiled());
                    FluidStack.OPTIONAL_STREAM_CODEC.encode(buffer, process.resultFluid());
                    buffer.writeBoolean(process.requireCooling());
                    ByteBufCodecs.optional(ByteBufCodecs.fromCodecWithRegistries(Reaction.CODEC)).encode(buffer, process.reaction());
                    buffer.writeBoolean(process.airless());
                    ByteBufCodecs.optional(ByteBufCodecs.fromCodecWithRegistries(Amount.CODEC)).encode(buffer, process.atmosphere());
                    ByteBufCodecs.fromCodecWithRegistries(Special.MAP_CODEC.codec()).encode(buffer, process.special().withAgnostic(process.agnostic()));
                }
            };

    /** Pieces of the single input one result takes; one for nearly every row. */
    public int takes() {
        return special.takes();
    }

    public boolean inBand(Tu tu) {
        return tu.value() >= minTemperature.value() && tu.value() <= maxTemperature.value();
    }

    public boolean spoilsAt(Tu tu) {
        return tu.value() > spoilTemperature.value();
    }

    /**
     * How fast TPu accumulates at {@code tu}, as a fraction of the rate at {@link
     * #optimalTemperature} -- 0 outside the band, ramping up to 1.0 at the optimum and back down
     * to 0 at the far edge. Philosophy 10's "quality should fall off gracefully, not switch off":
     * a triangular shape, kept to three
     * points (min/optimal/max) rather than an illustrative six -- the exact curve is
     * a tuning decision, and three points is the minimum that has a peak at all.
     */
    public static float suitability(float tu, float min, float optimal, float max) {
        if (tu <= min || tu >= max)
            return 0f;
        return tu <= optimal ? (tu - min) / (optimal - min) : (max - tu) / (max - optimal);
    }

    public float suitability(Tu tu) {
        return suitability(tu.value(), minTemperature.value(), optimalTemperature.value(), maxTemperature.value());
    }

    /**
     * {@code requiredTpu} for a process the JEI plugin synthesises from a pooled vanilla/modded
     * cooking recipe rather than loading from a file -- see {@code FeedbackJeiPlugin.pooled}.
     * Neither food's plain-tick baseline nor metal's is "stay in this band for N ticks" once
     * either is scaled by a live suitability curve the display can't animate, so there is no
     * honest single number to put here and the card knows to leave the row off instead of
     * printing one that was never true.
     */
    public static final float NO_HOLD = -1f;

    /**
     * Whether the row is form-agnostic: it takes a {@code feedback:material} ingredient with a forms list (or a material), so any form of
     * it satisfies the row and the form held sets the hold ({@link #requiredFor}). On the client the flag arrives with the row, since
     * ingredients are sent as plain stacks.
     */
    public boolean agnostic() {
        return special.agnostic() || inputs.stream().anyMatch(i -> i.getCustomIngredient() instanceof MaterialIngredient m && m.agnostic());
    }

    /**
     * The hold this row needs for what is actually held: the authored {@link #requiredTpu} (the reference form, grain 1) times
     * {@code clamp(grain^k, FORM_HOLD_FLOOR, 1)}, where {@code grain} is the coarsest form among the contents that satisfy a form-agnostic
     * input (the bottleneck sets the rate; fluids and other inputs are ignored). A row that is not form-agnostic, or a melt of hold 0,
     * is unchanged.
     */
    public float requiredFor(List<ItemStack> contents) {
        if (requiredTpu <= 0f || !agnostic())
            return requiredTpu;
        int[] used = ThermalProcessTable.match(inputs, contents);
        if (used == null)
            return requiredTpu;
        float grain = -1f;
        for (int i = 0; i < used.length; i++)
            if (inputs.get(i).getCustomIngredient() instanceof MaterialIngredient m && m.agnostic())
                grain = Math.max(grain, FormType.grainOf(contents.get(used[i])));
        return grain < 0f ? requiredTpu : requiredAt(grain);
    }

    /** The hold for a reacting form of the given grain (what the recipe browser shows for the form on display). */
    public float requiredAt(float grain) {
        return requiredTpu * FormType.holdFactor(grain);
    }

    public boolean hasHold() {
        return requiredTpu >= 0f;
    }

    public boolean isReaction() {
        return reaction.isPresent();
    }

    /** Whether this entry is a melt -- its output is a fluid rather than an item. */
    public boolean hasFluidResult() {
        return !resultFluid.isEmpty();
    }
}

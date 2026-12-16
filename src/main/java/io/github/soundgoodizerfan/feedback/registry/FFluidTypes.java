// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.Feedback;

import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * One {@link FluidType} per moltenable metal, plus {@link #STEAM}.
 *
 * <h2>Why a type per metal rather than one shared type</h2>
 * Tint is a property of the {@link FluidType}, not of the {@link net.minecraft.world.level.material.Fluid}
 * instance -- {@code IClientFluidTypeExtensions} is registered per type (see
 * {@link io.github.soundgoodizerfan.feedback.client.FClientFluids}) -- so molten copper reading
 * orange and molten iron reading white-hot costs one type each. There is nothing else to say
 * about any of these that is not already said once in {@link FFluids}, so this class is a plain
 * list rather than a table -- unlike {@code Material} or {@code ThermalProcess}, a fluid's identity
 * has to be code (registration happens at class load), so there is no datapack version of this
 * one to keep parallel.
 */
public final class FFluidTypes {

    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, Feedback.MOD_ID);

    /** The declared phase of each of our fluids, by name: filled as they are declared (class load), so buckets and tags can ask before the types are bound. */
    private static final java.util.Map<String, FluidPhase> PHASES = new java.util.HashMap<>();

    public static final DeferredHolder<FluidType, FluidType> MOLTEN_WROUGHT_IRON = moltenType("molten_wrought_iron");
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_CAST_IRON = moltenType("molten_cast_iron");
    /** Copper's alloys -- see {@code data/feedback/mixture/}. Each is its own real fluid, not a
     * tint of copper's, the same one-type-per-metal rule the pure metals already use. */
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_BRONZE = moltenType("molten_bronze");
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_BRASS = moltenType("molten_brass");
    /** Tin's solders -- basic electronics phase 3, see {@code data/feedback/mixture/solder_*.json}. */
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_SOLDER_LEADED = moltenType("molten_solder_leaded");
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_SOLDER_FREE = moltenType("molten_solder_free");

    /** Glass melts and casts exactly like a metal -- see {@code FItems#GLASS_INGOT}. */
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_GLASS = moltenType("molten_glass");

    public static final DeferredHolder<FluidType, FluidType> MOLTEN_CAST_NETHERITE = moltenType("molten_cast_netherite");
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_SLAG = moltenType("molten_slag");

    /** Nether quartz's own melt -- see {@code FItems#QUARTZ_GLASS_INGOT}. No graphite fluid
     * type: graphitization never passes through a liquid phase, see {@code FItems#GRAPHITE}. */
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_QUARTZ_GLASS = moltenType("molten_quartz_glass");

    /**
     * The vehicle, not a fourth thermal state -- see {@code FTuning}'s {@code --- the boiler ---}
     * section. A gas rather than a liquid: negative density is the vanilla/Forge convention for
     * "rises, and machines reason about it as a gas," which nothing here reads today but is free
     * to record correctly now rather than retrofit later.
     */
    public static final DeferredHolder<FluidType, FluidType> STEAM = steam();

    private static DeferredHolder<FluidType, FluidType> steam() {
        PHASES.put("steam", FluidPhase.GAS);
        return FLUID_TYPES.register("steam",
            () -> new BucketedFluidType(FluidType.Properties.create()
                    .descriptionId("fluid.feedback.steam")
                    .lightLevel(0)
                    .density(-10)
                    .viscosity(200)
                    .temperature(400)
                    .canConvertToSource(false)
                    .canSwim(false)
                    .canDrown(false)
                    .canExtinguish(false)
                    .canHydrate(false)
                    .supportsBoating(false)));
    }

    /** Petroleum and its cuts (petrochemistry spec 4.1): plain fluids, never placed; the grade and temperature ride on the stack. */
    public static final DeferredHolder<FluidType, FluidType> CRUDE_OIL = petroType("crude_oil", FluidPhase.LIQUID, 850, 3000, 300);
    public static final DeferredHolder<FluidType, FluidType> HEAVY_OIL = petroType("heavy_oil", FluidPhase.LIQUID, 850, 3000, 300);
    public static final DeferredHolder<FluidType, FluidType> NAPHTHA = petroType("naphtha", FluidPhase.LIQUID, 850, 3000, 300);
    public static final DeferredHolder<FluidType, FluidType> KEROSENE = petroType("kerosene", FluidPhase.LIQUID, 850, 3000, 300);
    public static final DeferredHolder<FluidType, FluidType> DIESEL = petroType("diesel", FluidPhase.LIQUID, 850, 3000, 300);
    public static final DeferredHolder<FluidType, FluidType> NAPHTHA_VAPOUR = petroType("naphtha_vapour", FluidPhase.GAS, -3, 100, 400);
    public static final DeferredHolder<FluidType, FluidType> KEROSENE_VAPOUR = petroType("kerosene_vapour", FluidPhase.GAS, -3, 100, 400);
    public static final DeferredHolder<FluidType, FluidType> DIESEL_VAPOUR = petroType("diesel_vapour", FluidPhase.GAS, -3, 100, 400);

    public static final DeferredHolder<FluidType, FluidType> SOUL_OIL = petroType("soul_oil", FluidPhase.LIQUID, 900, 4000, 300);
    public static final DeferredHolder<FluidType, FluidType> ECHO_CRUDE = petroType("echo_crude", FluidPhase.LIQUID, 970, 6000, 300);
    public static final DeferredHolder<FluidType, FluidType> POLYETHYLENE_MELT = petroType("polyethylene_melt", FluidPhase.MELT, 900, 4000, 300);
    public static final DeferredHolder<FluidType, FluidType> SOUL_RESIN_MELT = petroType("soul_resin_melt", FluidPhase.MELT, 900, 4000, 300);
    public static final DeferredHolder<FluidType, FluidType> ETHYLENE = petroType("ethylene", FluidPhase.GAS, -2, 100, 300);
    /** The polyester chain: p-xylene, its oxidised acid (a slurry), ethylene oxide, glycol, the melt, and the acetaldehyde a hot melt gives off. */
    public static final DeferredHolder<FluidType, FluidType> XYLENE = petroType("xylene", FluidPhase.LIQUID, 860, 650, 300);
    public static final DeferredHolder<FluidType, FluidType> TEREPHTHALIC_ACID = petroType("terephthalic_acid", FluidPhase.LIQUID, 1300, 5000, 300);
    public static final DeferredHolder<FluidType, FluidType> ETHYLENE_OXIDE = petroType("ethylene_oxide", FluidPhase.GAS, -2, 100, 300);
    public static final DeferredHolder<FluidType, FluidType> ETHYLENE_GLYCOL = petroType("ethylene_glycol", FluidPhase.LIQUID, 1110, 16000, 300);
    public static final DeferredHolder<FluidType, FluidType> POLYESTER_MELT = petroType("polyester_melt", FluidPhase.MELT, 1200, 4000, 300);
    public static final DeferredHolder<FluidType, FluidType> ACETALDEHYDE = petroType("acetaldehyde", FluidPhase.GAS, -2, 100, 300);
    /** The solvents: ethanol (fermented from sugar) and acetone (fermented from grain starch). */
    public static final DeferredHolder<FluidType, FluidType> ETHANOL = petroType("ethanol", FluidPhase.LIQUID, 789, 1200, 300);
    public static final DeferredHolder<FluidType, FluidType> ACETONE = petroType("acetone", FluidPhase.LIQUID, 784, 310, 300);
    /** The dynamite chain: glycerol (alkaline fermentation of sugar; its real 1412 mPa s is compressed to 30000 here, as the polyester melt's is) and the nitroglycerin it is nitrated to. */
    public static final DeferredHolder<FluidType, FluidType> GLYCEROL = petroType("glycerol", FluidPhase.LIQUID, 1261, 30000, 300);
    public static final DeferredHolder<FluidType, FluidType> NITROGLYCERIN = petroType("nitroglycerin", FluidPhase.LIQUID, 1600, 36000, 300);
    public static final DeferredHolder<FluidType, FluidType> WISP_GAS = petroType("wisp_gas", FluidPhase.GAS, -2, 100, 300);
    public static final DeferredHolder<FluidType, FluidType> AIR = petroType("air", FluidPhase.GAS, -1, 20, 300);
    public static final DeferredHolder<FluidType, FluidType> OXYGEN = petroType("oxygen", FluidPhase.GAS, -1, 20, 300);
    public static final DeferredHolder<FluidType, FluidType> HYDROGEN = petroType("hydrogen", FluidPhase.GAS, -4, 10, 300);

    /** Chemistry: acids, bases, brine, the chlorine and nitrogen gases, and the aluminium smelter's bath. Negative density rises. */
    public static final DeferredHolder<FluidType, FluidType> BRINE = petroType("brine", FluidPhase.LIQUID, 1200, 1000, 300);
    public static final DeferredHolder<FluidType, FluidType> LYE = petroType("lye", FluidPhase.LIQUID, 1430, 2000, 300);
    /** The lithium cell's electrolyte: a lithium salt dissolved in an organic carbonate. */
    public static final DeferredHolder<FluidType, FluidType> BATTERY_CARBONATE = petroType("battery_carbonate", FluidPhase.LIQUID, 1280, 3000, 300);
    /** The nitrating acid of the explosives chain: strong, corrosive and an oxidiser. */
    public static final DeferredHolder<FluidType, FluidType> NITRIC_ACID = petroType("nitric_acid", FluidPhase.LIQUID, 1510, 1100, 300);
    /** Creeper oil: the creeper charge drawn into naphtha, a dense oxygen-rich blast oil. */
    public static final DeferredHolder<FluidType, FluidType> CREEPER_OIL = petroType("creeper_oil", FluidPhase.LIQUID, 1050, 2200, 300);
    public static final DeferredHolder<FluidType, FluidType> HYDROCHLORIC_ACID = petroType("hydrochloric_acid", FluidPhase.LIQUID, 1180, 1500, 300);
    public static final DeferredHolder<FluidType, FluidType> METHANE = petroType("methane", FluidPhase.GAS, -3, 100, 300);
    public static final DeferredHolder<FluidType, FluidType> CHLOROFORM = petroType("chloroform", FluidPhase.LIQUID, 1480, 600, 300);
    public static final DeferredHolder<FluidType, FluidType> CHLORODIFLUOROMETHANE = petroType("chlorodifluoromethane", FluidPhase.GAS, -2, 100, 300);
    public static final DeferredHolder<FluidType, FluidType> HYDROFLUORIC_ACID = petroType("hydrofluoric_acid", FluidPhase.LIQUID, 1150, 1500, 300);
    public static final DeferredHolder<FluidType, FluidType> TETRAFLUOROETHYLENE = petroType("tetrafluoroethylene", FluidPhase.GAS, -2, 100, 300);
    public static final DeferredHolder<FluidType, FluidType> SULFURIC_ACID = petroType("sulfuric_acid", FluidPhase.LIQUID, 1830, 2500, 300);
    public static final DeferredHolder<FluidType, FluidType> HYPOCHLORITE = petroType("hypochlorite", FluidPhase.LIQUID, 1100, 1000, 300);
    public static final DeferredHolder<FluidType, FluidType> CHLORINE = petroType("chlorine", FluidPhase.GAS, 3, 13, 300);
    public static final DeferredHolder<FluidType, FluidType> SULFUR_DIOXIDE = petroType("sulfur_dioxide", FluidPhase.GAS, 3, 13, 300);
    public static final DeferredHolder<FluidType, FluidType> AMMONIA = petroType("ammonia", FluidPhase.GAS, -1, 10, 300);
    /** A heavy, volatile, toxic gas (osmium tetroxide boils at 130 Tu): sinks, so it is positive like chlorine. */
    public static final DeferredHolder<FluidType, FluidType> OSMIUM_TETROXIDE = petroType("osmium_tetroxide", FluidPhase.GAS, 4, 20, 300);
    public static final DeferredHolder<FluidType, FluidType> NITROGEN = petroType("nitrogen", FluidPhase.GAS, -1, 20, 300);
    /** The air gases of the cryogenic route: argon (a gas) and the two cold liquids, liquid air and oxygen-rich liquid. */
    public static final DeferredHolder<FluidType, FluidType> ARGON = petroType("argon", FluidPhase.GAS, -1, 20, 300);
    /** The lightest noble gas: lift gas that never burns. */
    public static final DeferredHolder<FluidType, FluidType> HELIUM = petroType("helium", FluidPhase.GAS, -4, 10, 300);
    public static final DeferredHolder<FluidType, FluidType> LIQUID_AIR = petroType("liquid_air", FluidPhase.LIQUID, 870, 200, 80);
    public static final DeferredHolder<FluidType, FluidType> LIQUID_OXYGEN = petroType("liquid_oxygen", FluidPhase.LIQUID, 1140, 200, 90);
    /** The Nether arc: mixed magma melt (denser than any metal slag, hot) and wisp gas liquefied. */
    public static final DeferredHolder<FluidType, FluidType> MAGMA_MELT = petroType("magma_melt", FluidPhase.MELT, 2800, 8000, 1900);
    public static final DeferredHolder<FluidType, FluidType> MAGMA_MELT_RICH = petroType("magma_melt_rich", FluidPhase.MELT, 2900, 8000, 1950);
    public static final DeferredHolder<FluidType, FluidType> LIQUID_WISP_GAS = petroType("liquid_wisp_gas", FluidPhase.LIQUID, 600, 200, 90);
    public static final DeferredHolder<FluidType, FluidType> CRYOLITE_BATH = petroType("cryolite_bath", FluidPhase.MELT, 2100, 6000, 1500);

    /** Refined chorus alkaloid in solution; what an Ender Port pays in (tag {@code feedback:teleportant}). */
    public static final DeferredHolder<FluidType, FluidType> TELEPORTANT = petroType("teleportant", FluidPhase.LIQUID, 1050, 800, 300);

    /** A brewed potion in a tank (see {@code PotionFluids}): water's weight and thickness, room temperature; its tint rides on the stack. */
    public static final DeferredHolder<FluidType, FluidType> POTION = petroType("potion", FluidPhase.LIQUID, 1000, 1000, 293);

    /** The unstable spatial solvent boiled off a column's cut: a vapour, rises. */
    public static final DeferredHolder<FluidType, FluidType> UNSTABLE_SOLVENT_VAPOUR = petroType("unstable_solvent_vapour", FluidPhase.GAS, -3, 100, 400);

    /** The phase {@code name} was declared with (flowing variants are asked by their source's name). */
    public static FluidPhase phase(String name) {
        return PHASES.getOrDefault(name, FluidPhase.LIQUID);
    }

    /** A fluid of ours: its {@code phase} is declared here, apart from its density (a heavy gas has a positive one and still pressurises a pipe). */
    private static DeferredHolder<FluidType, FluidType> petroType(String name, FluidPhase phase, int density, int viscosity, int temperature) {
        PHASES.put(name, phase);
        return FLUID_TYPES.register(name, () -> new BucketedFluidType(FluidType.Properties.create()
                .descriptionId("fluid.feedback." + name)
                .density(density)
                .viscosity(viscosity)
                .temperature(temperature)
                .canConvertToSource(false)
                .canSwim(false)
                .canDrown(false)
                .canExtinguish(false)
                .canHydrate(false)
                .supportsBoating(false)));
    }

    private static DeferredHolder<FluidType, FluidType> moltenType(String name) {
        PHASES.put(name, FluidPhase.MELT);
        return FLUID_TYPES.register(name, () -> new BucketedFluidType(FluidType.Properties.create()
                .descriptionId("fluid.feedback." + name)
                .lightLevel(15)
                .density(7000)
                .viscosity(6000)
                .temperature(1300)
                .canConvertToSource(false)
                .canSwim(false)
                .canDrown(false)
                .canExtinguish(false)
                .canHydrate(false)
                .supportsBoating(false)));
    }

    private FFluidTypes() {
    }

    public static void register(net.neoforged.bus.api.IEventBus modBus) {
        FLUID_TYPES.register(modBus);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

import java.util.List;

/**
 * One fluid of ours, declared once: its name, how it behaves ({@link FluidPhase}) and the figures of its {@link net.neoforged.neoforge.fluids.FluidType}.
 * {@link #ALL} is the one list; {@link FFluidTypes} registers a type for each entry and {@link FFluids} a source and flowing pair, each by looping it.
 * Everything else asks by name ({@code FFluids.source("chlorine")}). A fluid's identity has to be code (registration happens at class load), so
 * this is a list and not a datapack table.
 *
 * <p>{@code MOLTEN} is a placed melt (it has a world block, see {@link FMoltenBlocks}) at the melt figures; {@code STEAM} the boiler-to-engine vehicle;
 * {@code PLAIN} any other fluid, never placed, whose grade and temperature ride on the stack. Density is negative for what rises, but the phase is
 * declared, not read from that sign: a heavy gas (chlorine) has a positive density and still pressurises a pipe.
 */
public record FluidDef(String name, Kind kind, FluidPhase phase, int density, int viscosity, int temperature) {

    public enum Kind {
        MOLTEN, STEAM, PLAIN
    }

    private static FluidDef molten(String name) {
        return new FluidDef(name, Kind.MOLTEN, FluidPhase.MELT, 7000, 6000, 1300);
    }

    private static FluidDef steam() {
        return new FluidDef("steam", Kind.STEAM, FluidPhase.GAS, -10, 200, 400);
    }

    private static FluidDef plain(String name, FluidPhase phase, int density, int viscosity, int temperature) {
        return new FluidDef(name, Kind.PLAIN, phase, density, viscosity, temperature);
    }

    /** Every fluid of ours, in registration order. */
    public static final List<FluidDef> ALL = List.of(
        molten("molten_wrought_iron"),
        molten("molten_cast_iron"),
        molten("molten_bronze"),
        molten("molten_brass"),
        molten("molten_solder_leaded"),
        molten("molten_solder_free"),
        molten("molten_glass"),
        molten("molten_cast_netherite"),
        molten("molten_slag"),
        molten("molten_quartz_glass"),
        steam(),
        plain("crude_oil", FluidPhase.LIQUID, 850, 3000, 300),
        plain("heavy_oil", FluidPhase.LIQUID, 850, 3000, 300),
        plain("naphtha", FluidPhase.LIQUID, 850, 3000, 300),
        plain("kerosene", FluidPhase.LIQUID, 850, 3000, 300),
        plain("diesel", FluidPhase.LIQUID, 850, 3000, 300),
        plain("naphtha_vapour", FluidPhase.GAS, -3, 100, 400),
        plain("kerosene_vapour", FluidPhase.GAS, -3, 100, 400),
        plain("diesel_vapour", FluidPhase.GAS, -3, 100, 400),
        plain("soul_oil", FluidPhase.LIQUID, 900, 4000, 300),
        plain("echo_crude", FluidPhase.LIQUID, 970, 6000, 300),
        plain("polyethylene_melt", FluidPhase.MELT, 900, 4000, 300),
        plain("soul_resin_melt", FluidPhase.MELT, 900, 4000, 300),
        plain("ethylene", FluidPhase.GAS, -2, 100, 300),
        plain("propylene", FluidPhase.GAS, -2, 100, 300),
        plain("butadiene", FluidPhase.GAS, 2, 100, 300),
        plain("vinyl_chloride", FluidPhase.GAS, 2, 100, 300),
        plain("polypropylene_melt", FluidPhase.MELT, 900, 4000, 300),
        plain("pvc_melt", FluidPhase.MELT, 1260, 4000, 300),
        plain("synthetic_rubber_melt", FluidPhase.MELT, 990, 4000, 300),
        plain("bitumen_melt", FluidPhase.MELT, 950, 6000, 300),
        plain("xylene", FluidPhase.LIQUID, 860, 650, 300),
        plain("terephthalic_acid", FluidPhase.LIQUID, 1300, 5000, 300),
        plain("ethylene_oxide", FluidPhase.GAS, -2, 100, 300),
        plain("ethylene_glycol", FluidPhase.LIQUID, 1110, 16000, 300),
        plain("polyester_melt", FluidPhase.MELT, 1200, 4000, 300),
        plain("acetaldehyde", FluidPhase.GAS, -2, 100, 300),
        plain("ethanol", FluidPhase.LIQUID, 789, 1200, 300),
        plain("acetic_acid", FluidPhase.LIQUID, 1049, 1200, 300),
        plain("stearic_acid", FluidPhase.LIQUID, 940, 3000, 300),
        plain("ester", FluidPhase.LIQUID, 900, 600, 300),
        plain("acetone", FluidPhase.LIQUID, 784, 310, 300),
        plain("glycerol", FluidPhase.LIQUID, 1261, 30000, 300),
        plain("nitroglycerin", FluidPhase.LIQUID, 1600, 36000, 300),
        plain("wisp_gas", FluidPhase.GAS, -2, 100, 300),
        plain("air", FluidPhase.GAS, -1, 20, 300),
        plain("oxygen", FluidPhase.GAS, -1, 20, 300),
        plain("hydrogen", FluidPhase.GAS, -4, 10, 300),
        plain("brine", FluidPhase.LIQUID, 1200, 1000, 300),
        plain("lye", FluidPhase.LIQUID, 1430, 2000, 300),
        plain("battery_carbonate", FluidPhase.LIQUID, 1280, 3000, 300),
        plain("nitric_acid", FluidPhase.LIQUID, 1510, 1100, 300),
        plain("creeper_oil", FluidPhase.LIQUID, 1050, 2200, 300),
        plain("soybean_oil", FluidPhase.LIQUID, 920, 30000, 300),
        plain("hydrochloric_acid", FluidPhase.LIQUID, 1180, 1500, 300),
        plain("methane", FluidPhase.GAS, -3, 100, 300),
        plain("chloroform", FluidPhase.LIQUID, 1480, 600, 300),
        plain("chlorodifluoromethane", FluidPhase.GAS, -2, 100, 300),
        plain("hydrofluoric_acid", FluidPhase.LIQUID, 1150, 1500, 300),
        plain("tetrafluoroethylene", FluidPhase.GAS, -2, 100, 300),
        plain("sulfuric_acid", FluidPhase.LIQUID, 1830, 2500, 300),
        plain("hypochlorite", FluidPhase.LIQUID, 1100, 1000, 300),
        plain("chlorine", FluidPhase.GAS, 3, 13, 300),
        plain("sulfur_dioxide", FluidPhase.GAS, 3, 13, 300),
        plain("carbon_monoxide", FluidPhase.GAS, -2, 20, 300),
        plain("hydrogen_sulfide", FluidPhase.GAS, 3, 13, 300),
        plain("ammonia", FluidPhase.GAS, -1, 10, 300),
        plain("osmium_tetroxide", FluidPhase.GAS, 4, 20, 300),
        plain("nitrogen", FluidPhase.GAS, -1, 20, 300),
        plain("argon", FluidPhase.GAS, -1, 20, 300),
        plain("helium", FluidPhase.GAS, -4, 10, 300),
        plain("liquid_air", FluidPhase.LIQUID, 870, 200, 80),
        plain("liquid_oxygen", FluidPhase.LIQUID, 1140, 200, 90),
        plain("magma_melt", FluidPhase.MELT, 2800, 8000, 1900),
        plain("magma_melt_rich", FluidPhase.MELT, 2900, 8000, 1950),
        plain("liquid_wisp_gas", FluidPhase.LIQUID, 600, 200, 90),
        plain("cryolite_bath", FluidPhase.MELT, 2100, 6000, 1500),
        plain("teleportant", FluidPhase.LIQUID, 1050, 800, 300),
        plain("potion", FluidPhase.LIQUID, 1000, 1000, 293),
        plain("unstable_solvent_vapour", FluidPhase.GAS, -3, 100, 400)
    );
}

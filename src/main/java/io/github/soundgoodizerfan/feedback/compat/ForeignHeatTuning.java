// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

/** Figures for other mods' heating implements on Feedback's thermal model. */
public final class ForeignHeatTuning {

    private ForeignHeatTuning() {
    }

    /**
     * Placeholder (invented). A foreign cauldron runs at its own mod's speed over this fire (the campfire those mods ask for), and never faster
     * than {@link #BOIL_RATE_MAX} times it: a creature struck again within half a second takes no second hit, so the Blood Cauldron has no more to give.
     */
    public static final Tu BOIL_REFERENCE_TU = FTuning.FIRE_TU_CAMPFIRE;
    public static final float BOIL_RATE_MAX = 2f;

    /** Placeholder (invented). Air a Thaumaturge Arcane Bellows puts into a fire it faces, each of its two-tick beats. */
    public static final Mb ARCANE_BELLOWS_AIR = new Mb(1f);

    /** Placeholder (invented). Air one whole squeeze of a Botania Manatide Bellows puts into a fire it faces. */
    public static final Mb MANATIDE_BELLOWS_AIR = new Mb(10f);

    /** Placeholder (invented). The heat a Goety Burrowing spell with burning puts on what it digs. */
    public static final Tu BURROW_TU = new Tu(900f);

    /** Placeholder (invented). The heat the Botania Rod of the Molten Core puts on the block it points at. */
    public static final Tu MOLTEN_CORE_TU = new Tu(1100f);

    /** Placeholder (invented). The heat Malum's Rite of Smelting puts on a block. */
    public static final Tu SMELTING_RITE_TU = new Tu(1000f);

    /** Placeholder (invented). The hottest each rank of Occultism smelter spirit works: Foliot, Djinni, Afrit, Marid. */
    public static final Tu FOLIOT_SMELT_TU = new Tu(700f);
    public static final Tu DJINNI_SMELT_TU = new Tu(1100f);
    public static final Tu AFRIT_SMELT_TU = new Tu(1500f);
    public static final Tu MARID_SMELT_TU = new Tu(1900f);

    /** Placeholder (invented). The heat the Artifacts Pickaxe Heater puts on a mined ore's drop. */
    public static final Tu PICKAXE_HEATER_TU = new Tu(900f);

    /** Placeholder (invented). The fire a Thaumaturge Infernal Furnace burns: it runs on vis, not fuel, so its heat is stated and fixed. */
    public static final Tu INFERNAL_FURNACE_TU = new Tu(1400f);

    /**
     * Placeholder (invented). The Thaumaturge essentia smelters (basic, thaumium, void) burn fuel in the furnace: the fire takes the fuel's own
     * flame temperature (a fuel with no material figures burns at {@link #SMELTER_PLAIN_FUEL_TU}), closes on it by {@link #SMELTER_RISE} a tick
     * and cools to the room by {@link #SMELTER_FALL} a tick.
     */
    public static final Tu SMELTER_PLAIN_FUEL_TU = new Tu(650f);
    public static final float SMELTER_RISE = 0.012f;
    public static final float SMELTER_FALL = 0.004f;

    /** Placeholder (invented). Below this a smelter dissolves nothing; at {@link #SMELTER_REFERENCE_TU} it takes the time its own book gives. */
    public static final Tu SMELTER_MIN_TU = new Tu(400f);
    public static final Tu SMELTER_REFERENCE_TU = new Tu(800f);

    /** Placeholder (invented). The temperature a running Legendary Survival Overhaul Heater holds: weak heat. */
    public static final Tu LSO_HEATER_TU = new Tu(200f);

    /** Placeholder (invented). How far below the room a running Legendary Survival Overhaul Cooler holds, in Tu. */
    public static final float LSO_COOLER_DROP_TU = 30f;

    /** Placeholder (invented). Where water freezes: the melting point of the water material, in Tu. Aether freezing recipes freeze water and lava. */
    public static final Tu FREEZES_TU = new Tu(0f);

    /**
     * Placeholder (invented). An Aether Freezer burning icestone chills towards {@link #FREEZER_COLD_TU} by {@link #FREEZER_CHILL} a tick and
     * warms to the room by {@link #FREEZER_WARM} a tick when out; it freezes nothing while warmer than {@link #FREEZES_TU}.
     */
    public static final Tu FREEZER_COLD_TU = new Tu(-30f);
    public static final float FREEZER_CHILL = 0.01f;
    public static final float FREEZER_WARM = 0.004f;

    /** Placeholder (invented). The cold an Aether icestone block holds, always: it freezes the blocks round it only while that is under {@link #FREEZES_TU}. */
    public static final Tu ICESTONE_TU = new Tu(-10f);

    /**
     * Placeholder (invented). An Aether Incubator burning its torch warms towards {@link #INCUBATOR_TU} by {@link #INCUBATOR_RISE} a tick and
     * cools to the room by {@link #INCUBATOR_FALL}; an egg makes no progress under {@link #INCUBATOR_MIN_TU}.
     */
    public static final Tu INCUBATOR_TU = new Tu(38f);
    public static final Tu INCUBATOR_MIN_TU = new Tu(34f);
    public static final float INCUBATOR_RISE = 0.01f;
    public static final float INCUBATOR_FALL = 0.003f;

    /** Placeholder (invented). The heat a Twilight Forest fiery pickaxe puts on what it digs, and the flame of its fire jet (lava thrown up). */
    public static final Tu FIERY_TOOL_TU = new Tu(1100f);

    public static final Tu FIRE_JET_TU = new Tu(1200f);

    /** Placeholder (invented). What each cinder log beside a Twilight Forest cinder furnace adds to its fire, in Tu. */
    public static final float CINDER_LOG_TU = 25f;

    /** Placeholder (invented). A Twilight Forest ice bomb: the cold it chills towards, and the heat (in Work) each of its two bursts draws, shared by what it finds. */
    public static final Tu ICE_BOMB_TU = new Tu(-20f);

    public static final float ICE_BOMB_WORK = 1500f;
}

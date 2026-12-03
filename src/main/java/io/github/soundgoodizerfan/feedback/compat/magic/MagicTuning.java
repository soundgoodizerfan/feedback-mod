// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.magic;

import io.github.soundgoodizerfan.feedback.core.unit.St;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

/** Figures of the spells and foci Feedback gives other mods' magic. All invented. Doses are in Ru x s, against {@code HazardTuning}'s sickness steps. */
public final class MagicTuning {

    private MagicTuning() {
    }

    public static final float DART_RANGE = 14f, BEAM_RANGE = 32f, BOLT_RANGE = 24f, CONE_RANGE = 6f, CONE_COS = 0.8f;
    public static final float AIM_RANGE = 24f;
    /** Dose per spell, at power 1. */
    public static final float DART_DOSE = 8f, SPRAY_DOSE = 14f, LANCE_DOSE = 90f, BOLT_DOSE = 60f, FLASH_DOSE = 120f, FLASH_SELF_DOSE = 25f,
            CLOUD_DOSE = 18f, POOL_DOSE = 10f, BOMB_DOSE = 220f, TRAIL_DOSE = 12f;
    public static final float FLASH_RADIUS = 5f, CLOUD_RADIUS = 3.5f, POOL_RADIUS = 2.5f, BOMB_RADIUS = 7f, TRAIL_RADIUS = 1.3f;
    public static final int CLOUD_TICKS = 200, POOL_TICKS = 100, TRAIL_TICKS = 100, ZONE_STEP = 10;
    /** A radiation dose turned into the sickness a body without a dose gets: ticks per Ru x s. */
    public static final float SICK_TICKS_PER_DOSE = 2f;
    public static final int NEUTRON_SICK_TICKS = 160;
    /** The share of the neutron bolt that goes through armour. */
    public static final float NEUTRON_THROUGH = 0.7f;
    public static final int CHAIN_JUMPS = 4;
    public static final float CHAIN_GROWTH = 1.25f, CHAIN_REACH = 7f;
    public static final float BOMB_BLAST = 3.5f;
    public static final int BOMB_DELAY = 30;
    /** Decay Ward: dose washed out at once, and how long the ward holds. */
    public static final float WARD_PURGE = 250f;
    public static final int WARD_TICKS = 600;
    public static final float HALF_LIFE_CAP_PER_DAMAGE = 4f;
    public static final int HUSK_TICKS = 1200;
    public static final float DASH_BLOCKS = 8f;

    /** The Meltdown pool, and the hand-heat spells: the flame it tries to reach, and the work it has to give a second. */
    public static final Tu MELT_FLAME = new Tu(1600f), KILN_FLAME = new Tu(1200f);
    public static final float MELT_WORK = 220f, KILN_WORK = 400f, QUENCH_WORK = 900f;
    public static final float LOOSE_MASS = 4f, LOOSE_MASS_PER_ITEM = 0.5f;

    /** Radius of the item-gathering, pulling and growth spells. */
    public static final float GATHER_RADIUS = 5f, PULL_RADIUS = 10f, GROW_RADIUS = 3f;
    public static final int GROW_TRIES = 6;
    public static final int SIGHT_RADIUS = 16, ORE_RADIUS = 12, SIGHT_TICKS = 200, SIGHT_MAX = 48;
    public static final float LUSTRATION_DOSE = 400f;
    public static final St SMITH_STRENGTH = new St(6f);
    public static final int RUNG_COUNT = 12, RUNG_TICKS = 600;
    public static final int SIPHON_MB = 1000;
    public static final float BELLOWS_AIR = 400f;
    /** Decay Ward: how many times faster a held dose clears under it. */
    public static final float WARD_CLEARANCE_MULT = 10f;
    /** The spell sickness: a point of damage every this many ticks. */
    public static final int SICK_BEAT = 40;
}

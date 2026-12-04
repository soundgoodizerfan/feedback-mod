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
    /** Decay Ward: dose washed out at once, and how long the ward holds. */
    public static final float WARD_PURGE = 250f;
    public static final int WARD_TICKS = 600;
    public static final float HALF_LIFE_CAP_PER_DAMAGE = 4f;
    /** Ghouls: how long Iron's last, how many Goety keeps, their reach for radiation and what a soaked dose heals. */
    public static final int GHOUL_TICKS = 1200, GHOUL_CAP = 4;
    public static final float GHOUL_AURA_DOSE = 6f, DOSE_PER_HEAL = 20f, MUTATION_DOSE = 1500f;
    /** The super mutant: its slam's reach, damage, spacing and throw, and how long it lies before getting up. */
    public static final float SLAM_RANGE = 12f, SLAM_DAMAGE = 10f, SLAM_LIFT = 0.8f;
    public static final int SLAM_COOLDOWN = 120, SLAM_STEP = 2, DOWNED_TICKS = 200;
    /** Ticks from the mutant's wind-up to its fists meeting the ground, its recovery after, and the least time between its roars at new prey. */
    public static final int SLAM_WINDUP = 16, SLAM_RECOVER = 14, ROAR_COOLDOWN = 400;
    /** The thrown orb and the planted core: ticks of fuse, the orb's speed, the core's pull a tick. */
    public static final int FUSE_TICKS = 60;
    public static final float ORB_SPEED = 0.9f, ORB_GRAVITY = 0.04f, CORE_PULL = 0.08f;
    public static final int HOT_TICKS = 600, TAINT_TICKS = 1200;
    public static final float HOT_DOSE = 10f, HOT_DAMAGE = 1f, TAINT_DOSE = 4f, TAINT_RADIUS = 4f, HOT_RADIUS = 3f;
    /** Goety's held lance: dose to bodies and to the caster each beat, the self dose's growth a beat, and how far the beam drags a tick. */
    public static final float HELD_BEAM_DOSE = 30f, HELD_SELF_DOSE = 5f, HELD_SELF_GROWTH = 0.25f, HELD_TURN = 0.06f;
    /** Goety's Decay Ward store, and the burst it is vented as. */
    public static final float WARD_STORE = 1000f, VENT_RADIUS = 5f, VENT_DOSE_PER_DAMAGE = 50f;
    public static final float TRANSFUSE_MAX = 300f, TRANSFUSE_DOSE_PER_DAMAGE = 30f;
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

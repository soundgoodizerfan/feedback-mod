// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the casts a field coil opens. STAND-INS, all of them. */
final class CoilTuning {

    private CoilTuning() {
    }

    /** Mu of magnetic metal that a field has its whole grip on (a full set of iron), and the least it can take hold of. */
    static final float METAL_FULL = 25f, METAL_LEAST = 1f;
    /** What metal that is no magnet warms by in a changing field, against iron. */
    static final float PLAIN_METAL = 0.4f;

    /** Lodestone: reach, ticks it draws a creature and a player, the most speed and the least, how near it brings them, and the charge. */
    static final double LODE_REACH = 10, LODE_TOP = 0.9, LODE_LEAST = 0.2, LODE_NEAR = 2;
    static final int LODE_TICKS = 24, LODE_PLAYER = 20;
    static final float LODE_EU = 120f;

    /** Slow Cooker: reach, how narrowly the body is looked at, ticks held, damage a second at first and at last, the ticks between burns, how many follow, how long it may be out of sight, stamina and charge a tick. */
    static final double COOK_REACH = 8, COOK_AIM = 0.9;
    static final int COOK_TICKS = 80, COOK_EVERY = 10, COOK_LINGER = 6, COOK_LOST = 10;
    static final float COOK_LEAST = 1f, COOK_MOST = 4f, COOK_DRAIN = 0.25f, COOK_EU = 3f;

    /** Jolt: reach, stamina given, damage to a foe, a wet one's stagger (Work), and the charge. */
    static final double JOLT_REACH = 4;
    static final float JOLT_STAMINA = 30f, JOLT_HURT = 3f, JOLT_WORK = 90f, JOLT_EU = 100f;

    /** Rail Run: how near the metal must be, the speed off it and upward, and the charge. */
    static final double RAIL_NEAR = 3, RAIL_PUSH = 1.05, RAIL_UP = 0.65, RAIL_FLOOR_UP = 0.95;
    static final float RAIL_EU = 60f;

    /** Railcoin: damage of a coin of {@link #COIN_MASS} Mu that is all magnet, the least a metal's own conduction couples, how that grows with it, and the charge. */
    static final float COIN_HURT = 12f, COIN_MASS = 0.126f, COIN_LEAST = 0.35f, COIN_CONDUCTS = 0.4f, COIN_EU = 100f;

    /** Catch Field: ticks held, how far out it stops a shot, how far ahead (cosine), stamina and charge a tick, the charge for each kg m/s stopped, and how far off the look is aimed at. */
    static final int FIELD_TICKS = 40;
    static final double FIELD_REACH = 3.5, FIELD_AHEAD = 0.15, FIELD_AIM = 64;
    static final float FIELD_DRAIN = 0.25f, FIELD_EU = 2f, FIELD_STOP_EU = 5f;
    /** Mu of an arrow, which states no mass of its own. */
    static final float ARROW_MU = 0.05f;
}

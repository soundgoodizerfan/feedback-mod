// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** The figures of the casts a dispenser opens (STAND-INS). Charge is Eu. */
final class DoserTuning {

    private DoserTuning() {
    }

    /** Charge of a whole bottle, and of a sip. */
    static final float BOTTLE_EU = 40f, SIP_EU = 5f;

    /** Mist: how far it carries. */
    static final double MIST_REACH = 5;

    /** Needle: reach, how many full doses of the bottle count, and how long the body goes on not noticing. */
    static final double NEEDLE_REACH = 3;
    static final float NEEDLE_MOST = 3f;
    static final int NEEDLE_UNNOTICED = 60;

    /** Drip: sips in a bottle. */
    static final int SIPS = 8;

    /** Cloud: length, how wide (cosine), blocks a tick it drifts, ticks it hangs, and the ticks between doses. */
    static final double CLOUD_LENGTH = 6, CLOUD_WIDE = 0.87, CLOUD_DRIFT = 0.03;
    static final int CLOUD_TICKS = 80, CLOUD_EVERY = 10;

    /** Slick: ticks it is laid for, ticks a patch lasts and ticks it burns, ticks between looks, patches at most, how far apart and how wide they are, mB a body takes from a potion at each look, and mB of oil for a whole trail. */
    static final int SLICK_LAY = 60, SLICK_TICKS = 160, SLICK_BURN = 60, SLICK_EVERY = 10, SLICK_PATCHES = 24;
    static final double SLICK_APART = 0.9, SLICK_WIDE = 0.8;
    static final int SLICK_DOSE_MB = 25, SLICK_OIL_MB = 250;
    /** How thick a liquid must be, against water, to be slippery underfoot. */
    static final float SLICK_THICK = 4f;
    /** How many ticks an oil takes to burn, at least. */
    static final int SLICK_SLOW = 400;
    /** Slipping: the least speed (blocks a tick) that loses its footing, how far it is carried on, the stagger (Work), and ticks before the same body slips again. */
    static final double SLIP_SPEED = 0.04, SLIP_PUSH = 0.45;
    static final float SLIP_WORK = 60f;
    static final int SLIP_AGAIN = 30;
    /** Patches on that a flame runs at each look. */
    static final int SLICK_RUN = 3;
    /** Seconds a burning patch sets a body alight for. */
    static final float SLICK_FIRE = 3f;
}

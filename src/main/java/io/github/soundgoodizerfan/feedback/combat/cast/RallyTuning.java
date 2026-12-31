// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** STAND-INS: the figures of Rally's skills, to be felt in play. */
public final class RallyTuning {

    private RallyTuning() {
    }

    /** Bounce Back: ticks lost health stays loose before what the levels add, and the share of the damage a landed blow deals that it wins back. */
    static final int LOOSE_TICKS = 80;
    static final float WIN_SHARE = 0.3f;

    /** With Me: how far off an ally may be. */
    static final double WITH_REACH = 8;

    /** Walk It Off: how near anything after you may be, ticks between two returns, and the health each brings. */
    static final double CLEAR_REACH = 12;
    static final int CLEAR_EVERY = 10;
    static final float CLEAR_HEAL = 1f;

    /** Not Today: ticks to win the health back in, how much it takes, and ticks before it can save you again. */
    static final int STAND_TICKS = 100, STAND_REARM = 6000;
    static final float STAND_NEED = 6f;

    /** On Your Feet: how far off an ally may be, its stamina, and what your own stagger costs on top. */
    static final double FEET_REACH = 4;
    static final float FEET_COST = 15f, FEET_SELF = 15f;

    /** Share Dose: arm's length. */
    static final double DOSE_REACH = 3;

    /** Back to Back: how near the ally or the wall is, and the most a braced fighter so backed holds of a blow. */
    static final double BACK_REACH = 2, WALL_REACH = 0.4;
    static final float BACKED_HOLD = 0.75f;

    /** Step In: how far off the ally may be, how close the dash brings you, its speed and longest run, and how long and from how far you take the hit. */
    static final double STEP_REACH = 10, STEP_CLOSE = 1.6, STEP_SPEED = 1.1, GUARD_REACH = 5;
    static final int STEP_TICKS = 12, GUARD_TICKS = 60;

    /** Fastball: how far off the ally may be. */
    static final double BALL_REACH = 3;

    /** Scar Tissue: the share each blow of one kind in a row hardens you against it, the most, and ticks until it is forgotten. */
    static final float SCAR_STEP = 0.1f, SCAR_MAX = 0.4f;
    static final int SCAR_TICKS = 200;

    /** Blood Price: health a missing point of stamina costs, and the health it always leaves you. */
    static final float BLOOD_PER_STAMINA = 0.2f, BLOOD_LEAST = 2f;

    /** Lifeline: how much stronger healing is, the share that goes to the ally, and how near they must be. */
    public static final float LINE_POWER = 1.5f, LINE_SHARE = 0.5f;
    public static final double LINE_REACH = 8;

    /** Exhaust Seal: how far the ally may be, and the ticks of thrust it burns at once. */
    static final double SEAL_REACH = 3;
    static final int SEAL_BURN = 10;
}

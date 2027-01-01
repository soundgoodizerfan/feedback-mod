// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the fight casts. All stand-ins. */
final class FightTuning {

    private FightTuning() {
    }

    // --- gun mounts --------------------------------------------------------------------------

    /** STAND-IN: ticks after a parry Return Salvo can answer it. */
    static final int SALVO_AFTER = 40;
    /** STAND-INS: how far Broadside's guns converge with nothing in the way, and how far Split Fire finds a marked body. */
    static final double BROADSIDE_AIM = 48, SPLIT_RANGE = 48;
    /** STAND-INS: what Broadside's recoil speed (impulse over your mass) is multiplied by to be a leap, and the fastest leap in blocks a tick. */
    static final double RECOIL_GAIN = 20, RECOIL_MOST = 1.4;

    // --- suit blades -------------------------------------------------------------------------

    /** STAND-INS: the charge a blade cast costs the suit, and each blow Mincer adds. */
    static final float BLADE_EU = 400f, MINCER_EU = 60f;
    /** STAND-IN: what a blow of the suit's blades hits with before their length and edge. */
    static final float BLADE_BASE = 3f;
    /** STAND-INS: ticks Scissor holds a creature and a player, and the wear it does a weapon as hard as the blades. */
    static final int SCISSOR_TICKS = 40, SCISSOR_PLAYER_TICKS = 20, SCISSOR_WEAR = 12;
    /** STAND-INS: ticks Mincer runs whatever the combo does, ticks its blow follows yours, and how far off it still reaches. */
    static final int MINCER_TICKS = 100, MINCER_AFTER = 4;
    static final double MINCER_REACH = 5;
    /** STAND-INS: how far Reaper cuts to each side, the ticks and share of speed it takes from the legs. */
    static final double REAPER_REACH = 1.5, REAPER_SLOW = 0.6;
    static final int REAPER_HOBBLE = 40;

    // --- springs -----------------------------------------------------------------------------

    /** STAND-INS: upward blocks a tick of a plain Pogo bounce, what each step of the beat adds or a miss takes, and the most steps. */
    static final double POGO_UP = 0.75, POGO_STEP = 0.14;
    static final int POGO_MOST = 4, POGO_BEAT = 4;
    /** STAND-INS: how far a Pogo landing knocks, how hard, and the stamina a tick it costs to hold. */
    static final double POGO_REACH = 2, POGO_KNOCK = 0.5;
    static final float POGO_DRAIN = 0.1f;
    /** STAND-INS: the most fall a spring keeps in blocks, ticks it keeps it, the fall worth keeping, and what a fall costs while one is kept. */
    static final float HEEL_MOST = 20f, HEEL_LEAST = 3f, HEEL_FALL = 0.5f;
    static final int HEEL_KEEPS = 200;
    /** STAND-INS: Spring Heel's reach, and the damage and speed of the kick for each block kept. */
    static final double HEEL_REACH = 4, HEEL_SPEED = 0.6, HEEL_SPEED_PER = 0.08;
    static final float HEEL_PER = 0.7f;
}

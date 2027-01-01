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
}

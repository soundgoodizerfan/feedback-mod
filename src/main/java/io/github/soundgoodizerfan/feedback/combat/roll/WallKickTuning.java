// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.roll;

/** The wall kick's figures. Placeholders to be felt in play. Ticks are server ticks; speeds are blocks per tick. */
public final class WallKickTuning {

    /** How long after sprinting or rolling on the ground the momentum still counts (1.5 s: a sprint-jump into a wall). */
    public static final int MOMENTUM_TICKS = 24;
    /** Speed given away from the wall, and upward (a normal jump is 0.42). */
    public static final double PUSH = 0.5, UP = 0.55;
    /** Exhaustion a wall kick or run costs (4 is one hunger point). */
    public static final float EXHAUSTION = 1f;

    private WallKickTuning() {
    }
}

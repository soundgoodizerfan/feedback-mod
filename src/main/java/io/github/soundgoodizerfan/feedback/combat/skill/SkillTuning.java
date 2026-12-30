// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

/**
 * Skill point awards and their diminishing returns. All placeholder figures, tuned by playing.
 * An award is {@code base * DECAY^c}, rounded, where {@code c} is how many recent awards the same
 * target (or parried attacker) already paid; one recent count is forgotten every
 * {@link #FORGET_TICKS}, so a dummy stops paying but a fresh enemy pays in full.
 */
public final class SkillTuning {

    /** A landed blow or shot pays {@code HIT}; a pull held against, {@code HELD_PULL}. */
    public static final int PARRY = 10, EVASION = 8, DISORDER = 8, HIT = 3, HELD_PULL = 1;
    /** Fraction of the previous payout each repeat on one target keeps. */
    public static final float DECAY = 0.6f;
    /** Ticks for one recent count to be forgotten (10 s). */
    public static final int FORGET_TICKS = 200;
    /** Highest count a target can build, and how many targets are remembered (oldest dropped). */
    public static final int MAX_COUNT = 8, MAX_RECENT = 12;

    /** STAND-IN: the points level {@code n} of a style costs: a little more each time, 740 for all twenty. */
    public static int cost(int n) {
        return 16 + 2 * n;
    }

    private SkillTuning() {
    }
}

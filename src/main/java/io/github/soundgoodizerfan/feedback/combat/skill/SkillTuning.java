// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

/**
 * What fighting pays toward the next level, and their diminishing returns. All placeholder figures, tuned by playing.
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

    /** The most levels anyone earns: all that the cap lets them spend, one style to the top and one to the side level in each half. */
    public static final int MAX_EARNED = Style.Half.values().length * (Style.LEVELS + Style.SIDE_LEVEL);

    /** STAND-IN: the pay it takes to earn the {@code n}th level, counted over all styles: a little more each time. */
    public static int toEarn(int n) {
        return 8 + n;
    }

    private SkillTuning() {
    }
}

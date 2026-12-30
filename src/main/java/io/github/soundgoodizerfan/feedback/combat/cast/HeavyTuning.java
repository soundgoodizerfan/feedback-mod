// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.core.unit.Work;


/** Every figure of Heavy's later skills. All STAND-INS. */
public final class HeavyTuning {

    private HeavyTuning() {
    }

    /** Leave It In: reach, how far off it can still be ripped out, ticks it stays in (a player's body a quarter), the second hit over the first, and the speed a light weapon takes and a heavy one adds. */
    public static final double LEAVE_REACH = 3.5, RIP_REACH = 5;
    public static final int LEAVE_TICKS = 200;
    public static final float RIP_SHARE = 1.5f;
    public static final double LEAVE_SLOW = 0.2, LEAVE_SLOW_HEAVY = 0.4;

    /** Double Down: ticks a miss is owed for, what the next cast is worth, and ticks a second miss staggers. */
    public static final int DOUBLE_TICKS = 40, DOUBLE_STAGGER = 30;
    public static final float DOUBLE_POWER = 1.5f;

    /** Can Opener: ticks a dent lasts, the part of a full blow that counts as one, and the armour a light weapon takes and a heavy one adds. */
    public static final int DENT_TICKS = 100;
    public static final float DENT_BLOW = 0.85f, DENT = 0.15f, DENT_HEAVY = 0.25f;

    /** Home Run: reach, windup ticks, the blow's share, and the speed (blocks a tick) between equals, its limits and its lift. */
    public static final double HOME_REACH = 3.5, HOME_SPEED = 1.3, HOME_MIN = 0.5, HOME_MAX = 2.2, HOME_LIFT = 0.25;
    public static final int HOME_WINDUP = 5, HOME_MISS = 15;
    public static final float HOME_SHARE = 0.8f;

    /** Through It: the hardest block that gives way, and the work each point of hardness takes out of the flight. */
    public static final float THROUGH_HARDEST = 2f;
    public static final Work THROUGH_WORK = new Work(30f);

    /** Pile Driver: reach, the leap (blocks a tick) and the ticks of it, how many times the fighter's mass it lifts, damage per Mu of the body and its armour, and the most of it. */
    public static final double PILE_REACH = 3.5, PILE_LEAP = 0.95;
    public static final int PILE_RISE = 9;
    public static final float PILE_CARRY = 3f, PILE_PER_MU = 0.14f, PILE_MAX = 40f;

    /** Damage each Mu of worn armour adds to its wearer's landing when they are slammed. */
    public static final float OWN_PER_MU = 0.1f;
}

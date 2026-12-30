// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.core.unit.Work;


/** Every figure of Heavy's later skills. All STAND-INS. */
public final class HeavyTuning {

    private HeavyTuning() {
    }

    /** A sticky hook: how many times as long anything but a player stays pinned, and the ticks of recovery it costs the hooker. */
    static final int STICK_HOOK_PIN = 2, STICK_HOOK_RECOVERY = 10;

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

    /** Home Run: reach (enough for a body an Uppercut has just sent up), the speed at which that body hangs while the swing winds up, windup ticks, the blow's share, the speed (blocks a tick) between equals, its limits, the most with every bonus, the least it goes up (a slow, heavy body only that share of its speed) and the most. */
    public static final double HOME_REACH = 5, HOME_HANG = 0.25, HOME_SPEED = 2.6, HOME_MIN = 0.25, HOME_MAX = 4.4, HOME_TOP = 6, HOME_LIFT = 0.7, HOME_LIFT_SHARE = 0.3, HOME_LIFT_MAX = 1.25;
    public static final int HOME_WINDUP = 5, HOME_MISS = 15;
    public static final float HOME_SHARE = 0.4f;

    /** Through It: the hardest block that gives way, and the work each point of hardness takes out of the flight. */
    public static final float THROUGH_HARDEST = 2f;
    public static final Work THROUGH_WORK = new Work(8f);

    /** Pile Driver: reach, the leap (blocks a tick), how far off the body may be while it is drawn in, and the ticks of it, how many times the fighter's mass it lifts, damage per Mu of the body and its armour, and the most of it. */
    public static final double PILE_REACH = 5, PILE_LEAP = 0.95, PILE_GATHER = 8;
    public static final int PILE_RISE = 9;
    public static final float PILE_CARRY = 3f, PILE_PER_MU = 0.21f, PILE_MAX = 60f;

    /** Rocket Uppercut: the climb per unit of lift (blocks a tick) of a pair of the mass that follows, which a heavier pair divides, and the least that lifts at all, the lean along the look, the stamina a tick, how high over the fighter's feet the body rides, the most it is drawn in by a tick and how far off it is lost. */
    public static final double ROCKET_SPEED = 0.4, ROCKET_LEAST = 0.15, ROCKET_STEER = 0.2, ROCKET_ABOVE = 0.6, ROCKET_PULL = 1.5, ROCKET_BREAK = 4;
    public static final io.github.soundgoodizerfan.feedback.core.unit.Mu ROCKET_PAIR = new io.github.soundgoodizerfan.feedback.core.unit.Mu(230f);
    public static final float ROCKET_DRAIN = 1.5f;

    /** Damage each Mu of worn armour adds to its wearer's landing when they are slammed. */
    public static final float OWN_PER_MU = 0.1f;
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the reworked casts and riders (Reckoning, Shadow step, Vanish, Smoke step). All [OPEN] stand-ins until played. */
public final class CastTuning {

    /** Reckoning: the share of the last parried blow's energy that goes back, ticks the last parry stays loaded, and the most it can carry (damage). */
    static final float RECKON_SHARE = 1f, RECKON_MAX = 40f;
    static final int RECKON_TICKS = 100;

    /** Shadow step: blocks the flank covers, speed (blocks per tick), how far a target may be, and ticks it lasts. */
    static final double FLANK_SIDE = 3.5, FLANK_SPEED = 1.1, FLANK_REACH = 9;
    static final int FLANK_TICKS = 8;

    /** Vanish: highest light (0 to 15) that counts as dark, blocks per tick (squared) that count as still and as a crouched walk, and stamina a held tick costs. */
    static final int VANISH_DARK = 4;
    static final double VANISH_STILL = 0.02 * 0.02, VANISH_CROUCH_WALK = 0.09 * 0.09;
    static final float VANISH_DRAIN = 0.15f;

    /** Smoke step: dust cloud radius (blocks) and ticks it lingers, on firm ground; loose ground (sand, snow, dust) widens it by this factor. */
    static final double CLOUD_RADIUS = 2.0;
    static final int CLOUD_TICKS = 40;
    static final float LOOSE_RADIUS = 1.5f;
    /** Blocks hard enough that the roll kicks up almost nothing: a puff this small is nearly no cloud. */
    static final float HARD_SHARE = 0.5f;

    /** Staff guard: stamina a held tick costs, what a stopped blow costs flat and per point of its damage, the share of walking speed lost, and ticks between the spin's whooshes. */
    static final float GUARD_DRAIN = 0.35f, GUARD_BLOW = 4f, GUARD_PER_DAMAGE = 1.5f;
    static final double GUARD_SLOW = 0.5;
    static final int GUARD_WHOOSH_TICKS = 6;

    /** Wind-up: ticks of a full hold, and the power of a tap and of a full hold (placeholders). */
    public static final int WIND_FULL_TICKS = 20;
    public static final float WIND_TAP_POWER = 0.5f, WIND_FULL_POWER = 1.5f;
    /** A hold nobody released is let go after this many ticks (a lost release packet). */
    static final int WIND_STUCK_TICKS = 200;

    /** Ironfoot: a stagger under this many ticks and a knockback under this strength do not move the wearer; share of walking speed lost. */
    public static final int IRONFOOT_SHRUG_TICKS = 20;
    public static final float IRONFOOT_SHRUG_KNOCK = 0.5f;
    public static final double IRONFOOT_SLOW = 0.15;

    /** Banked: the most extra power a full bank gives. */
    public static final float BANK_POWER = 0.5f;

    private CastTuning() {
    }
}

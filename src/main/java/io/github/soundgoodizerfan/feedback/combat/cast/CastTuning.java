// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the reworked casts and riders (Reckoning, Shadow step, Vanish, Smoke step). All [OPEN] stand-ins until played. */
public final class CastTuning {

    /** Reckoning: the share of the last parried blow's energy that goes back on top of a full blow, ticks the last parry stays loaded, and the most it can carry (damage). */
    static final float RECKON_SHARE = 1f, RECKON_MAX = 40f;
    static final int RECKON_TICKS = 100;
    /** Discharge: blocks it reaches, and the share of the blow each body is hurt by. */
    static final double DISCHARGE_REACH = 5;
    static final float DISCHARGE_SHARE = 0.25f;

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

    /** Ironfoot: a stagger under this many ticks and a knockback under this strength do not move the wearer; share of walking speed Ironfoot and Low guard cost. */
    public static final int IRONFOOT_SHRUG_TICKS = 20;
    public static final float IRONFOOT_SHRUG_KNOCK = 0.5f;
    public static final double FOOTING_SLOW = 0.15;

    /** Banked: the most extra power a full bank gives. */
    public static final float BANK_POWER = 0.5f;

    /** Low guard: what a crouched blow gains. High ground: the share a block of height is worth, either way, and the most. */
    public static final float LOW_GUARD_POWER = 0.25f, HEIGHT_POWER = 0.1f, HEIGHT_MAX = 0.5f;
    /** Drifter: the share lost standing still and gained at a full run, and that run's speed, blocks a tick. */
    public static final float DRIFT_POWER = 0.25f, DRIFT_FULL = 0.27f;

    /** Duelist: the first blow on a fresh body, what each after it loses, the least it falls to, and the ticks left alone that make a body fresh. */
    public static final float DUEL_FIRST = 1.5f, DUEL_DECAY = 0.1f, DUEL_LEAST = 0.5f;
    public static final int DUEL_FRESH_TICKS = 200;

    /** Mailed: the most stamina armour adds, and the share of regen kept. */
    public static final int MAIL_MAX = 100;
    public static final float MAIL_REGEN = 0.6f;

    /** Reflex: ticks a blow or a parry can be answered for, and ticks between two answers. */
    public static final int REFLEX_TICKS = 30, REFLEX_EVERY = 80;
    /** Neighbours: how much longer a timed rearm takes. */
    public static final float NEIGHBOUR_REARM = 1.5f;

    /** Fade: how near blows must be traded, and how far you must then get. */
    public static final double FADE_NEAR = 5, FADE_FAR = 8;
    /** Fade and Cull: ticks a foe is remembered, and what a second on the clock loses or gains. */
    public static final int FOE_TICKS = 100, CLOCK_SLOW = 10, CLOCK_FAST = 20;

    /** Uses one smear of a sticky or springy stuff lasts on a piece of gear. */
    public static final int SMEAR_USES = 12;

    private CastTuning() {
    }
}

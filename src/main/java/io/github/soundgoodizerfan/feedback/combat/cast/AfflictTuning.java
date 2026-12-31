// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** STAND-INS: the figures of Afflict's later skills, to be felt in play. */
public final class AfflictTuning {

    private AfflictTuning() {
    }

    /** Broken ground: ticks Slam's crack stays, how often it is felt, the share of speed it takes, and ticks a body that steps in stumbles. */
    static final int BROKEN_TICKS = 80, BROKEN_EVERY = 5, TRIP_TICKS = 8;
    static final double BROKEN_SLOW = 0.5;

    /** Drag In: reach, blocks a tick for each block of distance, the fastest, and ticks off balance. */
    static final double DRAG_REACH = 6, DRAG_PER_BLOCK = 0.22, DRAG_MAX = 1.2;
    static final int DRAG_TICKS = 14;

    /** Undermine: how far off the ground may be, how wide it sinks, ticks the legs are held and the share of speed lost. */
    static final double SINK_RANGE = 10, SINK_REACH = 3, SINK_SLOW = 0.9;
    static final int SINK_TICKS = 60;

    /** Panic: reach, ticks a body bolts, how fast, and what a body it runs into takes. */
    static final double PANIC_REACH = 8, PANIC_SPEED = 1.6;
    static final int PANIC_TICKS = 60, PANIC_STEP = 4;
    static final float PANIC_HURT = 4f;

    /** Spread: how often it passes, how near is a touch, and ticks a body stays its owner's to spread from. */
    static final int SPREAD_EVERY = 10, SICK_TICKS = 200;
    static final double TOUCH = 0.4;

    /** Walk Away: reach, damage for a second of lasting harm and for a second of stagger or lost senses, and the most. */
    static final double WALK_REACH = 10;
    static final float WALK_SECOND = 1f, WALK_DAZED = 0.5f, WALK_MOST = 30f;

    /** Epicentre: how much further a cast round you goes, and ticks it staggers you. */
    static final float EPICENTRE_REACH = 1.5f;
    static final int EPICENTRE_TICKS = 15;

    /** Hands Off: how much longer what you leave on a body lasts, and the share your own blows lose. */
    static final float HANDS_TIME = 1.5f;
    public static final float HANDS_LOSS = 0.25f;

    /**
     * Scorch: how far down and round the exhaust burns, the mass a lift of 1 holds up (a plain thruster in the chest and one in the boots carry a fighter in a light suit, one alone sinks), the sink per share of weight not carried, the
     * lean along the look, ticks between burns of a body and of the ground, spots of ground each time, stamina a tick.
     */
    static final double SCORCH_REACH = 6, SCORCH_RADIUS = 1.5, SCORCH_SINK = 0.4, SCORCH_LEAN = 0.2;
    static final io.github.soundgoodizerfan.feedback.core.unit.Mu SCORCH_BODY = new io.github.soundgoodizerfan.feedback.core.unit.Mu(240f);
    static final int SCORCH_EVERY = 15, SCORCH_GROUND_EVERY = 5, SCORCH_BLOCKS = 4;
    static final float SCORCH_DRAIN = 0.3f;
    /** STAND-IN: what the suit takes from its own exhaust each tick; a cool suit cuts out after about nine seconds. */
    static final io.github.soundgoodizerfan.feedback.core.unit.Tu SCORCH_HEAT = new io.github.soundgoodizerfan.feedback.core.unit.Tu(0.6f);
}

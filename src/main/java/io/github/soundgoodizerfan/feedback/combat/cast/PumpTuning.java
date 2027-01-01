// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** The figures of the casts a heat pump opens (STAND-INS). Charge is Eu, heat Tu. */
final class PumpTuning {

    private PumpTuning() {
    }

    /** Cold Snap: reach, how narrowly the body is looked at, ticks a dry body is slowed, a wet creature and a wet player held, the slow, how far over the warm line the weapon ends, what the suit takes in its place, and the charge. */
    static final double SNAP_REACH = 6, SNAP_AIM = 0.9, SNAP_SLOW = 0.5;
    static final int SNAP_DRY = 60, SNAP_WET = 40, SNAP_PLAYER = 20;
    static final float SNAP_TU = 150f, SNAP_SUIT = 25f, SNAP_EU = 120f;

    /** Heat Sink: ticks it stays on, the hurt it holds, Tu a point of it puts in the suit, the least worth letting go, the share that comes out, how far and how wide (cosine) the blast is, and the charge, at the start and a tick. */
    static final int SINK_TICKS = 200;
    static final float SINK_FULL = 20f, SINK_TU = 3f, SINK_LEAST = 1f, SINK_OUT = 0.8f, SINK_EU = 60f, SINK_TICK_EU = 0.5f;
    static final double SINK_REACH = 5, SINK_WIDE = 0.6;

    /** Cold Barrel: the share of a gun's heat over the room's that each step draws off, what each Tu of it is in the suit, and the charge a step. */
    static final float BARREL_SHARE = 0.35f, BARREL_SUIT = 0.1f, BARREL_EU = 25f;
}

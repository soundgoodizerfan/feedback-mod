// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;


/** Every figure of the bank on a mark and of Finisher's later skills. All STAND-INS. */
public final class FinisherTuning {

    private FinisherTuning() {
    }

    /** The share of the damage dealt a marked body that is banked before any level of Interest. */
    public static final float BANK = 0.3f;

    /** Weak Point: what a hit there banks over a plain one, and how far (blocks) a line of sight may pass from it: a flat part and a part of the body's width. */
    public static final float WEAK_BANK = 2f;
    public static final double WEAK_RADIUS = 0.25, WEAK_PER_WIDTH = 0.1;

    /** Let It Ride: what a bank grows each second, as a share of what was put in, and the most it comes to over that. */
    public static final float RIDE = 0.05f, RIDE_MAX = 2f;

    /** Pass It On: the share of the bank that moves on, and how far. */
    public static final float PASS_SHARE = 0.5f;
    public static final double PASS_REACH = 12;

    /** Tell: ticks before a blow the body glints, and the blocks past its reach from which it is about to be close enough. */
    public static final int TELL_TICKS = 8, TELL_DRAW = 10;
    public static final double TELL_STEP = 1;

    /** Called Out: how far round the marked body creatures answer, for how long, and the share of their damage that is banked. */
    public static final double CALL_REACH = 14;
    public static final int CALL_TICKS = 160;
    public static final float CALL_SHARE = 0.25f;
}

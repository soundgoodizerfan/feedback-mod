// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the casts a winch opens. All STAND-INS, set for the plain winch, to be felt in play. */
final class LineTuning {

    private LineTuning() {
    }

    /** How much faster than a Reel a cast snaps its line in, the most in blocks a tick, and the lift that keeps a drawn body off the ground. */
    static final double SNAP = 5, TOP = 1.2, LIFT = 0.06;
    /** The least rope a line is said to have, so it is drawn as one and not as a grip, and the longest any is out, in ticks. */
    static final double SHORTEST = 2;
    static final int LONGEST = 400;
    /** How narrowly a body must be looked at to be hooked. */
    static final double AIM = 0.95;

    /** Reel In and Rescue Line: reach of a plain line, how near a body is drawn, ticks before a line that makes no way is let go. */
    static final double REACH = 10, HANDS = 2, BESIDE = 2.4;
    static final int DRAW_TICKS = 50, STUCK_TICKS = 8;

    /** Slingshot: reach, the least and most speed, how near the line winds the swing in, the turn in radians, the most ticks, the hop out of it, how hard the line holds them to the circle. */
    static final double SLING_REACH = 8, SLING_LEAST = 0.55, SLING_MOST = 1.2, SLING_NEAR = 2.5, SLING_TURN = Math.PI, SLING_HOP = 0.2, SLING_HOLD = 0.4;
    static final int SLING_TICKS = 40;

    /** String Up: reach to the body, how far up it may be tied, how high it hangs, mass hoisted for each unit of pull, ticks, a stagger for one too heavy, the last ticks, hauled to the top. */
    static final double STRING_REACH = 12, STRING_ABOVE = 8, STRING_HIGH = 2, HOIST = 2;
    static final int STRING_TICKS = 100, STRING_PLAYER = 20, STRING_TRIP = 15, STRING_HAUL = 12;

    /**
     * Wrecking Ball: ticks to full speed and the longest it is swung, the arm it starts and ends with, blocks a tick at full speed, its height,
     * how near it strikes, damage a block a tick for each 100 Mu of it, the most of that, ticks before it strikes the same body again,
     * the share of its speed it is thrown with, damage at a wall, the fighter's slow, stamina a tick.
     */
    static final int BALL_TICKS = 60, BALL_AGAIN = 15;
    static final double BALL_NEAR = 1.6, BALL_FAR = 3.5, BALL_SPEED = 1.1, BALL_UP = 0.4, BALL_STRIKE = 0.5, BALL_HURT = 8, BALL_MOST = 14, BALL_THROW = 1.6,
            BALL_WALL = 9, BALL_SLOW = 0.5;
    /** Blocks a tick the winch must snap the body at to swing it at full speed. */
    static final double BALL_WINDS = 0.6;
    static final float BALL_DRAIN = 0.5f;

    /** Chain Gang: how far the second body may be, the line between them, how hard it pulls when taut, ticks on creatures and on players. */
    static final double CHAIN_NEAR = 8, CHAIN_ROPE = 4, CHAIN_PULL = 0.3;
    static final int CHAIN_TICKS = 160, CHAIN_PLAYER = 60, CHAIN_WIND = 20;

    /** Disarm: how far the parried foe may be, ticks a player's weapon cannot be drawn, winding it costs, how high it hops, how fast it comes for each block. */
    static final double DISARM_REACH = 8, DISARM_FLY = 0.3, DISARM_COME = 0.06;
    static final int DISARM_TICKS = 60, DISARM_WIND = 10;
}

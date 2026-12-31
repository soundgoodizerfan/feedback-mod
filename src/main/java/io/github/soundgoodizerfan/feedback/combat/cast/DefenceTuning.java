// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Every figure of the later skills of Tank, Dodge and Parry. All STAND-INS. */
public final class DefenceTuning {

    private DefenceTuning() {
    }

    /** Pick on Me: how long a body you hit is taken with you, and the share its blows on anyone else lose. */
    public static final int PICK_TICKS = 120;
    public static final float PICK_CUT = 0.4f;

    /** Shake It Off: its price. */
    public static final int SHAKE_COST = 20;

    /** Catch: how fast (blocks a tick) a creature must be coming, how far to the side you can reach, what you stop over what you could grab, and ticks between two. */
    public static final double CATCH_SPEED = 0.25;
    public static final float CATCH_CONE = 60f, CATCH_MASS = 2f;
    public static final int CATCH_EVERY = 160;
    /** Springy hands: the share of its speed a caught body is sent back with. */
    public static final double CATCH_BACK = 0.8;
    /**
     * Springy guard: the least and most blocks per tick a striker is thrown off a braced fighter, what their own closing speed is multiplied by
     * in between, the lift, and the share of the stagger still given.
     */
    static final double BRACE_BOUNCE_MIN = 0.5, BRACE_BOUNCE_MAX = 1.5, BRACE_BOUNCE_OF_CLOSING = 1.5, BRACE_BOUNCE_LIFT = 0.25;
    static final float BRACE_BOUNCE_STAGGER = 0.5f;
    /** What the ground, and the air, leave of a creature's speed at the end of a tick. */
    public static final double GROUND_KEEP = 0.546, AIR_KEEP = 0.91;

    /** Slide: ticks, blocks a tick at the start and at the end, stamina, ticks between two, and how high (blocks) the eyes of whoever strikes over you must be. */
    public static final int SLIDE_TICKS = 12, SLIDE_COST = 10, SLIDE_EVERY = 40;
    public static final double SLIDE_FAST = 0.6, SLIDE_SLOW = 0.3;
    public static final float SLIDE_UNDER = 1f;

    /**
     * Shield Surf's drag on flat ground, blocks a tick lost each tick: a floor every ground takes, then the ground's friction, plain and cubed
     * (so stone and grass stand well apart), both times the face's own friction over {@link #SURF_FACE_BASE}.
     */
    public static final double SURF_DRAG_FLOOR = 0.0006, SURF_DRAG_LINE = 0.002, SURF_DRAG_CUBE = 0.029, SURF_FACE_BASE = 0.5;
    /**
     * Ground: the share of its friction that ground which gives way keeps, the slipperiness over which a block is slick of itself, what turns a
     * block's slipperiness into a friction, and the friction at or under which nothing wears.
     */
    public static final float SURF_LOOSE_SHARE = 0.5f, SURF_SLIP = 0.65f, SURF_SLIP_TO_FRICTION = 1.5f, SURF_SLICK_FRICTION = 0.15f;
    /** Slopes: the pull that turns height into speed (blocks a tick each tick), and the most height one tick counts. */
    public static final double SURF_FALL = 0.06, SURF_DROP_MOST = 1.5;
    /** Speeds, blocks a tick: the most, the least that still rides, and a move over which was no ride (a teleport). */
    public static final double SURF_TOP = 1.25, SURF_LEAST = 0.1, SURF_TELEPORT = 3;
    /** Steering: radians a tick the way turns toward the look, on the ground and off it. */
    public static final double SURF_TURN = 0.09, SURF_AIR_TURN = 0.025;
    /** Ticks a ride is given to reach the surfer's client before its speed is judged, and ticks under the least speed that end it. */
    public static final int SURF_GRACE = 10, SURF_SLOW_TICKS = 4;
    /** Blocks a surfer steps up on top of their own step. */
    public static final double SURF_STEP = 0.5;
    /** Wear: blocks of hard ground to a point, and the most ground harder than the face adds to the rate (a share). */
    public static final double SURF_WEAR_BLOCKS = 8, SURF_WEAR_OVER_MOST = 1;
    /**
     * Ramming: the least speed that does it, how far ahead a body is met, the share of a body's mass that slows you, how many times your mass stops
     * you dead, the damage per block a tick of speed, and the fastest a body is thrown.
     */
    public static final double SURF_RAM_LEAST = 0.2, SURF_RAM_REACH = 0.9, SURF_RAM_DRAG = 0.5, SURF_RAM_STOP = 3, SURF_RAM_DAMAGE = 5, SURF_RAM_FLING = 1.2;

    /** Friendly Fire: how far behind you a dodged blow, and a dodged shot, still finds somebody, and how nearly in line (cosine). */
    public static final double PAST_BLOW = 3.5, PAST_SHOT = 8, PAST_LINE = 0.7;
    /** Ticks before the same thing strikes through again. */
    public static final int PAST_EVERY = 20;

    /** Pass Along: how far the body you look at may be. */
    public static final double PASS_ALONG_REACH = 12;

    /** Stare Down: how far round you, and for how many ticks nobody strikes. */
    public static final double STARE_REACH = 6;
    public static final int STARE_TICKS = 30;
    /** A player is after you if they face you this nearly (degrees). */
    public static final float STARE_CONE = 45f;

    /** STAND-IN: the mass a lift of 1 moves at the speeds below; a heavier load is slower in proportion. A suit's plain thruster in the chest and another in the boots lift 0.58 between them at sea level. */
    static final io.github.soundgoodizerfan.feedback.core.unit.Mu THRUST_BODY = new io.github.soundgoodizerfan.feedback.core.unit.Mu(200f);

    /** Air Step: blocks a tick, the least and the most of it, for how many ticks, the share of it kept after, the speed under which the fighter is going nowhere, and the ticks of thrust it burns at once. */
    static final double AIR_STEP_SPEED = 1, AIR_STEP_LEAST = 0.5, AIR_STEP_MOST = 1.2, AIR_STEP_KEEP = 0.25, AIR_STEP_STILL = 0.05;
    static final int AIR_STEP_TICKS = 4, AIR_STEP_BURN = 8;

    /**
     * Afterburner: blocks a tick of the fighter alone, the most, what each tick adds, the share of the way that turns to the look each tick, the
     * sink off an edge, the height that is a step and no wall, how near a body must be to be taken (well inside where a hold breaks), damage per block a tick at the wall, stamina a tick.
     */
    static final double AFTER_SPEED = 1, AFTER_TOP = 1.2, AFTER_GAIN = 0.15, AFTER_TURN = 0.12, AFTER_SINK = 0.05, AFTER_STEP = 0.6, AFTER_ARMS = 2.2, AFTER_WALL = 14;
    static final float AFTER_DRAIN = 1f;
}

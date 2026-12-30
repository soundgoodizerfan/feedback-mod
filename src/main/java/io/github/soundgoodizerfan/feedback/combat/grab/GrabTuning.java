// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.grab;

/**
 * The grab's figures: a short-rope {@code Tether} with no reel. It needs the skill; a worn glove improves it. Placeholders to be felt in play.
 */
public final class GrabTuning {

    /** Blocks from the eye the hand reaches to take hold. */
    public static final double REACH = 2.0;
    /** The tether's rope length, blocks: the held body is kept within this of the grabber. */
    public static final float ROPE = 1.5f;
    /** Damage-taken multiplier on a held body (a held limb is open). Modest on purpose. */
    public static final float VULNERABILITY = 1.25f;
    /** Ticks a hold lasts before the hand tires and lets go (3 s). */
    public static final int MAX_TICKS = 60;
    /** Ticks a player is held, glove or none (1 s), and ticks after any hold before the same body can be grabbed again (5 s). */
    public static final int PLAYER_TICKS = 20, AGAIN_TICKS = 100;
    /** The hold breaks when the held body is farther than this, blocks (the grabber rolled or was flung). */
    public static final double BREAK_DISTANCE = 3.0;
    /** Blocks per tick the rope draws a body that has strayed past {@link #ROPE} back in. Walking is 0.2, so a walk is followed; a roll (1.4) breaks the hold. */
    public static final double PULL = 0.35;
    /** One hit on the grabber of at least this much damage (hp) knocks the hand loose. */
    public static final float BREAK_DAMAGE = 4f;
    /** A target heavier than the grabber by more than this factor (BodyMass) cannot be held: it yanks the grabber instead. */
    public static final float MASS_RATIO = 2f;
    /** What a worn glove adds to the grab: ticks of hold (2 s), and the factor on the heaviest target that can be held. */
    public static final int GLOVE_HOLD = 40;
    public static final float GLOVE_MASS = 1.5f;
    /** Blocks per tick of the yank a too-heavy target gives the grabber. */
    public static final double YANK = 0.45;

    /** Throw: blocks per tick for equal masses (times thrower mass over target mass, within the bounds), the least and most lift the aim gives, and ticks the thrower is left recovering. */
    public static final double THROW_SPEED = 1.7, THROW_MIN = 0.25, THROW_MAX = 3, THROW_UP = 0.5, THROW_UP_MAX = 1.25;
    public static final int THROW_RECOVERY = 14;

    /** Blocks a Throw reaches to take hold of a staggered or airborne body. */
    public static final double THROW_REACH = 3.5;

    /** A hot glove on a held body: ticks between burns, and the Tu each one takes out of the glove. */
    public static final int SEAR_EVERY = 20;
    public static final float SEAR_SPENT = 100f;
    /** Seconds a body burns at least when thrown from hot hands, and what a burning thrown body sets whoever it strikes alight for. */
    public static final int LIGHT_SECONDS = 3;

    /** Sticky hands: ticks of hold they add on anything but a player, and how many times harder the grabber must be hit to lose it. */
    public static final int STICK_HOLD = 40;
    public static final float STICK_BREAK = 2f;
    /** Sticky hands are slow to let go: ticks between asking to drop or throw a held body and it happening. */
    public static final int STICK_LET_GO_TICKS = 10;
    /**
     * Sticky hands on a body too heavy to lift: ticks the grabber is stuck to it, the most blocks per tick it drags them, and the distance
     * past which the two have been parted by something no hand survives (a teleport).
     */
    public static final int CLING_TICKS = 20;
    public static final double CLING_PULL = 1.0, CLING_SNAP = 8;

    private GrabTuning() {
    }
}

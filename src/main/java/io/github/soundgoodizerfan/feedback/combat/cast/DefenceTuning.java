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
    /** What the ground, and the air, leave of a creature's speed at the end of a tick. */
    public static final double GROUND_KEEP = 0.546, AIR_KEEP = 0.91;

    /** Slide: ticks, blocks a tick at the start and at the end, stamina, ticks between two, and how high (blocks) the eyes of whoever strikes over you must be. */
    public static final int SLIDE_TICKS = 12, SLIDE_COST = 10, SLIDE_EVERY = 40;
    public static final double SLIDE_FAST = 0.6, SLIDE_SLOW = 0.3;
    public static final float SLIDE_UNDER = 1f;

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
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the team casts. All stand-ins. */
final class TeamTuning {

    private TeamTuning() {
    }

    /** STAND-INS: Springboard's upward blocks a tick (about ten blocks of height), allies a hold, how near over your head, and its stamina a tick. */
    static final double SPRING_UP = 1.37, SPRING_NEAR = 0.9, SPRING_BELOW = 0.35, SPRING_ABOVE = 1.0;
    static final int SPRING_ALLIES = 3;
    static final float SPRING_DRAIN = 0.1f;
    /** STAND-INS: the longest a thrown ally is kept from the hurt of the fall, in ticks. */
    static final int FLIGHT_TICKS = 300;
    /** STAND-INS: ticks an ally has to take the tow, ticks it draws, the length it trails you by, and how hard it closes a longer gap. */
    static final int TOW_OFFER = 40, TOW_TICKS = 160;
    static final double TOW_LENGTH = 2.5, TOW_CLOSE = 0.15, TOW_LOOKING = 0.85, TOW_MOVING = 0.05;
    /** STAND-INS: Jump Lead's reach, ticks between the steps of charge, the share lost on the way and the stamina a tick. */
    static final double LEAD_REACH = 4;
    static final int LEAD_EVERY = 10;
    static final float LEAD_LOSS = 0.08f, LEAD_DRAIN = 0.1f;
    /** STAND-INS: ticks Resupply stands and how far it reaches. */
    static final int RESUPPLY_TICKS = 200;
    static final double RESUPPLY_REACH = 6;
    /** STAND-INS: ticks of thrust Long Ball burns, and the speed an ally who sneaks comes down at. */
    static final int LONG_BLAST = 10;
    static final double LONG_DROP = 1.5;
    /** STAND-INS: Cloud Nine's radius, how long it stands and ticks between its doses. */
    static final double NINE_REACH = 4;
    static final int NINE_TICKS = 160, NINE_EVERY = 10;
    /** STAND-INS: how far Muster is answered, how long it lasts, ticks between the sightings, and how far its sound carries (in volumes). */
    static final double MUSTER_REACH = 48;
    static final int MUSTER_TICKS = 200, MUSTER_EVERY = 10;
    static final float MUSTER_VOLUME = 3f;
    /** STAND-IN: how many times the slower battery's rated current a jump lead drives through it. */
    static final float LEAD_SURGE = 20f;
}

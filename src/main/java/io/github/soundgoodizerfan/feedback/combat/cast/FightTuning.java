// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the fight casts. All stand-ins. */
final class FightTuning {

    private FightTuning() {
    }

    // --- gun mounts --------------------------------------------------------------------------

    /** STAND-IN: ticks after a parry Return Salvo can answer it. */
    static final int SALVO_AFTER = 40;
    /** STAND-INS: how far Broadside's guns converge with nothing in the way, and how far Split Fire finds a marked body. */
    static final double BROADSIDE_AIM = 48, SPLIT_RANGE = 48;
    /** STAND-INS: what Broadside's recoil speed (impulse over your mass) is multiplied by to be a leap, and the fastest leap in blocks a tick. */
    static final double RECOIL_GAIN = 20, RECOIL_MOST = 1.4;

    // --- suit blades -------------------------------------------------------------------------

    /** STAND-INS: the charge a blade cast costs the suit, and each blow Mincer adds. */
    static final float BLADE_EU = 400f, MINCER_EU = 60f;
    /** STAND-IN: what a blow of the suit's blades hits with before their length and edge. */
    static final float BLADE_BASE = 3f;
    /** STAND-INS: ticks Scissor holds a creature and a player, and the wear it does a weapon as hard as the blades. */
    static final int SCISSOR_TICKS = 40, SCISSOR_PLAYER_TICKS = 20, SCISSOR_WEAR = 12;
    /** STAND-INS: ticks Mincer runs whatever the combo does, ticks its blow follows yours, and how far off it still reaches. */
    static final int MINCER_TICKS = 100, MINCER_AFTER = 4;
    static final double MINCER_REACH = 5;
    /** STAND-INS: how far Reaper cuts to each side, the ticks and share of speed it takes from the legs. */
    static final double REAPER_REACH = 1.5, REAPER_SLOW = 0.6;
    static final int REAPER_HOBBLE = 40;

    // --- springs -----------------------------------------------------------------------------

    /** STAND-INS: upward blocks a tick of a plain Pogo bounce, what each step of the beat adds or a miss takes, and the most steps. */
    static final double POGO_UP = 0.75, POGO_STEP = 0.14;
    static final int POGO_MOST = 4, POGO_BEAT = 4;
    /** STAND-INS: how far a Pogo landing knocks, how hard, and the stamina a tick it costs to hold. */
    static final double POGO_REACH = 2, POGO_KNOCK = 0.5;
    static final float POGO_DRAIN = 0.1f;
    /** STAND-INS: the most fall a spring keeps in blocks, ticks it keeps it, the fall worth keeping, and what a fall costs while one is kept. */
    static final float HEEL_MOST = 20f, HEEL_LEAST = 3f, HEEL_FALL = 0.5f;
    static final int HEEL_KEEPS = 200;
    /** STAND-INS: Spring Heel's reach, and the damage and speed of the kick for each block kept. */
    static final double HEEL_REACH = 4, HEEL_SPEED = 0.6, HEEL_SPEED_PER = 0.08;
    static final float HEEL_PER = 0.7f;

    // --- mask --------------------------------------------------------------------------------

    /** STAND-INS: ticks the warm copy stands and you are cold, the charge to start and each tick. */
    static final int WARM_TICKS = 60;
    static final float WARM_EU = 300f, WARM_EU_TICK = 10f;

    // --- thrusters ---------------------------------------------------------------------------

    /** STAND-INS: how far Dogfight picks a body and how much higher than you counts as above, its speed, and how far off you hang. */
    static final double DOGFIGHT_REACH = 12, DOGFIGHT_ABOVE = 1, DOGFIGHT_SPEED = 0.9, DOGFIGHT_BESIDE = 1.8;
    /** STAND-INS: ticks Dogfight lasts, ticks between blows that keep it, and ticks a player it strikes is held up. */
    static final int DOGFIGHT_TICKS = 60, DOGFIGHT_BEAT = 20, DOGFIGHT_PLAYER = 20;
    /** STAND-INS: the least height Meteor dives from, its speed, its longest dive, and the damage each block fallen adds. */
    static final double METEOR_HEIGHT = 4, METEOR_SPEED = 1.8;
    static final int METEOR_TICKS = 60;
    static final float METEOR_PER_BLOCK = 1.2f, METEOR_MISS = 0.5f;
    /** STAND-INS: how far Backblast turns shots and pushes bodies, how hard, the burn's temperature and seconds, and the ticks of thrust it burns. */
    static final double BACKBLAST_SHOTS = 5, BACKBLAST_BODIES = 3, BACKBLAST_PUSH = 1.1;
    static final float BACKBLAST_TU = 600f, BACKBLAST_BURNS = 4f;
    static final int BACKBLAST_BURST = 10;

    // --- spurs, bandolier, ringing guard -----------------------------------------------------

    /** STAND-INS: how near a creature must be to mount, ticks the weakest holds you and the least any does, and the health past which it is stronger. */
    static final double RODEO_REACH = 3;
    static final int RODEO_TICKS = 120, RODEO_LEAST = 30;
    static final float RODEO_HEALTH = 20f, RODEO_DRAIN = 0.1f, RODEO_TRAMPLE = 4f;
    /** STAND-INS: its speed over its own, ticks between its attacks, and how hard it throws you off. */
    static final double RODEO_PACE = 1.4, RODEO_THROW = 0.6;
    static final int RODEO_EVERY = 15;
    /** STAND-INS: the most things Everything Must Go throws, the ticks between, and the most a blade weighs in Mu to count as a dagger. */
    static final int THROWS_MOST = 8, THROW_EVERY = 4;
    static final float DAGGER_MU = 1.2f;
    /** STAND-INS: how far Toll carries, and the share of its force gone at that distance. */
    static final double TOLL_REACH = 12;
    static final float TOLL_FADE = 0.75f;
}

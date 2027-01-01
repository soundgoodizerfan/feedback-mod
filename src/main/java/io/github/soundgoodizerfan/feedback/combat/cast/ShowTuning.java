// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the casts in {@link ShowCasts}. All STAND-INS, round, to be felt in play. */
final class ShowTuning {

    private ShowTuning() {
    }

    /** Skewer: blocks a tick, the most blocks and ticks, how many times your own mass you can carry, how near a body is met. */
    static final double SKEWER_SPEED = 0.7, SKEWER_BLOCKS = 14, SKEWER_CARRY = 1.5, SKEWER_NEAR = 1.5;
    /** Skewer: ticks of the run, ticks pinned at a wall (creature, player), and the hurt a block a tick of speed adds there. */
    static final int SKEWER_TICKS = 40, SKEWER_PIN = 60, SKEWER_PIN_PLAYER = 20;
    static final float SKEWER_WALL = 10f;

    /** Harpoon: ticks the line lasts, the drag of the weapon in a body, ticks one pull works and how near it draws. */
    static final int HARPOON_TICKS = 160, HARPOON_PULL_TICKS = 40;
    static final double HARPOON_DRAG = 0.1, HARPOON_NEAR = 2.2;

    /** Fungo: ticks from the toss to the swing, the toss, and blocks a tick off the bat for the lightest and the heaviest weapon. */
    static final int FUNGO_TOSS = 7;
    static final double FUNGO_UP = 0.25, FUNGO_LIGHT = 1.0, FUNGO_HEAVY = 2.0;

    /** Powder keg: blocks a tick it is hurled at, and the lift added. */
    static final double KEG_SPEED = 0.9, KEG_LIFT = 0.15;

    /** Chain reaction: how far it reaches, and ticks the wave takes for each block. */
    static final double CHAIN_REACH = 8, CHAIN_TICKS_PER_BLOCK = 2;

    /** Spill: the radius of the ring. */
    static final double SPILL_REACH = 4;

    /** Fan: how far it reaches, how wide (dot of the look), the shove in blocks a tick, and the heaviest body it moves (Mu). */
    static final double FAN_REACH = 6, FAN_WIDE = 0.5, FAN_PUSH = 0.9, FAN_CARRY = 4;
    static final float FAN_LIGHT = 60f;

    /** Tripline: its reach, ticks it lasts, how many it trips, and blocks a tick that counts as running (a player, a creature). */
    static final double TRIP_REACH = 10, TRIP_RUN = 0.25, TRIP_RUN_MOB = 0.09, TRIP_PUSH = 0.5;
    static final int TRIP_TICKS = 400, TRIP_MOST = 3;
    /** The impact a trip staggers with, in Work. */
    static final float TRIP_WORK = 60f;

    /** Grave: reach, ticks pinned (creature, player), how deep the waist is, how much deeper loose ground takes, and the hurt a second there. */
    static final double GRAVE_REACH = 4, GRAVE_DEPTH = 0.9, GRAVE_DEEPER = 0.8;
    static final int GRAVE_TICKS = 60, GRAVE_PLAYER = 20;
    static final float GRAVE_CHOKE = 2f;

    /** Emplacement: ticks it stands and how far you may go from it. */
    static final int EMPLACE_TICKS = 400;
    static final double EMPLACE_REACH = 24;

    /** Overdrive: the speed it adds, the charge a tick and the heat a tick it puts in the suit. */
    static final double DRIVE_SPEED = 0.8;
    static final float DRIVE_EU = 6f, DRIVE_TU = 2f;

    /** Lightning rod: ticks before the strike comes, the blow it banks, and stamina a tick held. */
    static final int ROD_TICKS = 40;
    static final float ROD_BANK = 100f, ROD_DRAIN = 0.25f;

    /** Bank shot: ticks it waits for a shot, how many bodies, how far from one to the next, ticks between hops. */
    static final int BANK_TICKS = 60, BANK_BODIES = 4, BANK_HOP = 2;
    static final double BANK_REACH = 16;

    /** Through the floor: the most floors and blocks down, the most ticks, the fall speed, the hurt a block of fall adds and the most. */
    static final int FLOOR_FLOORS = 3, FLOOR_DEPTH = 8, FLOOR_TICKS = 80;
    static final double FLOOR_FALL = 0.8, FLOOR_NEAR = 1.6;
    static final float FLOOR_PER_BLOCK = 1f, FLOOR_MOST = 8f;

    /** Listen: how far, stamina a tick, how far you may drift and still be still, how far a body moves to be heard, ticks between looks and heartbeats. */
    static final double LISTEN_REACH = 20, LISTEN_STILL = 0.15, LISTEN_MOVED = 0.04;
    static final float LISTEN_DRAIN = 0.25f;
    static final int LISTEN_EVERY = 4, LISTEN_BEAT = 20;

    /** Spotlight: the beam's length and half width, stamina a tick, ticks between looks and that a blinding lasts. */
    static final double SPOT_LENGTH = 14, SPOT_WIDE = 1.2;
    static final float SPOT_DRAIN = 0.5f;
    static final int SPOT_EVERY = 4, SPOT_BLIND = 20;

    /** Crossfire: ticks it runs, ticks of standing allowed as it starts, how far it picks a foe, and blocks a tick that is moving. */
    static final int CROSS_TICKS = 60, CROSS_START = 10;
    static final double CROSS_REACH = 24, CROSS_MOVING = 0.03;
}

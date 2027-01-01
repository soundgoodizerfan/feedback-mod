// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Every figure of the opened casts that get a fighter about. All STAND-INS; speeds are blocks a tick. */
final class MoveTuning {

    private MoveTuning() {
    }

    /** The speed over which a fighter counts as running, and over which they are faster than a walk. */
    static final double RUN = 0.24, WALK = 0.22;

    /** Grind: how far below a fighter a rail is caught in the air and on foot, the least speed that rides on, the start from nothing. */
    static final double GRIND_DROP = 3, GRIND_FOOT = 1.6, GRIND_LEAST = 0.1, GRIND_PUSH = 0.35;
    /** Grind: speed lost each tick on the level, and the share of the gap to the rail closed each tick. */
    static final double GRIND_DRAG = 0.003, GRIND_HOLD = 0.4;
    /** Grind: the widest a top may be and still be a narrow one, blocks. */
    static final double GRIND_NARROW = 0.45;

    /** Toboggan: reach to the body, the most the body's height and width may be of the rider's, and the push-off from standing. */
    static final double TOBOGGAN_REACH = 3, TOBOGGAN_SIZE = 1.5, TOBOGGAN_PUSH = 0.45;
    /** Toboggan: the speed under which it stops, and the blocks slid for each hurt of the ground. */
    static final double TOBOGGAN_LEAST = 0.12, TOBOGGAN_EVERY = 2;
    /** Toboggan: damage of one scrape, damage at a wall for each block a tick, ticks to get going, and ticks a player is ridden. */
    static final float TOBOGGAN_SCRAPE = 2f, TOBOGGAN_WALL = 14f;
    static final int TOBOGGAN_GRACE = 6, TOBOGGAN_PLAYER = 20;

    /** Updraft: how far below heat is felt, the rise right over it, the sink where it gives out, how fast that is reached, the drift and the turn toward the look (radians a tick). */
    static final int UPDRAFT_DEPTH = 12;
    static final double UPDRAFT_RISE = 0.5, UPDRAFT_SINK = 0.08, UPDRAFT_ACCEL = 0.08, UPDRAFT_DRIFT = 0.12, UPDRAFT_TURN = 0.06;

    /** Kite: how fast it falls, the least and most speed, the share of speed kept each tick, and the turn toward the look (radians a tick). */
    static final double KITE_SINK = 0.08, KITE_LEAST = 0.25, KITE_MOST = 1.4, KITE_KEEP = 0.995, KITE_TURN = 0.07;

    /** Pendulum: how nearly a block must be above (the least height of it over the eyes, blocks). */
    static final double PENDULUM_ABOVE = 1.5;

    /** Zipline: reach of a plain line, the least length worth firing, ticks it stays, and ticks before one who left it may touch it again. */
    static final double ZIP_REACH = 32, ZIP_LEAST = 5;
    static final int ZIP_TICKS = 160, ZIP_AGAIN = 20;
    /** Zipline: how far under the line a rider's feet hang, how high over them the line starts, and how short of the end they are let off. */
    static final double ZIP_HANG = 2, ZIP_HIGH = 2.2, ZIP_END = 1;
    /** Zipline: a rider's least and most speed, and what each block a tick of steepness adds each tick. */
    static final double ZIP_SPEED = 0.35, ZIP_TOP = 1.3, ZIP_FALL = 0.06;

    /** Skim: the speed lost each tick on the water, ticks between two burns of thrust, and how far over the surface the feet are held. */
    static final double SKIM_KEEP = 0.992, SKIM_RIDE = 0.05, SKIM_TURN = 0.06;
    static final int SKIM_BURN_EVERY = 4;

    /** Ice line: how far round the feet water freezes, how far ahead, and the least and most ticks before a piece first tries to melt. */
    static final int ICE_ROUND = 1, ICE_AHEAD = 3, ICE_MELT_LEAST = 60, ICE_MELT_MOST = 120;

    /** Blast jump: the hardness of a boot's plate at which the sole takes all it can. */
    static final float BLAST_SOLE_BEST = 60f;
    /** Blast jump: the least and most share of the hurt the sole takes. */
    static final float BLAST_SHARE_LEAST = 0.5f, BLAST_SHARE_MOST = 0.9f;
    /** Blast jump: the rise for each square root of a block of strength, the most, the damage for each point of strength, and the reach. */
    static final double BLAST_UP = 0.55, BLAST_UP_MOST = 2, BLAST_REACH = 3;
    static final float BLAST_HURT = 3f;
    /** Blast jump: the strength of an explosive block, which carries no figure of its own. */
    static final float BLAST_BLOCK = 4f;

    /** Kickback: the least and most speed it throws. */
    static final double KICK_LEAST = 0.5, KICK_MOST = 2;

    /** Pole vault: the height for a weapon of no length, what each piece of haft adds, and the least forward speed. */
    static final double VAULT_BASE = 1, VAULT_PER_HAFT = 0.75, VAULT_LEAST = 0.35;

    /** Cling: how near a wall must be, the stamina spent each tick, and the slipperiness over which a face is too slick. */
    static final double CLING_NEAR = 0.35;
    static final float CLING_DRAIN = 0.4f, CLING_SLICK = 0.7f;

    /** Pinball: ticks it lasts, what each kick adds to the speed of the last, and the most. */
    static final int PINBALL_TICKS = 120;
    static final float PINBALL_STEP = 0.2f, PINBALL_MOST = 2f;

    /** Follow the blade: the furthest the weapon may be. */
    static final double FOLLOW_REACH = 64;

    /** Burrow: ticks under, speed, the drop and rise of ground it follows, how far from the end a body draws it, and who counts as above. */
    static final int BURROW_TICKS = 40;
    static final double BURROW_SPEED = 0.28, BURROW_SEEK = 5, BURROW_ABOVE = 1.6;
    /** Burrow: the share of a full blow a body thrown up takes, and how high it goes. */
    static final float BURROW_SHARE = 0.75f;
    static final double BURROW_THROW = 0.75;

    /** Rotor: ticks a turn, the share of a full blow a turn lands, reach, and the height band round the fighter. */
    static final int ROTOR_TURN = 8;
    static final float ROTOR_SHARE = 0.5f;
    static final double ROTOR_REACH = 3, ROTOR_BAND = 1.2;
    /** Rotor: how fast it sinks, the drift it settles to, the share of speed over it kept each tick, and the turn toward the look (radians a tick). */
    static final double ROTOR_SINK = 0.06, ROTOR_DRIFT = 0.18, ROTOR_KEEP = 0.97, ROTOR_TURN_RATE = 0.12;
}

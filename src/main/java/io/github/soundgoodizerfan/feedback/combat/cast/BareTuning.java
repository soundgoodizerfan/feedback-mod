// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/** Figures of the casts a cloak, a mirror finish and a shield open. STAND-INS, all of them. */
final class BareTuning {

    private BareTuning() {
    }

    /** Toro: the longest it is held, stamina a tick, the wear a pass costs the cloak, how long who ran past is blind (a player, less), and how near and how fast (blocks a tick) a body is that charges. */
    static final int TORO_TICKS = 40, TORO_WEAR = 2, TORO_BLIND = 40, TORO_BLIND_PLAYER = 20;
    static final float TORO_DRAIN = 0.25f;
    /** The farthest off a blow is still the body's own. */
    static final double TORO_BLOW = 6;
    static final double TORO_REACH = 2.4, TORO_CHARGE = 0.28;
    /** How far past the fighter a body is sent, the speed that covers a block on the ground, and the most of it. */
    static final double TORO_PAST = 2.5, TORO_PER_BLOCK = 0.46, TORO_TOP = 2;

    /** Empty Coat: how long it stands, how far off a creature falls for it, the ticks between two blows that wear it, and the damage in a point of wear. */
    static final int COAT_TICKS = 160, COAT_EVERY = 10;
    static final double COAT_REACH = 16;
    static final float COAT_DAMAGE_PER_WEAR = 2f;

    /** How long a piece a fighter left lying is theirs alone. */
    static final int CLAIM_TICKS = 1200;

    /** Sun Flash: how far a low sun and a high one reach, the least of a sun there must be, the half cone (cosine), how long it blinds a creature and a player, and how long the undead burn (seconds). */
    static final double FLASH_NEAR = 4, FLASH_FAR = 10, FLASH_CONE = 0.75;
    static final float FLASH_SUN = 0.05f, FLASH_BURN = 5f;
    static final int FLASH_BLIND = 40, FLASH_BLIND_PLAYER = 20;

    /**
     * Discus: damage of any shield, per Mu of it, the most, and the share a soft and the hardest rim make of it; its fall and its launch speed
     * against a thrown weapon's; the hardness that a springy shield comes off (iron plate, stone) and the least speed for it; how far off it finds
     * its second body, how fast it comes home, and the ticks after which it is only falling.
     */
    static final float DISCUS_HURT = 3f, DISCUS_PER_MU = 0.5f, DISCUS_MOST = 14f, DISCUS_SOFT = 0.75f, DISCUS_HARD = 1.35f;
    static final double DISCUS_GRAVITY = 0.02, DISCUS_FLING = 0.35, DISCUS_LEAST = 0.3, DISCUS_NEXT = 8;
    static final float DISCUS_OFF = 5f, DISCUS_HOME = 3f;
    static final int DISCUS_TICKS = 100;

    /** Snowplow: how long it lasts, how many bodies it takes, how far ahead and how far apart they ride, the share of the gap closed each tick, how far off one is lost, and what they fly off at against the ride. */
    static final int PLOW_TICKS = 80, PLOW_BODIES = 4;
    static final double PLOW_AHEAD = 0.9, PLOW_APART = 0.9, PLOW_PULL = 0.5, PLOW_LOST = 3, PLOW_OFF = 1.4, PLOW_OFF_LEAST = 0.5, PLOW_UP = 0.3;
}

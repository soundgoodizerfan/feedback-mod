// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

/**
 * Figures of the jewel casts, the ring's aimed act and the bangle's burst of an attuned stone. All stand-ins: the cost tier sets a
 * cast's base experience, wear and cooldown; the stone's acting level and size raise the experience; the band's width lowers the wear.
 */
final class JewelTuning {

    private JewelTuning() {
    }

    /** A cost tier: experience points, durability points and cooldown ticks at one acting level and the least stone. */
    enum Tier {
        LOW(3, 1, 120), MEDIUM(6, 2, 300), HIGH(12, 4, 600);

        final int xp, wear, cooldown;

        Tier(int xp, int wear, int cooldown) {
            this.xp = xp;
            this.wear = wear;
            this.cooldown = cooldown;
        }
    }

    /** Each acting level above the first adds this share to the experience cost; a full-size stone costs this much more than the least. */
    static final float XP_PER_LEVEL = 0.25f, XP_SIZE_SPREAD = 0.6f;
    /** Share of a cast's experience each bead rider adds, the acting level cap of a rider, and the strand's wear per cast it rides. */
    static final float RIDER_XP = 0.25f;
    static final int RIDER_LEVEL_MOST = 2, RIDER_WEAR = 1;
    /** Ticks a partly spent pool of charges waits unused before it refills. */
    static final int POOL_REFILL_TICKS = 600;
    /** How far a ring's aim reaches, in blocks, and the share of the look a creature must lie within. */
    static final double AIM_RANGE = 24;
    static final double AIM_DOT = 0.97;
    /** Radius of a burst at the first level, and what each level adds. */
    static final double BURST_RADIUS = 3, BURST_PER_LEVEL = 0.5;
    /** Work a cast's blow carries per acting level; a point of damage is {@code ParryTuning.WORK_PER_DAMAGE}. */
    static final float WORK_PER_LEVEL = 20f;
    /** Seconds an effect of a cast lasts at the first level, and what each level adds. */
    static final float SECONDS = 4, SECONDS_PER_LEVEL = 2;
    /** The amulet's held casts: ticks of hold for a full charge, the levels a full charge adds, ticks between a channel's pulses, the share of a cast's experience a pulse costs, and the pulses that wear the curio as much as one cast. STAND-INS. */
    static final int AMULET_CHARGE_TICKS = 40, AMULET_LEVEL_BONUS = 2, CHANNEL_PULSE = 10, CHANNEL_PULSES_PER_CAST = 4;
    static final float CHANNEL_XP_SHARE = 0.25f;
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.kick;

/**
 * The kick's figures. Every number is a placeholder to be felt in play. Ticks are server ticks (20 a
 * second); impact is work, the unit the parry's stagger already reads ({@code ParryTuning}).
 */
public final class KickTuning {

    /** Blocks from the kicker's waist the foot reaches, and the grace added round the target's box. */
    public static final double REACH = 1.6, GRACE = 0.3;
    /** Height of the foot's line above the kicker's feet: a kick goes low, under a raised shield's face. */
    public static final double WAIST = 0.9;
    /** Ticks before the next kick (and before a parry or roll: it shares the roll's cooldown slot). */
    public static final int COOLDOWN = 30;
    /** Ticks the foot is out (the leg pose, and the phase {@code KICK}); the rest of {@link #COOLDOWN} follows as idle cooldown. */
    public static final int SWING = 7;
    /** Stamina one kick spends; hunger is paid when it refills ({@code Stamina.EXHAUSTION_PER_POINT}). */
    public static final float STAMINA = 15f;

    /** Charged kick: ticks to a full draw, and the longest a winding can be held before the phase itself runs out. */
    public static final int CHARGE_TICKS = 30, CHARGE_LIMIT = 600;
    /** Charged kick: stamina a held tick drains, on top of {@link #STAMINA} taken as the winding starts. */
    public static final float CHARGE_DRAIN = 0.8f;
    /** Charged kick: share of walking speed lost while winding. */
    public static final double CHARGE_SLOW = 0.7;
    /** Charged kick: what a full draw adds to the work and damage (1 doubles them) and to the recoil, and its knockback ceiling. */
    public static final float CHARGE_POWER = 1f, CHARGE_RECOIL = 0.5f, CHARGE_KNOCK_MAX = 2.4f;

    /** Damage of the foot itself. Low on purpose: the kick is for position, not killing. */
    public static final float DAMAGE = 2f;
    /** Work the kick carries per Mu of the kicker's own stand-in mass (gear included, so a heavier kicker kicks harder). */
    public static final float WORK_PER_KICKER_MU = 1f;

    /** Boot: work the kick carries per Mu of the boot, far more than a Mu of body, since the foot is what moves. */
    public static final float WORK_PER_BOOT_MU = 6f;
    /** Boot: the hardness (St) at which a boot turns half of its added work into damage. */
    public static final float BOOT_HARDNESS_HALF = 8f;
    /** Foot: hardness (St) of a bare or spent-booted foot. */
    public static final float FOOT_HARDNESS = 0.5f;
    /** Foot: share of the kick's damage-equivalent work that hurts the kicker against something endlessly harder than the boot. */
    public static final float FOOT_DAMAGE_SHARE = 0.2f;
    /** Boot wear: a point once what is struck reaches this share of the boot's hardness, and another past all of it. */
    public static final float BOOT_WEAR_FROM = 0.5f;
    /** What is struck: St per point of a block's breaking hardness, and the most a block counts for. */
    public static final float ST_PER_BLOCK_HARDNESS = 4f, BLOCK_HARDNESS_MAX = 100f;
    /** What is struck: hardness (St) of a hard-bodied creature, and per armor point of a piece whose material is unknown. */
    public static final float HARD_BODY_HARDNESS = 10f, UNKNOWN_HARDNESS_PER_ARMOUR = 1.5f;

    /** Knockback strength per J/Mu of impact over the target's mass, within the bounds below. A 100 J kick on an 84 Mu zombie is about 0.6. */
    public static final float KNOCK_PER_SPECIFIC_IMPACT = 0.5f;
    public static final float KNOCK_MIN = 0.15f, KNOCK_MAX = 1.6f;
    /** A kick on a free target staggers it only if the unclamped stagger comes to at least this many ticks (a golem shrugs it off). */
    public static final float STAGGER_MIN_RAW = 10f;

    /** Ticks a broken guard stays down, per J/Mu of impact over the target's mass, within the bounds. */
    public static final float DISABLE_PER_SPECIFIC_IMPACT = 60f;
    public static final int DISABLE_MIN = 20, DISABLE_MAX = 100;
    /** A broken guard always staggers for at least this long. */
    public static final int GUARD_STAGGER_MIN = 10;

    /** Impact: work per Mu of a launched body per (block per tick) squared it carries into what it meets. */
    public static final float IMPACT_WORK_PER_MU_SPEED2 = 2f;
    /** Impact: blocks per tick under which a launched body only bumps; also the speed under which it stops being watched. */
    public static final double IMPACT_MIN_SPEED = 0.25;
    /** Impact: share of a collision's work that becomes damage, and the least damage (hp) that is dealt at all. */
    public static final float IMPACT_DAMAGE_EFFICIENCY = 0.4f, IMPACT_MIN_DAMAGE = 0.5f;
    /** Impact: blocks ahead of its box a block counts as met, and the height of step a body passes over. */
    public static final double IMPACT_TOUCH = 0.08, IMPACT_STEP_OVER = 0.6;
    /** Impact: blocks added round a flying body's path when looking for creatures in it, and the pop the one struck takes. */
    public static final double BODY_GRACE = 0.15, BODY_POP = 0.15;
    /** Flight: longest a launched body is watched, ticks; a step longer than this in one tick is a teleport. */
    public static final int FLIGHT_MAX_TICKS = 40;
    public static final double FLIGHT_MAX_STEP = 6.0;
    /** Flight, a player's body: blocks in a tick under which no movement has arrived, and the speed it is then taken to keep. */
    public static final double FLIGHT_STILL_STEP = 0.02, FLIGHT_DRAG = 0.91;
    /** Recoil: blocks per tick a kick into a wall throws the kicker back, and the lift it gives. A creature takes its share. */
    public static final double RECOIL_SPEED = 0.6, RECOIL_LIFT = 0.25;
    /** Recoil: how many times the kicker's own mass (armour counted) a creature must be before it throws the kicker back. */
    public static final float RECOIL_MASS_RATIO = 1.5f;
    /** Dust ring: work per particle, and the fewest and most particles in a ring. */
    public static final float RING_WORK_PER_PARTICLE = 5f;
    public static final int RING_MIN = 8, RING_MAX = 48;
    /** Dust ring: speed its dust flies out, blocks per tick, at no work, per point of work, and at most. */
    public static final double RING_SPEED = 0.06, RING_SPEED_PER_WORK = 0.0015, RING_SPEED_MAX = 0.5;
    /** Dust trail: work left in a flying body per particle a tick (under one, none), and the most a tick. */
    public static final float TRAIL_WORK_PER_PARTICLE = 12f;
    public static final int TRAIL_MAX = 8;
    /** Tumble: blocks per tick at launch from which a body is drawn spinning. */
    public static final double TUMBLE_MIN_SPEED = 1.0;
    /** Tumble: degrees a tick per block per tick of launch speed, and the slowest and fastest spin. */
    public static final float TUMBLE_DEG_PER_SPEED = 22f, TUMBLE_MIN_DEG = 18f, TUMBLE_MAX_DEG = 36f;
    /** Wall Smash: work each Mu of the target's worn armour adds to the stagger when it meets the wall (the armour is carried into it). */
    public static final float WALL_JOULES_PER_ARMOUR_MU = 3f;
    /** Breach Kick: ticks a knocked-down target stays down, the upward pop it takes, and its speed lost while down (all of it). */
    public static final int DOWN_TICKS = 50;
    public static final double DOWN_POP = 0.3, DOWN_SLOW = 1.0;

    /** Carry: a target heavier than the kicker by more than this factor (BodyMass plus armour) bounces the kicker off instead. */
    public static final float CARRY_MASS_RATIO = 2f;
    /** Carry: blocks per tick the kicker rebounds from a too-heavy target. */
    public static final double CARRY_REBOUND = 0.45;
    /** Carry: ticks the longest carry lasts before it lets go. */
    public static final int CARRY_MAX_TICKS = 80;
    /** Carry: the target is let go when farther than this from where it should hang, blocks. */
    public static final double CARRY_BREAK_DISTANCE = 3.0;
    /** Carry: blocks per tick the most a lagging target is pulled back to the kicker. */
    public static final double CARRY_MAX_PULL = 1.5;
    /** Carry: one hit on the kicker of at least this much damage (hp) knocks the target loose. */
    public static final float CARRY_BREAK_DAMAGE = 4f;
    /** Carry: least ticks the target stays staggered after the carry ends. */
    public static final int CARRY_STAGGER_MIN = 20;

    private KickTuning() {
    }
}

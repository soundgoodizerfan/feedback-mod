// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.parry;

import io.github.soundgoodizerfan.feedback.core.unit.Work;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.util.Mth;

/**
 * Every figure of the parry, and the one curve that turns a weapon into a window (implementation plan
 * 2.2, section 5). Ticks are server ticks.
 *
 * <p>The curve. A weapon's <i>heft</i> is its baked mass, lengthened by its reach:
 * {@code heft = MASS * (1 + HEFT_REACH * REACH)}. Heft runs from {@link #HEFT_LIGHT} (a dagger) to
 * {@link #HEFT_HEAVY} (a greatsword) as a fraction {@code u}, and both figures are linear in it. The
 * ruling is that heavy and long is a <i>wide window and a huge lockout</i>: a long heavy blade sweeps
 * across a lot of angle, so it meets a blow for longer, and is slow to bring back when it misses. A
 * dagger is a sliver of a chance and cheap to miss with. All of this is placeholder until played.
 */
public final class ParryTuning {

    /** How much a block of extra reach adds to heft, as a fraction of mass. */
    public static final float HEFT_REACH = 0.5f;
    /** Heft at or below which a weapon gets the light figures (a dagger), and at or above the heavy ones (a greatsword). */
    public static final float HEFT_LIGHT = 0.5f, HEFT_HEAVY = 6f;

    /**
     * Active window, ticks: light end and heavy end (a dagger 3, a greatsword 7, so a middling blade is 5). Tightened
     * from 4 and 12 on the author's ruling (2026-10-24): a loose window was part of why a parry did not feel good.
     */
    public static final int WINDOW_LIGHT = 3, WINDOW_HEAVY = 7;
    /** Recovery lockout after the window, ticks (dagger about 10, greatsword about 35). */
    public static final int RECOVERY_LIGHT = 10, RECOVERY_HEAVY = 35;
    /** Most ticks the server adds to the window for the presser's latency. Never more, so ping cannot buy a parry (2, against a window of 3 to 7). */
    public static final int PING_CAP = 2;

    /** Half-angle of the frontal cone, degrees: a point (near 0 balance) and a head-heavy weapon (near 1). */
    public static final float CONE_MIN_DEG = 35f, CONE_BALANCE_DEG = 55f;
    /** A shield's face is wide whatever its balance. */
    public static final float CONE_SHIELD_DEG = 75f;

    /**
     * STAND-IN: a living thing's mass in Mu, its bounding-box volume (blocks cubed) times this. A player's
     * box is 0.6 x 1.8 x 0.6 = 0.65 and weighs about 80, which is where 120 comes from. Real mobs have no
     * mass figure yet; this is the flagged exception for mobs (plan section 5, item 18).
     */
    public static final float BBOX_DENSITY = 120f;
    /** Share of {@link #BBOX_DENSITY} an undead body keeps: same frame, less matter, it is decomposing. */
    public static final float UNDEAD_DENSITY_SHARE = 0.5f;
    /** A player's mass in Mu, rounded up from what the box gives (a person is heavier than a box of the same size). */
    public static final float PLAYER_MASS = 85f;
    /** Work an unarmed or unfigured blow carries per point of damage, for an attacker with no baked IMPACT. */
    public static final float WORK_PER_DAMAGE = 10f;
    /** Stagger ticks per work of impact over the attacker's mass (J/Mu), within the bounds below. */
    public static final float STAGGER_PER_SPECIFIC_IMPACT = 16f;
    public static final int STAGGER_MIN = 4, STAGGER_MAX = 40;
    /** Fraction of walking speed lost while staggered. */
    public static final double STAGGER_SLOW = 0.6;

    /** Work of blow the parrying weapon takes per Mu of its own mass before it is over its build. */
    public static final float RATING_PER_MU = 60f;
    /** Wear points a clean parry costs, and extra per whole multiple of its rating a heavier blow is over by. */
    public static final int WEAR_CLEAN = 1, WEAR_PER_OVER = 4;

    /** A redirected projectile's speed over its incoming speed, and its inaccuracy (vanilla bow is 1). */
    public static final float REDIRECT_SPEED = 1.5f, REDIRECT_INACCURACY = 2f;

    /** Technique id the Feedbacker grants: a parry that punches any projectile back. */
    public static final net.minecraft.resources.ResourceLocation PUNCH_PROJECTILES = Feedback.id("punch_projectiles");
    /** The Feedbacker's window and recovery, ticks, and the half-angle of its cone (a bare fist: no weapon heft to read). */
    public static final int FEEDBACKER_WINDOW = 5, FEEDBACKER_RECOVERY = 20;
    public static final float FEEDBACKER_CONE_DEG = 75f;
    /** A punched projectile's speed over its incoming speed (a plain parry turns it at {@link #REDIRECT_SPEED}). */
    public static final float FEEDBACKER_SPEED = 2.5f;
    /**
     * Impulse (Mu blocks/tick; STAND-IN projectile mass as for {@link #BBOX_DENSITY}) the gauntlet's joints take
     * before they are over their build, times 1 plus the worn gear's joint share. An arrow is about 45, a ghast
     * fireball about 120 to 150, a heavier body far over.
     */
    public static final float FEEDBACKER_RATING = 150f;
    /** Wear per punch: extra per whole rating of impulse (on top of {@link #WEAR_CLEAN}), and the wreck when over the rating. */
    public static final int FEEDBACKER_WEAR_PER_RATING = 12, FEEDBACKER_WRECK_WEAR = 150;

    /** Technique id the deflector bracer grants: a parry that turns any {@code #feedback:magic} damage, whatever mod it comes from. */
    public static final net.minecraft.resources.ResourceLocation MAGIC_DEFLECT = Feedback.id("magic_deflect");
    /** The deflector's window ticks and recovery (a bare arm, so the shell decides how long it holds) and the half-angle of its cone. */
    public static final int DEFLECT_WINDOW_MAX = 8, DEFLECT_RECOVERY = 24;
    public static final float DEFLECT_CONE_DEG = 80f;
    /**
     * A shell's attunement capacity summed over all fourteen sides of the seven elements, at and above which magic takes hold of it and it
     * deflects nothing; at {@code DEFLECT_CAPACITY_FULL} or less it gives the whole window. Capacity is how much magic a material lets form in it ({@code AttunementField.capacity}); a shell where none can
     * form turns a spell, and the window falls off linearly with the capacity it does hold.
     */
    public static final int DEFLECT_CAPACITY_FULL = 250, DEFLECT_CAPACITY_CEILING = 400;
    /** Wear per deflected spell: the blow's damage times this, on top of {@link #WEAR_CLEAN} (a spell that cannot be turned, a beam, wears more). */
    public static final int DEFLECT_WEAR_PER_DAMAGE = 3;

    private ParryTuning() {
    }

    /** STAND-IN mass of a living thing, Mu: bounding-box volume times {@link #BBOX_DENSITY}. Shared by the parry and the gun bludgeon. A worn back piece adds its mass (a heavier body staggers shorter). */
    public static float standInMass(net.minecraft.world.entity.LivingEntity who) {
        return io.github.soundgoodizerfan.feedback.combat.tether.BodyMass.of(who)
                + io.github.soundgoodizerfan.feedback.combat.gear.CombatGear.of(who).mass();
    }

    /** Riposte (skill unlock): ticks after a landed parry in which the parrier's next strike is boosted, and the damage multiplier. */
    public static final int RIPOSTE_TICKS = 30;
    public static final float RIPOSTE_MULT = 1.5f;

    /** Last Stand: the health line (hit points, 3 hearts) at or under which a hit arms it, and ticks the armed window lasts. */
    public static final float LAST_STAND_HEALTH = 6f;
    public static final int LAST_STAND_TICKS = 100;

    /** Unclamped stagger ticks of a blow of {@code impact} work on a body of {@code mass} Mu. */
    public static float rawStaggerTicks(float impact, float mass) {
        return impact / mass * STAGGER_PER_SPECIFIC_IMPACT;
    }

    /** Stagger ticks the parry delivers: the raw figure within the bounds. */
    public static int staggerTicks(Work impact, float mass) {
        return Mth.clamp(Math.round(rawStaggerTicks(impact.value(), mass)), STAGGER_MIN, STAGGER_MAX);
    }

    /** Where in the light-to-heavy range a weapon's heft sits, 0 to 1. */
    public static float heaviness(float mass, float reach) {
        return Mth.clamp((mass * (1 + HEFT_REACH * Math.max(0f, reach)) - HEFT_LIGHT) / (HEFT_HEAVY - HEFT_LIGHT), 0f, 1f);
    }

    public static int window(float heaviness) {
        return Math.round(Mth.lerp(heaviness, WINDOW_LIGHT, WINDOW_HEAVY));
    }

    public static int recovery(float heaviness) {
        return Math.round(Mth.lerp(heaviness, RECOVERY_LIGHT, RECOVERY_HEAVY));
    }

    public static float coneHalfDegrees(float balance) {
        return CONE_MIN_DEG + CONE_BALANCE_DEG * Mth.clamp(balance, 0f, 1f);
    }

    /** What a melee weapon of this mass, reach and balance makes of a parry: the one reading the runtime and the Blueprint Table both use. */
    public record Profile(int window, int recovery, float coneHalfDeg, float rating) {
    }

    public static Profile profile(float mass, float reach, float balance) {
        float heaviness = heaviness(mass, reach);
        return new Profile(window(heaviness), recovery(heaviness), coneHalfDegrees(balance), rating(mass));
    }

    /** A staff is held at its middle, so its cone is a well-balanced weapon's; its heaviness counts reach from this rod length. */
    static final float STAFF_BALANCE = 0.25f, STAFF_NOMINAL_CM = 120f;

    /** The Work a parry takes clean from a weapon of {@code mass} Mu before it wears (the weapon's rating). */
    public static float rating(float mass) {
        return mass * RATING_PER_MU;
    }
}

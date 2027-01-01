// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.gear;

/**
 * Every figure of combat gear (implementation plan 2.8). Philosophy 15: difficulty stays flat, so gear
 * narrows the ratio of window to enemy speed and never makes a parry free -- hence a cap on each sum
 * ({@code MAX_*}), whatever is worn and however good the material. All placeholder until played.
 *
 * <p>A material's quality is a saturating curve {@code x / (x + half)}: copper (hardness 1) is a tenth
 * of the way, iron (6) four-tenths, steel (15) two-thirds, diamond (100) nearly all of it. A
 * better material always helps and never runs off the scale.
 */
public final class GearTuning {

    /**
     * Half-point of the curves: the hardness, yield strength, toughness and density at which a material is half-way. Read the first
     * three through {@code ModularBake.hard}, {@code strong} and {@code tough}.
     */
    public static final float HARDNESS_HALF = 8f, STRENGTH_HALF = 8f, TOUGHNESS_HALF = 30f, DENSITY_HALF = 8f;

    /** Bracer: ticks of parry window a perfect shell adds, and the share of a blow it takes off the weapon's joint. */
    public static final float BRACER_WINDOW = 2f, BRACER_JOINT = 0.5f;
    /** Belt: share of the roll's speed a perfectly light buckle adds, ticks a perfect strap shaves off the recovery, ticks of i-frame a perfect buckle adds. */
    public static final float SASH_DISTANCE = 0.2f, SASH_RECOVERY = 4f, SASH_I_FRAMES = 1f;

    /**
     * The body's load: Mu of worn gear (armour and every curio, by its real mass) the body carries free, the share of walking speed
     * each Mu past that costs, and the most the load can slow the wearer. One rule for every slot.
     */
    public static final float LOAD_FREE_MU = 32f, LOAD_SLOW_PER_MU = 0.002f, LOAD_SLOW_MAX = 0.6f;
    /**
     * Mass on the arm and hand: share of attack speed each Mu m (a worn mass times its lever, metres from the trunk) costs, and the most
     * arm gear can cost. A glove plate of 1 Mu at the hand (0.6 m) costs about 8%.
     */
    public static final float ARM_DRAG_PER_MU_M = 0.13f, ARM_DRAG_MAX = 0.4f;

    /** Metacarpal plate: damage a perfectly hard, perfectly dense plate adds to a barehanded swing (a bare fist deals 1). */
    public static final float GLOVE_FIST = 6f;
    /** Metacarpal plate: armour points a perfectly hard plate adds (a vanilla iron chestplate is 6). */
    public static final float GLOVE_ARMOUR = 2f;
    /** Any hand's grip on any material: the sliding friction of half a perfect hold. Invented. */
    public static final float GRIP_FRICTION_HALF = 0.5f;
    /** The friction taken for a material whose file states none, everywhere ({@code ModularBake.friction}): a middling one. */
    public static final float FRICTION_FALLBACK = 0.5f;
    /** Glove grip: the share a lining gives (the body gives the rest). Invented. */
    public static final float GLOVE_LINING_GRIP_SHARE = 0.3f;
    /** Glove cuff: share of a plate's armour a forearm cuff of the same hardness adds per Mu. Invented. */
    public static final float GLOVE_CUFF_ARMOUR_PER_MU = 0.5f;
    /** Glove pad: share of its softness a lining's padding gives, and the pad a plate of full drag takes back. Invented. */
    public static final float GLOVE_PAD_SOFT = 1f, GLOVE_PAD_DRAG_TAKEN = 1.5f;

    /** Wear a worn piece takes each time its wearer uses a cast they have only from it ({@code Skills.lender}). */
    public static final int LENT_WEAR = 3;

    /** The most worn gear may add, whatever the slots hold. */
    public static final float MAX_WINDOW = 2f, MAX_JOINT = 0.5f, MAX_ROLL_DISTANCE = 0.2f,
            MAX_RECOVERY_SHAVE = 4f, MAX_I_FRAMES = 1f, MAX_FIST = 6f;

    private GearTuning() {
    }

    /** {@code x / (x + half)}: 0 at nothing, one half at {@code half}, approaching 1. */
    public static float saturate(float x, float half) {
        return x <= 0 ? 0f : x / (x + half);
    }
}

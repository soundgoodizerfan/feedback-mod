// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.process.Deformation;
import io.github.soundgoodizerfan.feedback.process.Material;

/**
 * Bench work by hand on one hot piece (the smithing table and the anvil): one pull, then charged blows. The pure half, shared by the screen and
 * the server so the player is never told something the server then undoes.
 *
 * <ul>
 *   <li><b>The pull</b> is one click when the stock's glow sits in its working window; the hotter inside the window the better. A metal with
 *       no window (copper) is worked cold and has no pull.</li>
 *   <li><b>A blow</b> is held to charge and released. Its St runs from the hammer's tap to its heavy swing, and what lands is the one rule
 *       ({@link Deformation#landed}: St over hardness). The metal has a sweet spot ({@link #sweet}); the further a blow is from it, light or
 *       heavy, the worse it grades.</li>
 *   <li><b>Quality only.</b> A session never refuses and never ruins: the grade moves the as-built noise of a part ({@link #spread}); a
 *       stock form lives with the work its blows actually put in (the deformation table carries any surplus into the next form).</li>
 *   <li><b>Heat is the clock.</b> The piece cools on the item curve; a blow struck outside the window lands nothing and wears the hammer.
 *       A firm clamp wicks heat away ({@link Setup#cooling}).</li>
 * </ul>
 */
public final class WorkSession {

    private WorkSession() {
    }

    /** Most blows one session asks for; beyond it the hammer is too weak for the metal. */
    public static final int MAX_BLOWS = 30;
    /** The share of a blow's grade that is the blows and the share the pull adds on top (pull 0 still keeps the lower share). */
    public static final float PULL_LOW = 0.6f, PULL_SPAN = 0.4f;
    /** The sweet spot is never under this charge, and sits this far over the charge that first lands on the metal. */
    public static final float SWEET_FLOOR = 0.6f, SWEET_ABOVE_LANDING = 0.2f;
    /** Charge (0 to 1) either side of the sweet spot where a blow grades to zero. */
    public static final float SWEET_REACH = 0.45f;
    /** Longest a held charge counts, in ticks: a full charge takes this long. */
    public static final int CHARGE_TICKS = 24;
    /** What an Auto session grades: a sloppy job, a little worse than the middle of what play can reach. */
    public static final float AUTO_GRADE = 0.35f;
    /** Ticks an Auto session shows per item worked, at least {@link #AUTO_MIN_TICKS}. */
    public static final int AUTO_TICKS_PER_ITEM = 6, AUTO_MIN_TICKS = 30, AUTO_MAX_TICKS = 100;

    /** One blow the player struck: the tick it was released and its charge, 0 to {@link #FULL}. */
    public record Blow(int tick, int charge) { }

    public static final int FULL = 100;

    /**
     * What a session works.
     *
     * @param material    the stock's material: hardness and working window.
     * @param strikes     the hammer's tap and heavy St.
     * @param temperature the stock's coldest piece at the start, in Tu.
     * @param hold        a Hearth's holding heat, in Tu, or 0.
     * @param wobble      the share of a blow lost to a piece that shifts (the clamp).
     * @param cooling     how fast the stock cools against loose air: 1 loose, above 1 clamped.
     */
    public record Setup(Material material, ForgeRhythm.Strikes strikes, float temperature, float hold, float wobble, float cooling) { }

    /** What a session came to. {@code grade} is 0 to 1; {@code wu} the work that landed; {@code wasted} the blows that landed nothing. */
    public record Result(float grade, int wu, int landed, int wasted, float pull) { }

    /** The clamp pick: 0 loose (the piece shifts a share of each blow), 1 firm (it holds, and wicks heat away). */
    public static float wobble(int clamp) {
        return clamp == 1 ? ModularTuning.CLAMP_FIRM_WOBBLE : ModularTuning.CLAMP_LOOSE_WOBBLE;
    }

    public static float cooling(int clamp) {
        return clamp == 1 ? ModularTuning.CLAMP_FIRM_COOLING : 1f;
    }

    /** The charge (0 to 1) at which a blow suits {@code setup}'s metal: a firm swing, a little past the least that lands on it. */
    public static float sweet(Setup setup) {
        float tap = setup.strikes().tap().value(), heavy = setup.strikes().heavy().value();
        if (heavy <= tap)
            return 1f;
        float lands = Math.max(0f, (setup.material().hardness().value() - tap) / (heavy - tap));
        return Math.min(0.9f, Math.max(SWEET_FLOOR, lands + SWEET_ABOVE_LANDING));
    }

    /** The St of a blow charged to {@code charge} (0 to {@link #FULL}). */
    public static float strength(Setup setup, int charge) {
        float tap = setup.strikes().tap().value(), heavy = setup.strikes().heavy().value();
        return (tap + (heavy - tap) * Math.max(0, Math.min(FULL, charge)) / FULL) * (1f - setup.wobble());
    }

    /** The Wu a blow of {@code charge} lands on this metal: the one rule, with the clamp's wobble taken off. */
    public static int landed(Setup setup, int charge) {
        return Deformation.landed(new io.github.soundgoodizerfan.feedback.core.unit.St(strength(setup, charge)), setup.material().hardness());
    }

    /** The work a blow of {@code charge} puts into this metal: St over hardness, none if the blow is under the hardness (the digest's rule, not rounded). */
    public static float work(Setup setup, int charge) {
        float st = strength(setup, charge), hardness = setup.material().hardness().value();
        return st < hardness ? 0f : st / hardness;
    }

    /** Whether the stock has a working window to pull in. */
    public static boolean hot(Material material) {
        return material.minTemperature().value() > 0;
    }

    /** The stock's temperature {@code tick} ticks after the start, in Tu, never under what a Hearth holds. */
    public static float temperatureAt(Setup setup, int tick) {
        float rate = setup.material().looseCooling().tuPerTick() * setup.cooling();
        return Math.max(setup.hold(), setup.temperature() - rate * tick);
    }

    /** Whether a blow at {@code tick} lands: the stock is inside its window then. A cold-working metal always is. */
    public static boolean live(Setup setup, int tick) {
        if (!hot(setup.material()))
            return true;
        float t = temperatureAt(setup, tick);
        return t >= setup.material().minTemperature().value() && t <= setup.material().maxTemperature().value();
    }

    /** How well a pull at {@code tick} found the window: 1 at the top of it, 0 at the bottom, 0 over it (burning) or under it. */
    public static float pullGrade(Setup setup, int tick) {
        Material m = setup.material();
        if (!hot(m))
            return 1f;
        float t = temperatureAt(setup, tick), min = m.minTemperature().value(), max = m.maxTemperature().value();
        if (t < min || t > max || max <= min)
            return 0f;
        return (t - min) / (max - min);
    }

    /** One blow's grade: 1 on the sweet spot, falling to 0 at {@link #SWEET_REACH} either side. */
    public static float blowGrade(Setup setup, int charge) {
        return Math.max(0f, 1f - Math.abs(charge / (float) FULL - sweet(setup)) / SWEET_REACH);
    }

    /**
     * Replay a session: the pull (a tick, or negative for none) and the blows. A blow out of the window lands nothing. The grade is the
     * mean of the blows' grades, lifted by the pull; a cold-working metal's pull counts as perfect.
     */
    public static Result replay(Setup setup, int pullTick, List<Blow> blows) {
        float pull = hot(setup.material()) ? (pullTick < 0 ? 0f : pullGrade(setup, pullTick)) : 1f;
        int start = Math.max(0, pullTick);
        float work = 0;
        int landed = 0, wasted = 0;
        float sum = 0;
        for (Blow b : blows) {
            int at = start + b.tick();
            float got = live(setup, at) ? work(setup, b.charge()) : 0f;
            if (got > 0) {
                work += got;
                landed++;
            } else
                wasted++;
            sum += blowGrade(setup, b.charge());
        }
        float mean = blows.isEmpty() ? 0f : sum / blows.size();
        return new Result(Math.min(1f, mean * (PULL_LOW + PULL_SPAN * pull)), Math.round(work), landed, wasted, pull);
    }

    /** The as-built spread a grade earns: the best play reaches {@link ModularTuning#AXIS_ERROR_BEST}, the worst {@link ModularTuning#AXIS_ERROR_SLOPPY}. */
    public static float spread(float grade) {
        float g = Math.max(0f, Math.min(1f, grade));
        return ModularTuning.AXIS_ERROR_SLOPPY + (ModularTuning.AXIS_ERROR_BEST - ModularTuning.AXIS_ERROR_SLOPPY) * g;
    }

    /** How many blows a part of {@code cells} cells asks for. */
    public static int partBlows(int cells) {
        return Math.max(3, Math.min(MAX_BLOWS, 2 + (cells + 1) / 2));
    }

    /** How many blows turning a piece through {@code entry} asks for at the sweet spot; over {@link #MAX_BLOWS} the hammer is too weak. */
    public static int stockBlows(Setup setup, Deformation entry) {
        float per = Math.max(0.5f, work(setup, Math.round(sweet(setup) * FULL)));
        return (int) Math.ceil(entry.work() / per);
    }

    /** Ticks an Auto session of {@code count} items plays for on the screen, and the least the server accepts. */
    public static int autoTicks(int count) {
        return Math.max(AUTO_MIN_TICKS, Math.min(AUTO_MAX_TICKS, AUTO_TICKS_PER_ITEM * count));
    }
}

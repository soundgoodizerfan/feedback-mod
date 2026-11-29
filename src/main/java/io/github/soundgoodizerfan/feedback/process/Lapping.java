// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

/**
 * Lapping a lens by hand with grit: the pure model shared by the screen and the server. The hand sweeps the lens in circles; a lens
 * comes out true when every part of its face was worked as much as every other, and scratched when one side was ground and another left.
 * So the sample is how long the tip dwelt in each of {@link #SECTORS} sectors of the face; the grade is how even they are, and how much work was done.
 *
 * <p>Material drives the feel: the grit's hardness against the lens's, times its abrasiveness, is the {@link #bite} per tick. A hard lens
 * or a soft grit needs more ticks of work to bring the same polish; nothing wins everywhere, a hard grit on a soft lens is quick but there is
 * no slack to hide an uneven hand in (the same dwell spread costs the same evenness, but the work done comes sooner).
 */
public final class Lapping {

    public static final int SECTORS = 8;
    /** Ticks of full-bite sweep that bring a lens from rough to true. Placeholder. */
    public static final float WORK_TICKS = 160f;
    /** The polish a lens has before anyone laps it: ground to shape, not worked to a figure. Placeholder. */
    public static final float RAW_POLISH = 0.5f;
    /** The most ticks one lapping can run, which bounds the samples. */
    public static final int MAX_TICKS = 600;

    private Lapping() {
    }

    /** Work per tick of sweep: the grit's hardness over grit plus lens, times the grit's abrasiveness. 0 for a grit that does not abrade. */
    public static float bite(Material lens, Material grit) {
        float abrasive = grit.mechanical().abrasiveness().orElse(0f);
        float g = grit.hardness().value(), l = lens.hardness().value();
        return abrasive <= 0f || g + l <= 0f ? 0f : Math.min(1f, abrasive * g / (g + l));
    }

    /** Whether the stuff can lap at all: it abrades. */
    public static boolean abrades(Material grit) {
        return grit.mechanical().abrasiveness().orElse(0f) > 0f;
    }

    /** How even the sweep was, 0 (all in one sector) to 1 (every sector worked the same). */
    public static float evenness(int[] sectors) {
        long total = 0;
        for (int d : sectors)
            total += d;
        if (total <= 0)
            return 0f;
        float mean = total / (float) sectors.length, off = 0f;
        for (int d : sectors)
            off += Math.abs(d - mean);
        return Math.max(0f, 1f - off / (2f * (total - mean)));
    }

    /**
     * The polish after a lapping: a lens moves toward true by the work done times how far past an even half the sweep was, and toward scratched
     * when the sweep was lopsided. Never outside 0..1.
     */
    public static float polish(float before, int[] sectors, float bite) {
        long total = 0;
        for (int d : sectors)
            total += d;
        float work = Math.min(1f, total * bite / WORK_TICKS);
        float skill = (evenness(sectors) - 0.5f) * 2f;
        float gain = work * skill;
        float after = gain >= 0f ? before + (1f - before) * gain : before + before * gain;
        return Math.max(0f, Math.min(1f, after));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import java.util.List;

import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.util.RandomSource;

/**
 * The woodworking table's and the stonecutter's work sessions, the pure half shared by the screen and the server (the metal bench's is
 * {@link WorkSession}). Both only move quality: the grade sets the as-built spread of a part ({@link WorkSession#spread}) and nothing refuses.
 *
 * <ul>
 *   <li><b>Swing</b> (an axe at the woodworking table): ghost cut lines lie across the wood; the player charges a swing, aims along the wood and
 *       lets go. The higher the charge the more the landing wanders from the aim ({@link #offset}, seeded so the server lands the same blow), and a
 *       swing too light for the wood does not cut through ({@link #need}). Graded by how close each swing lands to its line.</li>
 *   <li><b>Drag</b> (a saw, at the woodworking table or the stonecutter): the piece is drawn through the blade along a guide; the grade is how
 *       steady the hand was, off the line and in pace. Harder stock narrows the line it forgives.</li>
 * </ul>
 */
public final class CutGames {

    private CutGames() {
    }

    /** The board is this many units across (a position is 0 to this). */
    public static final int BOARD = 1000;
    /** A swing this many units from its line grades zero. */
    public static final int REACH = 110;
    /** The most a full charge wanders a landing, in units. */
    public static final int WOBBLE_MAX = 45;
    /** Full charge, as the metal bench's {@link WorkSession#FULL}. */
    public static final int FULL = WorkSession.FULL;
    /** Most swings one session asks for. */
    public static final int MAX_SWINGS = 6;
    /** Drag: a sample is taken this often, in ticks, and a drag runs at most {@link #DRAG_MAX_SAMPLES} samples. */
    public static final int DRAG_SAMPLE_TICKS = 2, DRAG_MAX_SAMPLES = 60;
    /** Drag: a guide line within this many pixels either side, at its widest and its narrowest (the hardest stone). */
    public static final int LATERAL_WIDE = 40, LATERAL_NARROW = 12;

    /** How many swings a part of {@code cells} cells asks for. */
    public static int swings(int cells) {
        return Math.max(2, Math.min(MAX_SWINGS, 1 + (cells + 1) / 2));
    }

    /** Where ghost line {@code i} of {@code n} lies: evenly spread, jittered by the seed, never at an edge. */
    public static int line(long seed, int i, int n) {
        RandomSource random = RandomSource.create(seed * 31L + i);
        int slot = (BOARD - 200) / Math.max(1, n);
        return 100 + slot * i + slot / 2 + random.nextInt(slot / 2 + 1) - slot / 4;
    }

    /** The charge (0 to {@link #FULL}) a swing needs to cut through this wood: harder, denser stock wants more. */
    public static int need(Material material) {
        float h = material.hardness().value();
        return Math.round(Math.max(0.2f, Math.min(0.85f, h / (h + 6f))) * FULL);
    }

    /** How far a swing of {@code charge} wanders from its aim, in units, for swing number {@code swing}: seeded, so the server lands the blow the screen did. */
    public static int offset(long seed, int swing, int charge) {
        float c = Math.max(0, Math.min(FULL, charge)) / (float) FULL;
        int amp = Math.round(WOBBLE_MAX * c * c);
        RandomSource random = RandomSource.create(seed * 17L + swing * 131L + charge);
        return amp == 0 ? 0 : random.nextInt(2 * amp + 1) - amp;
    }

    /** One swing's grade: how near it lands to its line, held back by a charge too light for the wood. */
    public static float swingGrade(long seed, int swing, int swings, int aim, int charge, Material material) {
        int landed = aim + offset(seed, swing, charge);
        float near = Math.max(0f, 1f - Math.abs(landed - line(seed, swing, swings)) / (float) REACH);
        int need = need(material);
        return near * Math.min(1f, charge / (float) Math.max(1, need));
    }

    /** The grade of a played swing session: the mean of its swings, a swing not made counting zero. */
    public static float swing(long seed, Material material, int swings, List<Integer> aims, List<Integer> charges) {
        float sum = 0;
        for (int i = 0; i < swings; i++)
            if (i < aims.size() && i < charges.size())
                sum += swingGrade(seed, i, swings, aims.get(i), charges.get(i), material);
        return sum / Math.max(1, swings);
    }

    /** The widest a hand may stray from the guide before the stock is lost to the line: narrower for harder stock. */
    public static float lateralMax(Material material) {
        float h = material.hardness().value();
        return Math.max(LATERAL_NARROW, Math.min(LATERAL_WIDE, LATERAL_WIDE - h * 2f));
    }

    /** The pace that cuts this stock cleanly: progress per sample (of {@link #BOARD}); harder stock is taken slower. */
    public static float idealStep(Material material) {
        float samples = Math.max(18f, Math.min(50f, 18f + material.hardness().value() * 3f));
        return BOARD / samples;
    }

    /** The line the blade must follow through a drag, in pixels off the straight, at {@code progress} (0 to {@link #BOARD}): more waves and a deeper swing for a bigger part. */
    public static float curve(long seed, int cells, int progress) {
        RandomSource random = RandomSource.create(seed * 7L + 3);
        float phase = random.nextFloat();
        float amp = 8f + 3f * Math.min(cells, 8);
        float waves = 1f + Math.min(cells, 8) / 3f;
        float t = progress / (float) BOARD;
        return amp * (float) (Math.sin(Math.PI * 2 * (waves * t + phase)) * 0.7 + Math.sin(Math.PI * 2 * (waves * 2.3f * t + phase * 3)) * 0.3);
    }

    /** How many samples a drag asks for: the piece is fed through at the stock's own pace, one {@link #idealStep} a sample. */
    public static int dragSamples(Material material) {
        return Math.min(DRAG_MAX_SAMPLES, (int) Math.ceil(BOARD / idealStep(material)));
    }

    /**
     * The grade of a drag (a band saw): the piece is fed through the blade by itself at the stock's own pace, so the sample {@code i} is at
     * progress {@code (i + 1) * idealStep}; {@code lateral} is how far the piece sat off the blade at each (pixels), and the player's job is
     * to steer so the drawn line ({@link #curve}) runs through it. Graded on the stray from the line and on how far through it got.
     */
    public static float drag(Material material, long seed, int cells, List<Integer> lateral) {
        int n = lateral.size();
        if (n < 3)
            return 0f;
        float ideal = idealStep(material), stray = 0;
        for (int i = 0; i < n; i++)
            stray += Math.abs(lateral.get(i) + curve(seed, cells, Math.round((i + 1) * ideal)));
        float line = Math.max(0f, 1f - stray / n / lateralMax(material));
        return line * Math.min(1f, n / (float) dragSamples(material));
    }
}

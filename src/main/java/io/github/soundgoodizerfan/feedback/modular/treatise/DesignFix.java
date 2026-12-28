// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

/**
 * The "fix the design" game a proven prototype is written up with, as pure functions shared by the screen and the server
 * ({@code EngineeringGames}): which parts of the drawing are bodges, the load on each, the thickness that holds it, what the player sees at
 * any thickness, and the score. All randomness comes from the session seed. A part's figures are whole hundredths of
 * {@code ModularBake.strong} and {@code ModularBake.tough}, carried in the session's data.
 *
 * <p>Strength sets how thick the part has to be and how narrow the room is above that; toughness sets only how far a thin part sags before it
 * holds straight. A tough part shows its sag far and clearly. A brittle one barely moves, so it looks straight a little before it is.
 *
 * <p>The samples are the picks in order: a part index, followed by the thickness drawn when that part is a bodge. A pick of a sound part is the
 * index alone.
 */
public final class DesignFix {

    public static final int SNAP = 0, RIGHT = 1, JAM = 2;

    private DesignFix() {
    }

    /** The data string of {@code parts} figures: {@code strong,tough;strong,tough}, whole hundredths. */
    public static String encode(int[] strong, int[] tough) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < strong.length; i++)
            out.append(i == 0 ? "" : ";").append(strong[i]).append(',').append(tough[i]);
        return out.toString();
    }

    /** {@code {strong[], tough[]}} of a data string, or two empty rows when it is not one. */
    public static int[][] decode(String data) {
        String[] rows = data.split(";");
        if (rows.length > ModularTuning.DESIGN_MAX_PARTS)
            return new int[2][0];
        int[][] out = new int[2][rows.length];
        for (int i = 0; i < rows.length; i++) {
            String[] pair = rows[i].split(",");
            if (pair.length != 2)
                return new int[2][0];
            try {
                for (int k = 0; k < 2; k++)
                    out[k][i] = Math.max(0, Math.min(100, Integer.parseInt(pair[k])));
            } catch (NumberFormatException e) {
                return new int[2][0];
            }
        }
        return out;
    }

    /** Which of {@code parts} parts are bodges: 3 to 5 of them, all of them when there are 3 or fewer. */
    public static boolean[] bodges(long seed, int parts) {
        boolean[] out = new boolean[parts];
        int most = Math.min(ModularTuning.DESIGN_MAX_BODGES, parts);
        int least = Math.min(ModularTuning.DESIGN_MIN_BODGES, parts);
        int count = least + (int) Math.floorMod(mix(seed, 1), most - least + 1L);
        int[] order = order(seed, parts);
        for (int i = 0; i < count; i++)
            out[order[i]] = true;
        return out;
    }

    /** A seeded shuffle of {@code 0..parts-1}: where each part lies on the sheet, and which are picked as bodges. */
    public static int[] order(long seed, int parts) {
        int[] out = new int[parts];
        for (int i = 0; i < parts; i++)
            out[i] = i;
        for (int i = parts - 1; i > 0; i--) {
            int j = (int) Math.floorMod(mix(seed, 100 + i), i + 1L);
            int t = out[i];
            out[i] = out[j];
            out[j] = t;
        }
        return out;
    }

    /** How a bodge is crude, 0 to 3: taped, a crooked plate, mismatched rivets, a wire tie. */
    public static int style(long seed, int part) {
        return (int) Math.floorMod(mix(seed, 200 + part), 4L);
    }

    /** The load pressing on a part while it is drawn, around 1. */
    public static float load(long seed, int part) {
        float u = Math.floorMod(mix(seed, 300 + part), 1001L) / 1000f;
        return 1f + ModularTuning.DESIGN_LOAD_SPREAD * (u * 2f - 1f);
    }

    /** The thickness at which the part holds straight under {@code load}. */
    public static float need(int strong, float load) {
        return load * lerp(ModularTuning.DESIGN_NEED_WEAK, ModularTuning.DESIGN_NEED_STRONG, strong / 100f);
    }

    /** The thickest the part can be before it crowds its neighbours. */
    public static float top(int strong, float load) {
        return need(strong, load) * (1f + lerp(ModularTuning.DESIGN_ROOM_WEAK, ModularTuning.DESIGN_ROOM_STRONG, strong / 100f));
    }

    /** How far the part bows at thickness {@code t}, in pixels of the drawing. */
    public static float sag(float t, float need, int tough) {
        return lerp(ModularTuning.DESIGN_SAG_BRITTLE, ModularTuning.DESIGN_SAG_TOUGH, tough / 100f) * Math.max(0f, (need - t) / need);
    }

    /** How far the part shoves each neighbour at thickness {@code t}, in pixels of the drawing; 0 while there is room. */
    public static float shove(float t, float top) {
        return t <= top ? 0f : Math.min(14f, 2f + (t - top) * 60f);
    }

    public static int outcome(float t, int strong, float load) {
        if (t < need(strong, load) - ModularTuning.DESIGN_GRACE)
            return SNAP;
        return t > top(strong, load) ? JAM : RIGHT;
    }

    /** One bodge's score: 1 when right, else a share that falls away with how far off it was. */
    public static float score(float t, int strong, float load) {
        int outcome = outcome(t, strong, load);
        if (outcome == RIGHT)
            return 1f;
        float need = need(strong, load);
        float miss = outcome == SNAP ? need - ModularTuning.DESIGN_GRACE - t : t - top(strong, load);
        return ModularTuning.DESIGN_NEAR_SHARE * Math.max(0f, 1f - miss / (need * ModularTuning.DESIGN_NEAR_REACH));
    }

    /** The whole play's score: the bodges' mean, less each wrong pick. */
    public static float total(float sum, int bodges, int wrong) {
        return Math.max(0f, Math.min(1f, sum / Math.max(1, bodges) - wrong * ModularTuning.DESIGN_WRONG_COST));
    }

    /** The score of the samples of a play, or -1 when they cannot belong to it. Every bodge must be drawn, once. */
    public static float grade(long seed, String data, float[] samples) {
        int[][] figures = decode(data);
        int parts = figures[0].length;
        if (parts == 0)
            return -1f;
        boolean[] open = bodges(seed, parts);
        int bodges = 0;
        for (boolean b : open)
            bodges += b ? 1 : 0;
        boolean[] drawn = new boolean[parts];
        int done = 0, wrong = 0;
        float sum = 0f;
        for (int i = 0; i < samples.length; i++) {
            int part = Math.round(samples[i]);
            if (part != samples[i] || part < 0 || part >= parts)
                return -1f;
            if (!open[part]) {
                if (++wrong > ModularTuning.DESIGN_MAX_WRONG)
                    return -1f;
                continue;
            }
            if (drawn[part] || ++i >= samples.length || !(samples[i] >= 0f && samples[i] <= ModularTuning.DESIGN_MAX_THICK))
                return -1f;
            drawn[part] = true;
            done++;
            sum += score(samples[i], figures[0][part], load(seed, part));
        }
        return done == bodges ? total(sum, bodges, wrong) : -1f;
    }

    private static float lerp(float a, float b, float u) {
        return a + (b - a) * u;
    }

    /** SplitMix64 of the seed and a salt, so each question of one seed gets its own answer. */
    private static long mix(long seed, int salt) {
        long z = seed + salt * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}

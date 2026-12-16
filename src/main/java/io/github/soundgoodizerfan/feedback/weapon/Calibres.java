// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

/**
 * The one table of calibres, in mm: a barrel's bore (a built or lathe-drilled one is snapped to the nearest, {@code GearAxis.snap} on an axis
 * whose {@code table} is {@code calibre}) and a round's bore are both read from it, so a round that matches a barrel always exists.
 * {@code scripts/check_gear_invariants.py} reads this table from the game, never a copy.
 */
public final class Calibres {

    public static final int[] MM = {5, 6, 8, 9, 10, 12, 15, 20};
    public static final int MIN = MM[0], MAX = MM[MM.length - 1];

    /** A round's bore: one of the table's. */
    public static final Codec<Integer> CODEC = Codec.INT.flatXmap(
            v -> contains(v) ? DataResult.success(v) : DataResult.error(() -> v + " mm is not a calibre"),
            DataResult::success);

    private Calibres() {
    }

    public static boolean contains(int mm) {
        for (int c : MM)
            if (c == mm)
                return true;
        return false;
    }

    /** The calibre nearest {@code mm} (the smaller on a tie). */
    public static int nearest(float mm) {
        int best = MM[0];
        for (int c : MM)
            if (Math.abs(c - mm) < Math.abs(best - mm))
                best = c;
        return best;
    }

    /** The next calibre above ({@code dir > 0}) or below {@code mm}; {@code mm} itself at the end of the table. */
    public static int next(float mm, int dir) {
        int cur = nearest(mm);
        for (int i = 0; i < MM.length; i++)
            if (MM[i] == cur)
                return MM[Math.max(0, Math.min(MM.length - 1, i + (dir > 0 ? 1 : -1)))];
        return cur;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.ArrayList;
import java.util.List;

/**
 * The tune of the fix-the-design puzzle ({@link StemTune}): a band that builds up as bodges are fixed and falls apart as the pile climbs. A bar of drum
 * fill leads in, once a play.
 */
final class PuzzleMusic {

    /** The sheet's rows left free above the pile when the first player loses it; each row less is one step worse. */
    private static final int FREE_ROWS = 5;
    /** Eight bars at 154 beats a minute. */
    private static final StemTune TUNE = new StemTune("fixit", 549818, 32, 4, true, band());

    private PuzzleMusic() {
    }

    /** The players, with the stage each comes in at and how high the pile gets ({@link #danger}) before each loses it; the thunk never does. */
    private static List<StemTune.Take> band() {
        List<StemTune.Take> band = new ArrayList<>();
        band.addAll(StemTune.player("bass", 0, 2));
        band.addAll(StemTune.player("chords", 0, 2));
        band.add(new StemTune.Take("thunk", (stage, danger) -> true));
        band.addAll(StemTune.player("drums", 1, 3));
        band.addAll(StemTune.player("melody", 2, 1));
        band.addAll(StemTune.player("crashes", 3, 3));
        return band;
    }

    static void start() {
        TUNE.start();
    }

    /** The stage a play has got to: 0 before anything has cleared, then 1, and 2 and 3 as a third and two thirds of the bodges go. */
    static int stage(boolean cleared, int left, int bodges) {
        int done = bodges - left;
        return done * 3 >= bodges * 2 ? 3 : done * 3 >= bodges ? 2 : cleared ? 1 : 0;
    }

    /** How bad things look with the top of the pile in row {@code top}: 0 for fine to 3 for nearly buried. */
    static int danger(int top) {
        return Math.max(0, Math.min(3, FREE_ROWS + 1 - top));
    }

    static void tick(int stageNow, int dangerNow) {
        TUNE.tick(stageNow, dangerNow);
    }

    /** How badly the band is playing, as heard now: 0 to 3. */
    static int danger() {
        return TUNE.danger();
    }

    /** 1 on a beat, easing to 0 before the next; at the worst it keeps the drums' half time. */
    static float pulse() {
        return TUNE.pulse(3);
    }

    static void end() {
        TUNE.end();
    }
}

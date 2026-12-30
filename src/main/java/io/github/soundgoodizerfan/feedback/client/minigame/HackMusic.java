// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.research.AppHack;

/**
 * The tune of the terminal word hack ({@link StemTune}): parts join as the words are narrowed down and drop out as the tries go, until the last try has
 * only the kick, the bass and the organ. A refill brings them back.
 */
final class HackMusic {

    /** The words ruled out before the guitar joins, and before the octaves do. */
    private static final int GUITAR_DUDS = 2, OCTAVE_DUDS = 4;
    /** Thirty-two bars at 103 beats a minute; the kick and the bass repeat every eight, so their files are a quarter as long. */
    private static final StemTune TUNE = new StemTune("hack", 4 * 822058, 128, 4, false, List.of(
            new StemTune.Take("bass", (stage, danger) -> true),
            new StemTune.Take("organ", (stage, danger) -> true),
            new StemTune.Take("kick", (stage, danger) -> true),
            new StemTune.Take("arp", (stage, danger) -> danger < 2),
            new StemTune.Take("drums", (stage, danger) -> stage >= 1 && danger < 2),
            new StemTune.Take("guitar", (stage, danger) -> stage >= 2 && danger < 1),
            new StemTune.Take("octave", (stage, danger) -> stage >= 3 && danger < 1)));

    private HackMusic() {
    }

    static void start() {
        TUNE.start();
    }

    static void tick(AppHack game) {
        TUNE.tick(stage(game), danger(game));
    }

    static void end() {
        TUNE.end();
    }

    /** How far the search has got: 0 before the first move, then 1, and 2 and 3 as words are ruled out; a guess at least half right counts as 2. */
    private static int stage(AppHack game) {
        int out = 0;
        boolean close = false;
        for (int i = 0; i < game.words.length; i++) {
            if (game.removed[i] || game.picked[i])
                out++;
            close |= game.picked[i] && AppHack.likeness(game.words[i], game.words[game.answer]) * 2 >= game.words[i].length();
        }
        return out >= OCTAVE_DUDS ? 3 : out >= GUITAR_DUDS || close ? 2 : out > 0 || game.hacksUsed > 0 ? 1 : 0;
    }

    /** 2 on the last try, 1 with fewer than half the tries left, else 0. */
    private static int danger(AppHack game) {
        return game.tries <= 1 ? 2 : game.tries * 2 < game.triesStart ? 1 : 0;
    }
}

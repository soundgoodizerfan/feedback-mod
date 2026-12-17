// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer;

/**
 * The games whose best score a Computer keeps (a bragging figure, kept per game on the block entity by id). {@code cap} clamps what a client sends;
 * {@code lowerIsBetter} is the stopwatch game (a best of 0 is none). {@link #kind} is the game's number in {@link ComputerDataPayload} (0 is the Notes text).
 * A new game is one constant here and a send of its kind from its window.
 */
public enum ArcadeGame {
    /** The longest snake. */
    SNAKE("snake", 9999, false),
    /** The fastest mine field, in seconds. */
    MINES("mines", 99999, true),
    /** The longest Pong rally the Cabinet has seen. */
    PONG("pong", 9999, false),
    /** The most bricks the Cabinet's Breakout has cleared in one game. */
    BREAKOUT("breakout", 9999, false),
    /** The highest 2048 total the Puzzle Hall has seen. */
    TWENTY48("twenty48", 999999, false),
    /** The most crate rooms the Puzzle Hall has seen cleared in one run. */
    CRATES("crates", 99, false),
    /** The most cards the Card Table's solitaire has sent to the foundations in one deal. */
    SOLITAIRE("solitaire", 52, false),
    /** The most chips the Card Table's blackjack has held. */
    BLACKJACK("blackjack", 9999, false);

    public final String id;
    public final int cap;
    public final boolean lowerIsBetter;

    ArcadeGame(String id, int cap, boolean lowerIsBetter) {
        this.id = id;
        this.cap = cap;
        this.lowerIsBetter = lowerIsBetter;
    }

    /** The number this game goes by in {@link ComputerDataPayload}: one past its place, 0 being the Notes text. */
    public int kind() {
        return ordinal() + 1;
    }

    /** The game with payload number {@code kind}, or null. */
    public static ArcadeGame ofKind(int kind) {
        ArcadeGame[] all = values();
        return kind >= 1 && kind <= all.length ? all[kind - 1] : null;
    }

    /** The best after a finished game scored {@code value}, or {@code best} unchanged when it is no better; clamped to {@link #cap}. */
    public int better(int best, int value) {
        if (lowerIsBetter ? value > 0 && (best == 0 || value < best) : value > best)
            return Math.min(value, cap);
        return best;
    }
}

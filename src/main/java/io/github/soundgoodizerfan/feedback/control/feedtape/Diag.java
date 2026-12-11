// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

/**
 * One finding of the Feedtape compiler, at a 1-based line and column, {@code length} columns long. {@code key} is the
 * tail of a lang key under {@link #PREFIX} and {@code arg} fills its {@code %s}. An ERROR means a host refuses to run
 * the program (it may still be written to a medium); a WARN never refuses.
 */
public record Diag(boolean error, int line, int col, int length, String key, String arg) {

    public static final String PREFIX = "feedback.feedtape.diag.";

    public String langKey() {
        return PREFIX + key;
    }

    static Diag error(Ast.At at, String key, Object arg) {
        return new Diag(true, at.line(), at.col(), Math.max(1, at.end() - at.start()), key, arg == null ? "" : arg.toString());
    }

    static Diag warn(Ast.At at, String key, Object arg) {
        return new Diag(false, at.line(), at.col(), Math.max(1, at.end() - at.start()), key, arg == null ? "" : arg.toString());
    }

    /** Plain English for logs and the self-test; the game shows the lang text. */
    @Override
    public String toString() {
        return (error ? "error" : "warning") + " " + line + ":" + col + " " + key + (arg.isEmpty() ? "" : " (" + arg + ")");
    }
}

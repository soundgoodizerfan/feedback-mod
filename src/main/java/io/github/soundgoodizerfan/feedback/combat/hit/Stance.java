// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import java.util.Locale;

/**
 * How a fighter has chosen to use what they hold: two independent settings, picked on the stance wheel. It changes
 * how a thing is used, never what it is. {@code AUTO} and an empty style let the build answer.
 *
 * @param style a {@link StrikeStyle#id}, or empty for Auto; one the held build does not offer falls to Auto too.
 */
public record Stance(Grip grip, String style) {

    /** How many hands; {@code BARE} fights with both fists, whatever they hold. */
    public enum Grip {
        AUTO, ONE, TWO, BARE
    }

    public static final Stance DEFAULT = new Stance(Grip.AUTO, "");

    /** The longest style id the server believes. */
    public static final int STYLE_MAX = 32;

    public static Stance of(int grip, String style) {
        return new Stance(pick(Grip.values(), grip), valid(style) ? style : "");
    }

    /** Whether {@code style} is a plausible id: at most {@link #STYLE_MAX} characters of {@code [a-z_]}. */
    private static boolean valid(String style) {
        return style != null && style.length() <= STYLE_MAX && style.chars().allMatch(c -> c >= 'a' && c <= 'z' || c == '_');
    }

    private static <T> T pick(T[] values, int i) {
        return i >= 0 && i < values.length ? values[i] : values[0];
    }

    /** The lang key of a grip: {@code stance.feedback.grip.two}. */
    public static String key(Grip choice) {
        return "stance.feedback.grip." + choice.name().toLowerCase(Locale.ROOT);
    }

    /** The lang key of a style ({@code auto} for none): {@code stance.feedback.style.smash}. */
    public static String styleKey(String id) {
        return StrikeStyle.langKey(id.isEmpty() ? "auto" : id);
    }
}

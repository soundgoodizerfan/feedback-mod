// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.hit;

import java.util.Locale;

/**
 * How a fighter has chosen to use what they hold: two independent settings, picked on the stance wheel. It changes
 * how a thing is used, never what it is. {@code AUTO} lets the build answer.
 */
public record Stance(Grip grip, Swing swing) {

    /** How many hands; {@code BARE} fights with both fists, whatever they hold. */
    public enum Grip {
        AUTO, ONE, TWO, BARE
    }

    /** How a blow is delivered. */
    public enum Swing {
        AUTO, SWING, STAB
    }

    public static final Stance DEFAULT = new Stance(Grip.AUTO, Swing.AUTO);

    public static Stance of(int grip, int swing) {
        return new Stance(pick(Grip.values(), grip), pick(Swing.values(), swing));
    }

    private static <T> T pick(T[] values, int i) {
        return i >= 0 && i < values.length ? values[i] : values[0];
    }

    /** The lang key of a ring's choice: {@code stance.feedback.grip.two}. */
    public static String key(Enum<?> choice) {
        return "stance.feedback." + (choice instanceof Grip ? "grip." : "swing.") + choice.name().toLowerCase(Locale.ROOT);
    }
}

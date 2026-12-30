// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

/**
 * What a powered suit can switch, one bit each. Every one is given by a fitted module ({@link SuitModules#gives}); strength is not a switch (an
 * actuator in the chest is always working while the suit is powered). Switches are toggled on the diagnostic screen ({@code SuitScreen}); the
 * one-shot and held acts are casts ({@link SuitCast}), granted by wearing.
 */
public enum Ability {
    LENS("LN"), NIGHT("NV"), THERMAL("TH"), STRIDE("ST"), MAGNET("MG"), MAGBOOTS("MB"), CLOAK("CL"), PACK("JT");

    /** The two letters on this switch's lamp in the suit's HUD. */
    public final String tag;

    Ability(String tag) {
        this.tag = tag;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public static Ability of(int ordinal) {
        Ability[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }

    /** The lang suffix of this switch (translate {@code gui.feedback.suit.ability.<key>}). */
    public String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}

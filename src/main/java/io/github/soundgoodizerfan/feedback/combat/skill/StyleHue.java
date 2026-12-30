// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.Map;

import net.minecraft.util.Mth;

/**
 * The colour of each style (RGB, no alpha). Plain data with no client types, so the skill screen, the cast radial, a
 * tooltip or a server message can all use the same hue for the same style.
 */
public final class StyleHue {

    public static final int TANK = 0x4FA3E0, DODGE = 0x6C7DFF, PARRY = 0x3CE0B0,
            HEAVY = 0xE0583C, PRESSURE = 0xFF9A2E, FINISHER = 0xE05CC8, RALLY = 0x7FD858, AFFLICT = 0xA45CE8;
    /** The shared point pool: a gain belongs to no style. */
    public static final int POINTS = 0xE8D04A;

    private static final Map<String, Integer> NAMED = Map.of(
            "tank", TANK, "dodge", DODGE, "parry", PARRY, "heavy", HEAVY, "pressure", PRESSURE, "finisher", FINISHER, "rally", RALLY, "afflict", AFFLICT);

    private StyleHue() {
    }

    /** The colour of a style: named for those we ship, else a hue taken from its name. */
    public static int of(String style) {
        Integer named = NAMED.get(style);
        return named != null ? named : Mth.hsvToRgb(Math.floorMod(style.hashCode(), 360) / 360f, 0.6f, 0.95f);
    }

    /** The colour of the style that teaches this technique, or {@code fallback} when none does. */
    public static int ofTechnique(String technique, int fallback) {
        String style = styleOfTechnique(technique);
        return style != null ? of(style) : fallback;
    }

    /** The first style that teaches this technique, or {@code null} when none does. */
    public static String styleOfTechnique(String technique) {
        var teachers = Styles.get().unlockers(technique);
        return teachers.isEmpty() ? null : teachers.get(0).style().style();
    }
}

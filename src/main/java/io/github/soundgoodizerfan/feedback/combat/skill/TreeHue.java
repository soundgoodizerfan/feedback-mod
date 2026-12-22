// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.Map;

import net.minecraft.util.Mth;

/**
 * The colour of each skill tree (RGB, no alpha). Plain data with no client types, so the skill tree, the cast radial, a
 * tooltip or a server message can all use the same hue for the same tree.
 */
public final class TreeHue {

    public static final int TANK = 0x4FA3E0, DODGE = 0x6C7DFF, PARRY = 0x3CE0B0,
            HEAVY = 0xE0583C, PRESSURE = 0xFF9A2E, FINISHER = 0xE05CC8, BASICS = 0xE8D04A;
    /** The shared point pool: a gain belongs to no tree. */
    public static final int POINTS = 0xE8D04A;

    private static final Map<String, Integer> NAMED = Map.of(
            "tank", TANK, "dodge", DODGE, "parry", PARRY, "heavy", HEAVY, "pressure", PRESSURE, "finisher", FINISHER, "basics", BASICS);

    private TreeHue() {
    }

    /** The colour of a tree: named for the trees we ship, else a hue taken from its name. */
    public static int of(String tree) {
        Integer named = NAMED.get(tree);
        return named != null ? named : Mth.hsvToRgb(Math.floorMod(tree.hashCode(), 360) / 360f, 0.6f, 0.95f);
    }

    /** The colour of the tree that unlocks this technique, or {@code fallback} when none does. */
    public static int ofTechnique(String technique, int fallback) {
        String tree = treeOfTechnique(technique);
        return tree != null ? of(tree) : fallback;
    }

    /** The first tree that unlocks this technique, or {@code null} when none does. */
    public static String treeOfTechnique(String technique) {
        for (SkillTree tree : SkillTrees.get().trees())
            if (tree.nodes().stream().anyMatch(n -> n.effect().unlock().filter(technique::equals).isPresent()))
                return tree.tree();
        return null;
    }
}

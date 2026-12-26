// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.spring;

import io.github.soundgoodizerfan.feedback.core.FTuning;

/**
 * What a metal makes of a suspension spring. Every coil is wound the same, so only the metal differs: stiffness follows
 * its yield strength, how far it moves and comes back, and what happens past that, its ductility. A strong metal
 * carries more on a harder ride, a ductile one gives further. All constants are placeholders until played.
 */
public final class SpringRules {

    /**
     * Force per block of stretch (kpg block/s2 per block) of a metal as strong as steel. It goes by the square root of
     * strength, which spans a thousandfold from sodium to netherite: straight, the strongest would be rigid bars and the softest no spring at all.
     */
    public static final float REFERENCE_STIFFNESS = 3000f;
    /** How firmly the coil keeps its ends in line, as shares of its axial stiffness: sideways, and against bending. */
    public static final float SIDEWAYS_SHARE = 0.25f, BEND_SHARE = 0.1f;
    /** How fast a bounce dies, as a share of critical damping, the same for every metal: along the coil, and off its line. */
    public static final float DAMPING = 0.1f, OFF_LINE_DAMPING = 0.5f;
    /** Elastic travel, as a share of rest length: what endless ductility would give, the ductility that gives half of it, and the least any metal has. */
    public static final float MAX_TRAVEL = 0.65f, TRAVEL_HALF_DUCTILITY = 4f, MIN_TRAVEL = 0.05f;
    /** A metal with less ductility than this cannot take a set: it breaks. */
    public static final int BRITTLE_BELOW_DUCTILITY = 2;
    /** Total permanent set, as a share of the fitted length, per point of ductility; past it a ductile spring parts. */
    public static final float SET_PER_DUCTILITY = 0.04f;

    private SpringRules() {
    }

    public static float stiffness(float yield) {
        return REFERENCE_STIFFNESS * (float) Math.sqrt(yield / FTuning.STEEL_YIELD.value());
    }

    public static boolean brittle(int ductility) {
        return ductility < BRITTLE_BELOW_DUCTILITY;
    }

    /** The share of its rest length the spring moves either way and fully returns from. */
    public static float travel(int ductility) {
        return Math.max(MIN_TRAVEL, MAX_TRAVEL * ductility / (ductility + TRAVEL_HALF_DUCTILITY));
    }

    /** The rest length after being held at {@code length}: unchanged within travel, else dragged along until it is just at it. */
    public static double setRest(double rest, double length, float travel) {
        if (length > rest * (1 + travel))
            return length / (1 + travel);
        if (length < rest * (1 - travel))
            return length / (1 - travel);
        return rest;
    }
}

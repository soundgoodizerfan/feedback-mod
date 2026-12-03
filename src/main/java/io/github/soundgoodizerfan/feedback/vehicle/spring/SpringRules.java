// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.spring;

/**
 * What a metal makes of a suspension spring. Every coil is wound the same, so only the metal differs: stiffness follows
 * its elastic modulus, how fast a bounce dies its loss factor, how far it moves and comes back its yield strength over
 * its modulus, and what happens past that its ductility. All constants are placeholders until played.
 */
public final class SpringRules {

    /** Force per block of stretch (kpg block/s2 per block) for each GPa of modulus: steel (200) holds about 3000. */
    public static final float STIFFNESS_PER_GPA = 15f;
    /** How firmly the coil keeps its ends in line, as shares of its axial stiffness: sideways, and against bending. */
    public static final float SIDEWAYS_SHARE = 0.25f, BEND_SHARE = 0.1f;
    /** Elastic travel, as a share of rest length, per unit of yield strength over modulus: steel (12/200) gives 0.36. */
    public static final float TRAVEL_PER_YIELD_RATIO = 6f;
    public static final float MIN_TRAVEL = 0.05f, MAX_TRAVEL = 0.6f;
    /** A metal with less ductility than this cannot take a set: it breaks, and gets only this share of the travel. */
    public static final int BRITTLE_BELOW_DUCTILITY = 2;
    public static final float BRITTLE_TRAVEL_SHARE = 0.25f;
    /** Total permanent set, as a share of the fitted length, per point of ductility; past it a ductile spring parts. */
    public static final float SET_PER_DUCTILITY = 0.04f;

    private SpringRules() {
    }

    public static float stiffness(float modulusGpa) {
        return STIFFNESS_PER_GPA * modulusGpa;
    }

    public static boolean brittle(int ductility) {
        return ductility < BRITTLE_BELOW_DUCTILITY;
    }

    /** The share of its rest length the spring moves either way and fully returns from. */
    public static float travel(float yield, float modulusGpa, int ductility) {
        float t = Math.clamp(TRAVEL_PER_YIELD_RATIO * yield / modulusGpa, MIN_TRAVEL, MAX_TRAVEL);
        return brittle(ductility) ? t * BRITTLE_TRAVEL_SHARE : t;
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

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.coolingtower;

import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;

/** Tuning for the cooling tower. Every figure is invented. */
public final class CoolingTowerTuning {

    private CoolingTowerTuning() {
    }

    /** The room the tower may be: width and depth, then height (blocks). */
    public static final int MIN_SIDE = 3, MAX_SIDE = 15, MIN_HEIGHT = 2, MAX_HEIGHT = 40;

    /** The basin's own thermal mass and water tank (mB). */
    public static final ThermalMass MASS = new ThermalMass(400f);
    public static final int TANK_MB = 4000;

    /**
     * Work a tick the tower throws away per Tu over the air, per block of floor area and per square root of height: draft is the stack effect,
     * so it grows with the root of the height, and the air it moves with the floor it moves through. A tower with a hole in it is a
     * tower of one block of floor and one of height.
     */
    public static final float CONDUCT_PER_AREA_ROOT_HEIGHT = 0.05f;

    /** A wet tower: Tu below the air its water can cool to in a humid place (a dry biome keeps a share of it), the share of heat that leaves as evaporation. */
    public static final float WET_DEPRESSION_TU = 12f, DRY_BIOME_SHARE = 0.4f, EVAP_SHARE = 0.6f;
}

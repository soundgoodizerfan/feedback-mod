// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.smeltery;

import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;

/**
 * Constants of the smeltery: the box it may be, what a cell of it holds, and how it heats, leaks and fails. Work is per tick per Tu where
 * it is a conductance, per Tu where it is a mass. Every figure here is invented unless it names its source.
 */
public final class SmelteryTuning {

    private SmelteryTuning() {
    }

    /** Interior size limits: width and depth, and height. */
    public static final int MIN_SIDE = 3, MAX_SIDE = 9, MIN_HEIGHT = 2, MAX_HEIGHT = 9;

    /** Melt one interior cell holds: one block of metal (9 ingots of 144 mB). */
    public static final int TANK_MB_PER_CELL = 1296;

    /** Ticks between rescans of the box and of the fire round its walls. */
    public static final int RECHECK_TICKS = 20;

    /** Thermal mass one wall or floor cell adds, Work per Tu: heavier than a crucible's pot (25) since it is a whole block of masonry. */
    public static final ThermalMass WALL_CELL_MASS = new ThermalMass(6f);

    /**
     * Heat a face of the interior leaks to the room through a wall of the reference conductivity, Work per tick per Tu. Bigger boxes
     * leak by surface (the faces) and hold by volume, so they heat slowly and cool slower: the same law the Large Boiler follows.
     */
    public static final Conductance FACE_LEAK = new Conductance(0.01f);

    /**
     * Invented. Leak each open Damper set in the wall adds, on a smeltery or a coke oven. A 3 x 3 x 2 brick oven leaks about 0.42 through
     * its faces, so one open damper brings a single campfire's oven from about 550 Tu down into charcoal's band.
     */
    public static final Conductance WALL_DAMPER_LEAK = new Conductance(0.2f);

    /** A brick wall's conductivity ({@code material/brick.json}); a wall block's own figure scales the leak against it. */
    public static final Conductance REFERENCE_CONDUCTIVITY = new Conductance(0.000175f);

    /** Condition a wall block loses per tick per Tu of excess over its service temperature: about a minute from a 50 Tu overshoot. */
    public static final float WEAR_PER_TU_EXCESS = 0.000015f;

    /** Condition at which the limiting wall block gives way. */
    public static final float WALL_BREAK = 0.1f;

    /** Ticks between the pit's rumble and crackle (they play only while a melt is hot). */
    public static final int AMBIENT_SOUND_TICKS = 40;

    /** What escapes through a breach, mB per tick. */
    public static final int BREACH_MB_PER_TICK = 20;

    /** A faucet pours this many mB every {@link #FAUCET_PERIOD_TICKS} ticks: 144 mB a second, an ingot's worth. */
    public static final int FAUCET_MB = 36, FAUCET_PERIOD_TICKS = 5;

    /** A pour or draw sends the pit's melt to watching clients at most this often. */
    public static final int MELT_SYNC_TICKS = 5;
}

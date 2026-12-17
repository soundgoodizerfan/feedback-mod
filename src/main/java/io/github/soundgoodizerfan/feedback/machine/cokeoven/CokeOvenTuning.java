// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.cokeoven;

/**
 * Constants of the coke oven: the box it may be and what a cell of it holds. How its walls heat, leak and wear is the smeltery's
 * ({@code SmelteryTuning}: wall mass, face leak, conductivity, wear), because it is the same kind of box. Every figure is invented.
 */
public final class CokeOvenTuning {

    private CokeOvenTuning() {
    }

    /** Interior size limits: width and depth, and height. Smaller than a smeltery: it is the early bulk answer, not a foundry. */
    public static final int MIN_SIDE = 3, MAX_SIDE = 7, MIN_HEIGHT = 2, MAX_HEIGHT = 7;

    /** What one interior cell holds of whatever the charge gives off, mB: room for a few full stacks' worth in a modest oven. */
    public static final int OFFGAS_MB_PER_CELL = 500;

    /** The tank before the box is read: the biggest box. */
    public static final int MAX_TANK_MB = MAX_SIDE * MAX_SIDE * MAX_HEIGHT * OFFGAS_MB_PER_CELL;
}

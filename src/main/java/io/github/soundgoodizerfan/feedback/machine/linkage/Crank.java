// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.linkage;

/**
 * The open crank's geometry, in sixteenths of a block, for the model facing north (the ram points toward -z). The crank disc turns on a
 * vertical axle at (8, 8); a pin sits in one of its two holes (the throw), a rod of fixed length joins the pin to the ram, and the ram
 * slides on the centre line. Swapping the throw moves the pin between holes: nothing changes size.
 * <p>
 * Drawing only. The server counts strokes; it never reads a position from here. Phase 0 is the instant a stroke lands, ram fully out.
 * The numbers mirror the models {@code scripts/early_tlc_models.py} writes.
 */
public final class Crank {

    /** The disc's axle, x and z. */
    public static final float CENTRE = 8f;

    /** The rod between pin and ram. */
    public static final float ROD = 6f;

    /** From the ram's tip to the rod's pin on it. */
    public static final float RAM_NOSE = 3f;

    private Crank() {
    }

    /** The pin's distance from the axle: the hole it sits in. */
    public static float radius(Throw installed) {
        return installed == Throw.LONG ? 3f : 1f;
    }

    /** The z of the rod's joint on the ram, for a disc turned {@code angle} radians from the landed stroke. */
    public static float joint(Throw installed, float angle) {
        float r = radius(installed);
        float dx = -r * (float) Math.sin(angle);
        return CENTRE - r * (float) Math.cos(angle) - (float) Math.sqrt(ROD * ROD - dx * dx);
    }

    /** How far the ram's tip stands out past the linkage's front face at stroke {@code phase}, never below 0. */
    public static float reach(Throw installed, float phase) {
        return Math.max(0f, RAM_NOSE - joint(installed, phase * (float) (Math.PI * 2)));
    }
}

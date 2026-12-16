// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.registry;

/**
 * What state a fluid is, declared where the fluid is declared ({@link FFluidTypes}) and never read off a density sign: a heavy gas is a
 * {@link #GAS} that sinks (its material's density against air says so), not a liquid.
 */
public enum FluidPhase {
    /** Pours, fills a bucket, does not pressurise a pipe. */
    LIQUID,
    /** Fills any space, pressurises a pipe, compresses; no bucket. Rises or sinks by its material's density against air. */
    GAS,
    /** A molten solid (metal, glass, slag, a polymer or rock melt): a liquid that was a solid and sets again. */
    MELT
}

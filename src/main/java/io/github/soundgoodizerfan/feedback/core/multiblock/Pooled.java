// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import java.util.List;

import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A joined part whose tanks and temperature are one pool across its {@link JoinedStructure}. The
 * leader (first member) holds the whole pool in its own tanks, grown to the members' summed
 * capacity; the rest hold nothing. {@link JoinedStructure#release} spreads the pool back evenly
 * before a rebuild and {@link JoinedStructure#merge} gathers it again, so contents neither
 * duplicate nor vanish when blocks are added, and a broken block takes only its own share.
 * <p>
 * Tanks are listed in a fixed order per kind and must be at their one-block capacity until pooled.
 */
public interface Pooled extends Part {

    /** This block's own tanks, same order for every part of a kind. */
    List<? extends FluidTank> pooledTanks();

    /** This block's temperature, or NaN when the kind pools no heat. */
    default float pooledTemperature() {
        return Float.NaN;
    }

    default void setPooledTemperature(float tu) {
    }
}

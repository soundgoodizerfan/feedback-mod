// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.hazard;

import io.github.soundgoodizerfan.feedback.core.fluid.Fluids;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What an acid or a base does to the vessel that holds it. A liquid whose pH is {@link HazardTuning#CORROSIVE_FROM} or
 * more from neutral bites a vessel whose corrosion resistance is under {@link HazardTuning#CORROSIVE_BITE}, a little condition at a
 * time and never at once; a resistant lining takes no harm at all. Wear from the wrong vessel is misuse, not uptime.
 */
public final class Corrosion {

    private Corrosion() {
    }

    /** Whether {@code stack} is a corrosive liquid. A dry gas (ammonia, chlorine) is not: its pH is that of its solution, and it has no water to bite with. */
    public static boolean corrosive(FluidStack stack) {
        Material m = Fluids.material(stack);
        return m != null && !Fluids.isGas(stack) && MaterialFacets.corrosivity(m) >= HazardTuning.CORROSIVE_FROM;
    }

    /** Condition lost over one second holding a corrosive liquid in a vessel of the given resistance, 0 if it resists. */
    public static float wearPerSecond(float resistance) {
        return resistance >= HazardTuning.CORROSIVE_BITE ? 0f
                : HazardTuning.CORROSION_WEAR_PER_SECOND * (HazardTuning.CORROSIVE_BITE - resistance) / HazardTuning.CORROSIVE_BITE;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.Map;
import java.util.Optional;

import net.minecraft.resources.ResourceLocation;

/**
 * The reactivity series, read off the one figure that owns it: a metal's {@code electrode_potential} in its material file, in volts (the same
 * figure the galvanic cell reads). Reactivity is its negative, so the most reactive metal has the biggest number and hydrogen is 0. A cation that
 * is no metal in the material tables (hydrogen, barium, glowstone, redstone, carbon) states its volts in its own ion file ({@code potential}).
 */
public final class IonSeries {

    private IonSeries() {}

    /** The potential in volts, from the material that plates out of a solution of the ion, else the ion's own, else its stated figure. */
    public static float volts(Ion ion, Map<ResourceLocation, Material> materials) {
        var cation = ion.cation().get();
        Optional<Float> fromMaterial = cation.plates().or(ion::material).map(materials::get)
                .flatMap(m -> m.electrical().electrodePotential());
        return fromMaterial.or(cation::potential).orElse(0f);
    }

    /** Reactivity, volts negated: above 0 displaces hydrogen from an acid, above {@link ChemistryRules#WATER_LINE} from water. */
    public static float reactivity(Ion ion, Map<ResourceLocation, Material> materials) {
        return -volts(ion, materials);
    }

    /** How basic the oxide of a metal is, 0 to 1: the reactive metals (calcium, sodium) make strong bases, noble metals none. */
    public static float basicity(Ion ion, Map<ResourceLocation, Material> materials) {
        return Math.max(0f, Math.min(1f, reactivity(ion, materials) / ChemistryRules.WATER_LINE));
    }
}

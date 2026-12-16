// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.Nullable;

/**
 * What a piece of cookware (a skillet, a stockpot, a pressure vessel, a brewing stand) is as a {@link
 * io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody}: a thermal mass from what it is made of, and how much fire it
 * can take in from that material's conductivity.
 *
 * <p>The mass is the material's specific heat times its density times a fixed volume, scaled so that a shell of the reference
 * material (wrought iron) swings at its type's base rate; a denser shell or one that holds more heat per mass is slower, a lighter one
 * quicker. The contact is the material's conductivity against wrought iron's, so copper takes a fire in faster and stone slower.
 * Both are then held so the swing of an empty shell stays between {@link ProcessTuning#COOKWARE_RELAX_MIN} and
 * {@link ProcessTuning#COOKWARE_RELAX_MAX} per tick.
 */
public final class Cookware {

    /** What a shell of this material is as a body: its mass, and the share of a full fire grip (1 is the reference) it takes in. */
    public record Fit(ThermalMass mass, float contact) {
    }

    private Cookware() {
    }

    /**
     * {@code baseRate} is the share of the gap to the fire closed per tick by an empty shell of the reference material; a
     * missing or unknown material counts as the reference.
     */
    public static Fit fit(@Nullable ResourceLocation material, float baseRate) {
        float conduct = 1f, heavy = 1f;
        Material m = material == null ? null : MaterialTable.get().materials().get(material);
        if (m != null) {
            conduct = m.thermal().conductivity().map(c -> c.workPerTickPerTu() / ProcessTuning.COOKWARE_REF_CONDUCTIVITY).orElse(1f);
            float density = m.density().muPerMb() > 0f ? m.density().muPerMb() / ProcessTuning.COOKWARE_REF_DENSITY : 1f;
            float heat = m.thermal().specificHeat().map(c -> c.workPerMuPerTu() / ProcessTuning.COOKWARE_REF_SPECIFIC_HEAT).orElse(1f);
            heavy = density * heat;
        }
        float fire = ThermalTuning.FIRE_CONDUCTANCE.workPerTickPerTu();
        float mass = fire / baseRate * heavy;
        float swing = Mth.clamp(fire * conduct / mass, ProcessTuning.COOKWARE_RELAX_MIN, ProcessTuning.COOKWARE_RELAX_MAX);
        return new Fit(new ThermalMass(mass), swing * mass / fire);
    }

    /** {@code fit}'s mass with {@code contents} Work per Tu of whatever it holds added on. */
    public static ThermalMass loaded(Fit fit, float contents) {
        return new ThermalMass(fit.mass().workPerTu() + contents);
    }
}

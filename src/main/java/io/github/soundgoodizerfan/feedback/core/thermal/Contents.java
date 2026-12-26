// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import io.github.soundgoodizerfan.feedback.core.fluid.Fluids;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What a body's contents weigh thermally, and the one way work crosses between a body and them. A fluid's thermal mass is its mB times
 * its material's density times its specific heat (a fluid that is no material counts as water), scaled by
 * {@link ThermalTuning#CONTENTS_WORK_PER_MB}; so 16000 mB of cold water drags a boiler down and costs it Work, where 1 mB
 * barely shows.
 *
 * <p>Latent heat is always paid the same way: {@code Heat.warm(body, -work)}, by whatever boils, melts or condenses in the body
 * ({@link #pay}); never as a private figure in Tu.
 */
public final class Contents {

    private static final float WATER_DENSITY = 1f, WATER_SPECIFIC_HEAT = 4.2f;

    private Contents() {
    }

    /** What {@code stack} weighs thermally: zero for nothing. */
    public static ThermalMass mass(FluidStack stack) {
        if (stack.isEmpty())
            return new ThermalMass(0f);
        Material m = Fluids.material(stack);
        float density = m != null && m.density().muPerMb() > 0f ? m.density().muPerMb() : WATER_DENSITY;
        float heat = m == null ? WATER_SPECIFIC_HEAT : m.thermal().specificHeat().map(c -> c.workPerMuPerTu()).orElse(WATER_SPECIFIC_HEAT);
        return new ThermalMass(stack.getAmount() * density * heat * ThermalTuning.CONTENTS_WORK_PER_MB);
    }

    /**
     * What a stack of a material's form weighs thermally: its count times the form's mB (an ingot 144) times the material's density and
     * specific heat. A stack that is no material counts as {@link #DEFAULT_ITEM_MB} of water, so a stray item still has some mass.
     */
    public static ThermalMass mass(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty())
            return new ThermalMass(0f);
        var located = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.locate(io.github.soundgoodizerfan.feedback.process.FoodCut.whole(stack));
        float density = WATER_DENSITY, heat = WATER_SPECIFIC_HEAT;
        int mb = DEFAULT_ITEM_MB;
        if (located.isPresent()) {
            Material m = located.get().material();
            density = m.density().muPerMb() > 0f ? m.density().muPerMb() : density;
            heat = m.thermal().specificHeat().map(c -> c.workPerMuPerTu()).orElse(heat);
            var type = io.github.soundgoodizerfan.feedback.registry.FormItems.types().get(located.get().form());
            mb = type == null ? mb : type.mb();
        }
        return new ThermalMass(stack.getCount() * io.github.soundgoodizerfan.feedback.process.FoodCut.share(stack) * mb * density * heat * ThermalTuning.CONTENTS_WORK_PER_MB);
    }

    public static final int DEFAULT_ITEM_MB = 144;

    /** What {@code mB} of water, or of a mash that weighs like it (a pot's stock and solids), weighs thermally. */
    public static ThermalMass water(float mB) {
        return new ThermalMass(Math.max(0f, mB) * WATER_DENSITY * WATER_SPECIFIC_HEAT * ThermalTuning.CONTENTS_WORK_PER_MB);
    }

    /** Take {@code work} out of {@code body} (negative to put it in): the one way a phase change is paid for. */
    public static void pay(ThermalBody body, float work) {
        Heat.warm(body, -work);
    }

    /**
     * Move Work between {@code body} and a fluid held at {@code contentsTu}, over {@code link} for one tick, each side moving by its own mass. Returns
     * the contents' new temperature; the body's is set through {@link Heat#exchange}'s same rule.
     */
    public static float exchange(ThermalBody body, float contentsTu, ThermalMass contents, float link) {
        if (contents.workPerTu() <= 0f)
            return contentsTu;
        float work = link * (body.getTemperature().value() - contentsTu);
        body.setTemperature(new io.github.soundgoodizerfan.feedback.core.unit.Tu(
                body.getTemperature().value() - work / Math.max(1f, body.getThermalMass().workPerTu())));
        return contentsTu + work / Math.max(1f, contents.workPerTu());
    }
}

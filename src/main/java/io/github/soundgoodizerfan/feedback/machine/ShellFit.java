// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.item.BondStrain;
import io.github.soundgoodizerfan.feedback.modular.item.ShrinkFits;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.process.HeatCycle;
import io.github.soundgoodizerfan.feedback.process.ShrinkFit;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/**
 * What a placed two-metal block keeps for its temperature (an engine and a heat exchanger use only the joint half). A shell keeps for its temperature: the hoop shrunk onto it, and the swing its bonded bands are in.
 * A block entity owns one, forwards its four persistence hooks, multiplies its pressure lines by {@link #lines} and calls
 * {@link #work} once a second.
 */
public final class ShellFit {

    private static final String FIT = "ShrinkFit", CYCLE = "HeatCycle";

    private ShrinkFit fit;
    private HeatCycle cycle;
    private float last = Float.NaN;

    /** What the pressure lines are multiplied by with the shell at {@code tu}. */
    public float lines(@Nullable ModularDesign design, float tu) {
        return 1f + ModularTuning.SHRINK_LINES_GAIN * ShrinkFits.grip(fit, design, tu);
    }

    /**
     * The condition the shell loses over this second: a loose hoop under pressure (a share {@code load} of the danger line), and
     * its bonded parts worked by a temperature swing.
     */
    public float work(@Nullable ModularDesign design, float tu, float load) {
        float lost = 0f;
        if (load > ModularTuning.SHRINK_LOOSE_LOAD)
            lost += ModularTuning.SHRINK_LOOSE_WEAR_PER_SECOND * ShrinkFits.looseness(fit, design, tu) * load;
        float before = Float.isNaN(last) ? tu : last;
        last = tu;
        float mismatch = BondStrain.mismatch(design);
        if (mismatch > 0f) {
            var step = BondStrain.step(cycle, before, tu, mismatch);
            cycle = step.cycle();
            lost += step.cost();
        }
        return lost;
    }

    /** Takes what the placed item carried (either may be null). */
    public void set(@Nullable ShrinkFit fit, @Nullable HeatCycle cycle) {
        this.fit = fit;
        this.cycle = cycle;
    }

    public void collect(DataComponentMap.Builder components) {
        if (fit != null)
            components.set(FDataComponents.SHRINK_FIT.get(), fit);
        if (cycle != null)
            components.set(FDataComponents.HEAT_CYCLE.get(), cycle);
    }

    public void save(CompoundTag tag) {
        if (fit != null)
            ShrinkFit.CODEC.encodeStart(NbtOps.INSTANCE, fit).result().ifPresent(t -> tag.put(FIT, t));
        if (cycle != null)
            HeatCycle.CODEC.encodeStart(NbtOps.INSTANCE, cycle).result().ifPresent(t -> tag.put(CYCLE, t));
    }

    public void load(CompoundTag tag) {
        fit = tag.contains(FIT) ? ShrinkFit.CODEC.parse(NbtOps.INSTANCE, tag.get(FIT)).result().orElse(null) : null;
        cycle = tag.contains(CYCLE) ? HeatCycle.CODEC.parse(NbtOps.INSTANCE, tag.get(CYCLE)).result().orElse(null) : null;
    }
}

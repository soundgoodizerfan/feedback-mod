// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.process.CastingTable;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * How far a poured melt has cooled toward its set point, in words (molten, setting, set) and as the fraction a bar drains. The
 * fraction runs from the highest temperature seen for that piece since it was poured down to the melt's set point, so each
 * watcher (a screen, the Jade card) keeps its own {@link CastState} and feeds it the piece's temperature each look; the figure
 * itself is only ever shown through {@link #reading}, which asks for an instrument.
 */
public final class CastState {

    /** The bar at or under this share (and not yet set) reads "setting". */
    public static final float SETTING_AT = 0.25f;

    public enum Phase {
        MOLTEN, SETTING, SET;

        public Component word() {
            String id = name().toLowerCase(java.util.Locale.ROOT);
            return Readout.gloss(Component.translatable("feedback.readout.cast." + id), "feedback.gloss.cast." + id,
                    Readout.number(SETTING_AT * 100));
        }
    }

    private final Map<Long, Float> peaks = new HashMap<>();

    /** Where {@code fluid} sets, or empty when it is no material's melt. */
    public static java.util.Optional<Float> setPoint(Fluid fluid) {
        return CastingTable.get().melt(new FluidStack(fluid, 1)).map(m -> m.freezing().value());
    }

    /** Forget a piece's peak (it was emptied). */
    public void clear(long key) {
        peaks.remove(key);
    }

    /** The share of the way from the piece's peak to its set point still to go, 0 (set) to 1 (as hot as it has been seen). */
    public float left(long key, float tu, float setPoint) {
        float peak = peaks.merge(key, tu, Math::max);
        return peak <= setPoint ? 0f : Mth.clamp((tu - setPoint) / (peak - setPoint), 0f, 1f);
    }

    public static Phase phase(float left, boolean set) {
        return set || left <= 0f ? Phase.SET : left <= SETTING_AT ? Phase.SETTING : Phase.MOLTEN;
    }

    /** The word, with the temperature after it when an instrument for it is carried. */
    public static Component reading(Phase phase, float tu) {
        Component word = phase.word();
        return Readout.instrumented(Quantity.TEMPERATURE, tu)
                ? word.copy().append(" (").append(Readout.temperatureReading(new Tu(tu))).append(")") : word;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.server.level.ServerPlayer;

/**
 * The heat pump in a chestplate under power, as the casts that use one read it: how much heat it moves, and the suit it can leave that heat in.
 *
 * @param power what the module gives, 1 for a pump on four turns of copper
 */
public record PumpDrive(float power) {

    /** The module power a sound pump has on four turns of copper, half of what {@code MECHANISM_AMPS} asks for, and the most a finer one counts for against it. */
    private static final float WELL_BUILT = 0.5f, MOST = 1.5f;

    /** The pump {@code p} could use now, or null: none fitted, no charge, or cut out by heat. */
    @Nullable
    public static PumpDrive of(ServerPlayer p) {
        float[] m = SuitServer.running(p, SuitCast.VENT, SuitModules.PUMP);
        return m == null ? null : new PumpDrive(Math.min(MOST, m[SuitModules.PUMP] / WELL_BUILT));
    }

    /** Pays {@code eu} of pumping: charge, and the pump's own heat. */
    public void run(ServerPlayer p, float eu) {
        SuitServer.wind(p, eu);
    }

    /** Leaves {@code heat} in the suit, toward its cut-out. */
    public static void store(ServerPlayer p, Tu heat) {
        SuitServer.warm(p, heat.value());
    }

    /** Takes {@code heat} back out of the suit, whether or not it still runs. */
    public static void release(ServerPlayer p, Tu heat) {
        SuitServer.shed(p, heat.value());
    }

    /** How far over the air round it {@code p}'s suit is, 0 when it is no warmer. */
    public static Tu over(ServerPlayer p) {
        return new Tu(Math.max(0f, SuitServer.heatOf(p) - AmbientTable.at(p.level(), p.blockPosition()).value()));
    }
}

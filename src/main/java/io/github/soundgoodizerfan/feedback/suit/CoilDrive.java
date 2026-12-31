// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;

import net.minecraft.server.level.ServerPlayer;

/**
 * A field coil under power, as the casts that use one read it: the chestplate's, or the boots'. A long core reaches farther and a short one pulls
 * harder, as the electromagnet switch has it. The switch itself need not be on.
 *
 * @param power what the module gives, 1 for an iron core on four turns of copper
 * @param core  the core's length as a share of its range
 * @param cell  whether the module holds a cell, to let the field go at once
 */
public record CoilDrive(float power, float core, boolean cell, int piece) {

    /** The module power an iron core has on four turns of copper, half of what {@code MECHANISM_AMPS} asks for, and the most a finer coil counts for against it. */
    private static final float WELL_BUILT = 0.5f, MOST = 1.5f;

    /** The coil {@code p} could use now on the chest, or in the {@code boots}; null: none fitted, no charge, or cut out by heat. */
    @Nullable
    public static CoilDrive of(ServerPlayer p, boolean boots) {
        if (!SuitServer.live(p))
            return null;
        float[] m = ExoSuit.of(p).mod();
        int f = boots ? SuitModules.MAGBOOT : SuitModules.MAGNET;
        if (m == null || m[f] <= 0f)
            return null;
        return new CoilDrive(Math.min(MOST, m[f] / WELL_BUILT), SuitModules.arg(m, f), (SuitModules.supports(m, f) & Fig.SUP_CELL) != 0, boots ? SuitModules.FEET : SuitModules.CHEST);
    }

    /** How far the field reaches, against a middling core's. */
    public double reach() {
        return 0.7 + 0.6 * core;
    }

    /** How hard the field pulls, against a middling core's at full power. */
    public float pull() {
        return power * (1.2f - core) / 0.7f;
    }

    /** Pays {@code eu} of field: charge, and the coil's heat. */
    public void run(ServerPlayer p, float eu) {
        SuitServer.wind(p, eu, piece);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.mana;

import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;

/** Invented figures for the Amperellia and its collector (Botania interop). */
public final class ManaTuning {

    /** The band the collector offers, its most amps, and its buffer in Eu. */
    public static final VoltageBand BAND = VoltageBand.LV;
    public static final float AMPS = 2f, CAPACITY_EU = 120f;
    /** Mana the flower draws from a pool for each spark, ticks between sparks, and the reach to a pool in blocks. */
    public static final int MANA_PER_SPARK = 40, SPARK_EVERY = 20, POOL_REACH = 10;
    /** Eu a mana point becomes in a collector with no wear. */
    public static final float EU_PER_MANA = 0.12f;
    /** Wear (0 to 1) a spark that finds the buffer full adds: misuse only, never uptime. Efficiency falls by {@link #WEAR_LOSS} of it, to a floor. */
    public static final float OVERLOAD_WEAR = 0.004f, WEAR_LOSS = 0.8f;

    private ManaTuning() {
    }
}

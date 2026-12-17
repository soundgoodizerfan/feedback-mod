// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.turbinestage;

/** Tuning for multistage turbine rotor stages. Every figure is invented. */
public final class StageTuning {

    private StageTuning() {
    }

    /** The coolest steam (Tu) a stage still takes work from, a lone steam turbine's being 150: the stages are built for the tail of the expansion. */
    public static final float STAGE_MIN_TU = 100f;

    /** Steam under this (Tu) is wet: droplets pit the blades of the stage it reaches. */
    public static final float STAGE_WET_TU = 130f;

    /** Full capacity of one stage with new blades (Su). */
    public static final float STAGE_CAPACITY_SU = 48f;

    /** Blade condition lost a tick in wet steam, the yield strength that halves it, and the condition below which blades do not wear. */
    public static final float STAGE_WET_WEAR_PER_TICK = 0.0004f, STAGE_YIELD_REF = 50f, STAGE_BLADE_FLOOR = 0.2f;
}

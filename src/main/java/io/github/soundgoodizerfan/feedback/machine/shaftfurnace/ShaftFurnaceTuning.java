// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.shaftfurnace;

/** Tuning for the shaft furnace. Every figure is invented. */
public final class ShaftFurnaceTuning {

    private ShaftFurnaceTuning() {
    }

    /** Ticks the burden takes to come down through the hearth's own height, and per course of shaft above it (the time in the rising gas). */
    public static final int DESCENT_BASE_TICKS = 200, DESCENT_COURSE_TICKS = 100;

    /** Reduction a course adds: the share of the ore reduced is {@code 1 - e^(-K x (courses + 1))}. */
    public static final float REDUCTION_PER_COURSE = 0.6f;

    /** Courses past which the burden is in the gas too long and takes up carbon: each course over costs this share of a fuel item more. */
    public static final int OPTIMAL_COURSES = 5;
    public static final float OVERRUN_FUEL_PER_COURSE = 0.5f;

    /** A tuyere's air buffer (mB), what the blast takes each tick, and its hydrogen tank (mB), the most a tuyere blows a tick, and what a hydrogen-reduced ore takes. */
    public static final float TUYERE_AIR_MAX = 60f, AIR_PER_TICK = 1f;
    public static final int TUYERE_H2_MAX = 1000, HYDROGEN_MB_PER_ORE = 450;

    /** Tuyeres that make a full blast: fewer slow the descent in proportion. */
    public static final int FULL_BLAST_TUYERES = 4;

    /** The flame (Tu) cast iron needs of its fuel, and the lining's service temperature (Tu) when none is set. */
    public static final float CAST_IRON_FLAME_TU = 1400f, BARE_LINING_TU = 800f;

    /** Lining condition lost a tick per share of the flame over the lining's service temperature, and the condition it never falls below. */
    public static final float LINING_WEAR_PER_TICK = 0.002f, LINING_FLOOR = 0.2f;
}

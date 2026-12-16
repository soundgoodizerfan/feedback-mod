// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;

/**
 * One belt between two pulleys, one tick: the near pulley's run is driven from the far one's, and slips, wears and loads the far run, in one
 * place for a pulley block and a pulley voxel alike.
 *
 * <h2>What a belt does</h2>
 * The near run follows the far pulley's speed across the two radii and gearings, as a {@link Coupling}. A belt carries only so much
 * torque ({@link FTuning#BELT_CAPACITY_SU} times its condition, on the near pulley's shaft): past it the belt slips, so the run is driven
 * slower in proportion and the belt wears for what it slipped. What it carries loads the far run, referred across the radii and the two
 * gearings by {@link Referral#across}, so a belt moves power and not torque.
 */
public final class BeltDrive {

    private BeltDrive() {
    }

    /** What a tick of belt did: the belt's condition afterwards, and whether anything went across. */
    public record Result(float condition, boolean transmitting) {
    }

    /**
     * @param near      the run the near pulley is on, which must have no source of its own (the caller checks).
     * @param far       the run the far pulley is on.
     * @param farRpm    the far pulley's own speed, signed.
     */
    public static Result step(RotationNetwork near, float nearRatio, float nearRadius, RotationNetwork far, float farRpm, float farRadius,
            float farRatio, float condition) {
        float desired = farRpm * farRadius / nearRadius / nearRatio;
        float demand = near.getLoadSu().value();
        float capacity = FTuning.BELT_CAPACITY_SU.value() * condition;
        float carried = Math.min(demand, capacity);
        if (demand > capacity) {
            desired *= capacity / demand;
            condition = Math.max(FTuning.BELT_CONDITION_FLOOR, condition - (demand - capacity) * FTuning.BELT_WEAR_PER_SU_SLIPPED);
        }
        near.couple(new Coupling(new Rpm(desired), new Su(Math.max(demand, capacity)), nearRatio));
        far.carry(Referral.across(new Su(carried), nearRatio, nearRadius, farRatio, farRadius));
        return new Result(condition, desired != 0);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.shaft;

import io.github.soundgoodizerfan.feedback.core.FTuning;

/**
 * A flywheel's rim strain, once: a rim turned faster than it holds without strain loses condition by {@link FTuning#FLYWHEEL_WEAR_PER_OVER} a
 * tick per unit of fractional overspeed, to {@link FTuning#FLYWHEEL_CONDITION_FLOOR} and never to a burst. A flywheel, full size or
 * hosted in a voxel ({@link ShaftBlockEntity}), asks here; the rim limit itself is {@code ShaftBlockEntity#rim}, read by the tick and the reach alike.
 */
public final class RimStrain {

    private RimStrain() {
    }

    /** The condition after a tick at {@code rpm} on a rim that holds {@code rimRpm}; {@code share} scales the wear (an attuned machine's). Unchanged when the rim is not over. */
    public static float worn(float condition, float rpm, float rimRpm, float share) {
        float over = Math.abs(rpm) / rimRpm - 1f;
        if (over <= 0f || condition <= FTuning.FLYWHEEL_CONDITION_FLOOR)
            return condition;
        return Math.max(FTuning.FLYWHEEL_CONDITION_FLOOR, condition - FTuning.FLYWHEEL_WEAR_PER_OVER * over * share);
    }
}

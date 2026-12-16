// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Su;

/**
 * Gear-ratio referral, in one place: how a figure stated on a member's own shaft reads on the run's shaft, and across a coupling to
 * another run.
 *
 * <h2>The rule</h2>
 * A member turns {@code |ratio|} times as fast as the run. Power is the same each side of a gear train, so a torque on the member's
 * shaft is {@code |ratio|} times that on the run's; friction (a torque per RPM) and inertia (mass hard to speed up) pick up the
 * factor twice, so go by the ratio squared. Every ledger entry, belt, splitter, motor and outside push calls this and nothing else
 * does the arithmetic.
 */
public final class Referral {

    private Referral() {
    }

    /** A torque on a member's own shaft, as the run's shaft carries it. */
    public static Su torque(Su onShaft, float ratio) {
        return new Su(onShaft.value() * Math.abs(ratio));
    }

    /** The torque a member's shaft carries for {@code onRun} torque on its run's. */
    public static Su toShaft(Su onRun, float ratio) {
        return new Su(ratio == 0f ? 0f : onRun.value() / Math.abs(ratio));
    }

    /** A signed torque on a member's own shaft (positive along the member's own turning), as the run's shaft carries it: the sign follows the ratio's. */
    public static Su push(Su onShaft, float ratio) {
        return new Su(onShaft.value() * ratio);
    }

    public static Drag drag(Drag onShaft, float ratio) {
        return new Drag(onShaft.suPerRpm() * ratio * ratio);
    }

    public static Inertia inertia(Inertia onShaft, float ratio) {
        return new Inertia(onShaft.suTicksPerRpm() * ratio * ratio);
    }

    /**
     * A torque on one run, read on another it is coupled to through a belt or a gear pair: down to the near member's shaft, across
     * the near member's pitch radius to the far one's (the force at the rim is the same, so the torque goes by the radii), and up to the far run.
     * A splitter's two members, which turn the same speed, pass radius 1 for both.
     */
    public static Su across(Su onNearRun, float nearRatio, float nearRadius, float farRatio, float farRadius) {
        if (nearRatio == 0f || nearRadius == 0f)
            return new Su(0f);
        return torque(new Su(toShaft(onNearRun, nearRatio).value() * farRadius / nearRadius), farRatio);
    }
}

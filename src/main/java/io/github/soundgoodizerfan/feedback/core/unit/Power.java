// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.unit;

import io.github.soundgoodizerfan.feedback.core.electric.ElectricTuning;

/**
 * Mechanical power, in {@code Su x RPM}: what a torque delivers at a speed.
 *
 * <h2>The only way from torque to power</h2>
 * An {@link Su} is a torque and never a power. Power exists only as the product of a torque and a speed, so this type has no public
 * constructor from a bare float: it is built from a torque and a speed ({@link #of}) or from the electric side's Eu a tick
 * ({@link #ofEuPerTick}), and read back out as the torque it is at a speed ({@link #torqueAt}) or as Eu a tick. Code that wants to
 * multiply an Su by an RPM, or compare an Su to a power, has nowhere to do it without going through here, which is how the
 * drift between "Su is a ledger" and "Su is a torque" (a dynamotor that assumed one while the network did the other) stays out.
 */
public final class Power {

    private final float suRpm;

    private Power(float suRpm) {
        this.suRpm = suRpm;
    }

    /** The power {@code torque} delivers at {@code speed}; direction does not matter, so the magnitude. */
    public static Power of(Su torque, Rpm speed) {
        return new Power(Math.abs(torque.value() * speed.value()));
    }

    /** The mechanical power that {@code eu} Eu a tick of electricity is the other side of (a generator's draw, a motor's feed). */
    public static Power ofEuPerTick(float eu) {
        return new Power(Math.abs(eu) / ElectricTuning.EU_PER_SU_RPM);
    }

    /** The torque this power is at {@code speed}; zero while stopped. */
    public Su torqueAt(Rpm speed) {
        return new Su(speed.value() == 0f ? 0f : suRpm / Math.abs(speed.value()));
    }

    /** The Eu a tick of electricity this power is the other side of. */
    public float euPerTick() {
        return suRpm * ElectricTuning.EU_PER_SU_RPM;
    }

    /** The power in Su x RPM, for display and comparison against another power only. */
    public float suRpm() {
        return suRpm;
    }
}

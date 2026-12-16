// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.unit;

/**
 * Torque -- what a rotational network carries, and what its sources can supply, in the run's own shaft.
 *
 * <h2>Create's word, a torque's meaning, never speed</h2>
 * Borrowed from Create, because a large number of players already know the word, but it is a torque and nothing else:
 * power is {@code Su x RPM} everywhere (a dynamotor's Eu, a crank linkage's blows, a machine's work). Gearing trades the two
 * and keeps the product, so the network refers each member's Su to its own shaft through the member's gear ratio
 * ({@code RotationNetwork}). {@code Su} is never rotational speed: that is {@link Rpm}, they are independent, and a network can be
 * fast and unloaded or slow and overstressed.
 *
 * <h2>It sums network-wide, which is why distance is free and sprawl is not</h2>
 * Every machine's demand and every bearing's friction land in one ledger for the whole connected
 * run, so moving a machine nearer its generator saves nothing -- the shafts in between were
 * already turning. What costs is having more of them, including on a branch nobody is using.
 * That falls out of the ledger rather than being a rule, and it is the reason a factory's layout
 * is a real decision instead of a pipe-length optimisation.
 */
public record Su(float value) implements Unit {

    @Override
    public float raw() {
        return value;
    }

    @Override
    public String unitKey() {
        return "feedback.unit.su";
    }
}

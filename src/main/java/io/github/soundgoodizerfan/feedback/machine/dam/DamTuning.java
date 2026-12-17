// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.dam;

import io.github.soundgoodizerfan.feedback.core.unit.Rpm;

/** Tuning for the dam and penstock. Every figure is invented. */
public final class DamTuning {

    private DamTuning() {
    }

    /** The runner's speed, and the supply (Su) each block of head gives: power is head, since the throat passes the same flow whatever the water above. */
    public static final Rpm RUNNER_RPM = new Rpm(120f);

    public static final float SU_PER_HEAD = 12f;
}

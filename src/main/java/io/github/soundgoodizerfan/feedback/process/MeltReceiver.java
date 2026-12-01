// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.neoforged.neoforge.fluids.FluidStack;

/** Something a melt can be poured into by a faucet or a held bucket: the casting basin and the casting table. */
public interface MeltReceiver {

    /** Takes what it can of {@code offered}, poured at {@code pourTu}; returns the mB taken. */
    int pourIn(FluidStack offered, Tu pourTu);
}

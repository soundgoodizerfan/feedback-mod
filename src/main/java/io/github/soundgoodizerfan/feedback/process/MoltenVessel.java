// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Something that can hold a melt -- the crucible and the thermal vessel, so far.
 *
 * <h2>Why a tank</h2>
 * The tank is a view the molds, bucket and faucet read directly; a pipe goes through the vessel's fluid face
 * ({@code machine/vessel/MeltFace}), which fills and drains through the same ledger calls ({@link #addMolten}, {@link #onDrained}).
 */
public interface MoltenVessel extends ThermalBody {

    FluidTank getTank();

    /**
     * {@link #getTank()} hands out a real, mutable {@link FluidTank}, so a mold draining it
     * happens directly against that tank rather than through this interface. Most implementers
     * have nothing else to keep in sync and can ignore this; the crucible overrides it because
     * its tank is a computed view over a separate ledger (see its {@code AlloyMix}) that a bare
     * drain would otherwise leave stale.
     */
    default void onDrained(FluidStack drained) {
    }

    /**
     * Puts molten metal into the vessel (a dip that turns the bath into another fluid). Returns what
     * went in. The crucible overrides it to go through its alloy ledger.
     */
    default int addMolten(FluidStack stack) {
        return getTank().fill(stack, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    }
}

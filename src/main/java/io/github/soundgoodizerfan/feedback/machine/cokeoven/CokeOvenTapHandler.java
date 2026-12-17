// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.cokeoven;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** What a pipe sees at the oven's tap: what the charge gave off, drain only. Nothing is pushed into the oven this way. */
public class CokeOvenTapHandler implements IFluidHandler {

    private final CokeOvenPortBlockEntity port;

    /** The port is held, not the oven: a pipe that caches this handler keeps it across the box forming and breaking. */
    public CokeOvenTapHandler(CokeOvenPortBlockEntity port) {
        this.port = port;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return port.oven().map(o -> o.getTank().getFluid()).orElse(FluidStack.EMPTY);
    }

    @Override
    public int getTankCapacity(int tank) {
        return port.oven().map(o -> o.getTank().getCapacity()).orElse(0);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return false;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return getFluidInTank(0).is(resource.getFluid()) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        var found = port.oven();
        if (found.isEmpty())
            return FluidStack.EMPTY;
        FluidStack drained = found.get().getTank().drain(maxDrain, action);
        if (action.execute() && !drained.isEmpty())
            found.get().onDrained(drained);
        return drained;
    }
}

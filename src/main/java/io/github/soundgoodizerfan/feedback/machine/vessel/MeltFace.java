// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.vessel;

import io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The fluid face of a crucible or smeltery for pipes: a molten metal fills and drains through the vessel's alloy ledger, the same way
 * a pour into it ({@link ThermalVesselCore#addMolten}) and a mold or faucet drawing from it ({@link ThermalVesselCore#onDrained}) do.
 * A fill takes only a molten fluid of a known material, up to the room the ledger has, and a vessel holding a foreign fluid takes none;
 * a drain gives the top layer of the melt, stamped at the vessel's own heat. A simulated call changes nothing. The arc hearth keeps
 * its own face ({@code HearthFluidFace}).
 */
public record MeltFace(ThermalVesselCore vessel) implements IFluidHandler {

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return vessel.getTank().getFluid();
    }

    @Override
    public int getTankCapacity(int tank) {
        return vessel.getTank().getCapacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return isMelt(stack.getFluid());
    }

    /** Whether {@code fluid} is a molten metal of a material the tables know. */
    static boolean isMelt(Fluid fluid) {
        var id = BuiltInRegistries.FLUID.getKey(fluid);
        return id.getPath().startsWith("molten_")
                && io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials().containsKey(id.withPath(id.getPath().substring("molten_".length())));
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !isMelt(resource.getFluid()) || !vessel.takesMelt())
            return 0;
        int amount = Math.min(resource.getAmount(), vessel.freeSpace());
        if (amount <= 0)
            return 0;
        if (action.execute())
            vessel.addMolten(FluidHeat.bare(resource).copyWithAmount(amount));
        return amount;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        FluidStack top = top();
        if (top.isEmpty() || !FluidStack.isSameFluid(top, resource))
            return FluidStack.EMPTY;
        return take(top, resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack top = top();
        return top.isEmpty() ? FluidStack.EMPTY : take(top, maxDrain, action);
    }

    /** What an open outlet takes: the top layer, only while the ledger (not a foreign fluid) holds the tank. */
    private FluidStack top() {
        return vessel.ledgerHeld() ? vessel.getTank().getFluid() : FluidStack.EMPTY;
    }

    private FluidStack take(FluidStack top, int max, FluidAction action) {
        int amount = Math.min(max, top.getAmount());
        if (amount <= 0)
            return FluidStack.EMPTY;
        FluidStack drawn = FluidHeat.bare(top).copyWithAmount(amount);
        if (action.execute())
            vessel.onDrained(drawn);
        return FluidHeat.stamp(drawn, vessel.getTemperature().value());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.gastank;

import io.github.soundgoodizerfan.feedback.core.fluid.FluidTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.column.PetrochemTuning;
import io.github.soundgoodizerfan.feedback.core.fluid.FluidNetwork;
import io.github.soundgoodizerfan.feedback.core.hazard.PressureBurst;
import io.github.soundgoodizerfan.feedback.core.hazard.PressureHolder;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * A large pressure vessel for gas (spec 8.3). Pressure is what it holds over its volume; held over
 * the vessel danger line it is a {@link PressureBurst} holder like the boiler: nothing under the
 * line, a climbing chance past it, certain at critical, and the gas goes with it. A flare or a
 * consumer is the safe way down; the hazard is only reached by compressing more in than is drawn off.
 */
public class GasTankBlockEntity extends BlockEntity implements PressureHolder, io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder {

    private final HeatedTank gas = new HeatedTank(PetrochemTuning.GAS_TANK_MB, this::setChanged);


    private final FigureStore figures = new FigureStore();
    private final io.github.soundgoodizerfan.feedback.machine.ShellFit hoop = new io.github.soundgoodizerfan.feedback.machine.ShellFit();

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(FDataComponents.BLOCK_FIGURES.get()), input.get(FModular.BUILD.get()), input.get(FModular.FIGURES.get()));
        hoop.set(input.get(FDataComponents.SHRINK_FIT.get()), input.get(FDataComponents.HEAT_CYCLE.get()));
        onFigures();
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        figures.collect(components);
        hoop.collect(components);
    }

    @Override
    public FigureStore figures() {
        return figures;
    }

    /** The design rides to the client so the shell takes its metal's colour. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    /** A built tank holds the room its shell was baked with, not the fixed 16000 mB. */
    private void onFigures() {
        gas.setCapacity(Math.round(figures.get("Capacity", PetrochemTuning.GAS_TANK_MB)));
    }

    private float mbPerPu() {
        return figures.get("MbPerPu", PetrochemTuning.GAS_TANK_MB_PER_PU);
    }

    /** How sound the shell is, 1 as built: it wears above its danger line, and a worn shell's lines are lower ({@code MachineKinds#vessel}). */
    private float shellCondition() {
        return figures.get("Condition", 1f);
    }

    /** The shell's temperature: the room, or a fire under it. */
    private float shellTu() {
        float ambient = io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level, worldPosition).value();
        return level == null ? ambient : Math.max(ambient, io.github.soundgoodizerfan.feedback.core.thermal.HeatSource.at(level, worldPosition).value());
    }

    private Pu danger() {
        return new Pu(figures.get("Danger", FluidTuning.PRESSURE_VESSEL_DANGER_PU.value()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.lines(shellCondition()) * hoop.lines(figures.design(), shellTu()));
    }

    private Pu critical() {
        return new Pu(figures.get("Critical", FluidTuning.PRESSURE_VESSEL_CRITICAL_PU.value()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.lines(shellCondition()) * hoop.lines(figures.design(), shellTu()));
    }

    public GasTankBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.GAS_TANK.get(), pos, state);
    }

    public HeatedTank getGas() {
        return gas;
    }

    /**
     * What a pipe sees: a tank takes passive flow only up to 80% of its danger line, so a plain well or
     * pipe never over-fills it; a compressor feeds it through {@link #compressedFill} and can.
     */
    public net.neoforged.neoforge.fluids.capability.IFluidHandler getPort() {
        return new net.neoforged.neoforge.fluids.capability.IFluidHandler() {
            @Override
            public int getTanks() {
                return 1;
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                return gas.getFluid();
            }

            @Override
            public int getTankCapacity(int tank) {
                return gas.getCapacity();
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return gas.isFluidValid(stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                int room = (int) (danger().value() * 0.8f * mbPerPu()) - gas.getFluidAmount();
                return room <= 0 ? 0 : gas.fill(resource.copyWithAmount(Math.min(room, resource.getAmount())), action);
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return gas.drain(resource, action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return gas.drain(maxDrain, action);
            }
        };
    }

    public int compressedFill(FluidStack stack, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
        return gas.fill(stack, action);
    }

    @Override
    public Pu getPressure() {
        return new Pu(gas.getFluidAmount() / mbPerPu());
    }

    public void tickServer() {
        if (level == null)
            return;
        if (gas.isEmpty()) {
            // An empty tank has nothing to wear it, and is where a mending shell is closed up.
            if (shellCondition() < 1f) {
                float healed = io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.vessel(level, worldPosition, figures.design(), shellCondition(), 0f, 1f, 2f);
                if (healed != shellCondition())
                    figures.put("Condition", healed);
            }
            return;
        }
        gas.relax(AmbientTable.at(level, worldPosition));
        if (level.getGameTime() % 20 == 0) {
            float lost = hoop.work(figures.design(), shellTu(), getPressure().value() / danger().value());
            if (lost > 0f)
                figures.put("Condition", Math.max(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.BOND_CONDITION_FLOOR, shellCondition() - lost));
        }
        float relief = figures.get("Relief", 0f);
        if (relief > 0 && getPressure().value() > danger().value() * PetrochemTuning.RELIEF_OPENS_AT)
            gas.drain(Math.round(relief), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        float worn = io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.vessel(level, worldPosition, figures.design(), shellCondition(), getPressure().value(), danger().value(), critical().value());
        if (worn != shellCondition())
            figures.put("Condition", worn);
        if (PressureBurst.fails(getPressure(), danger(), critical(),
                level.random)) {
            gas.setFluid(FluidStack.EMPTY);
            PressureBurst.burst(level, worldPosition, MachineTuning.BOILER_BURST_POWER * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.blastShare(figures.design()));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        figures.save(tag, registries);
        hoop.save(tag);
        tag.put("Gas", gas.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        figures.load(tag, registries);
        hoop.load(tag);
        onFigures();
        if (tag.contains("Gas"))
            gas.readFromNBT(registries, tag.getCompound("Gas"));
    }
}

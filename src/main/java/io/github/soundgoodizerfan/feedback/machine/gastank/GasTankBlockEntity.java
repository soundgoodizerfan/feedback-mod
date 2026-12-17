// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.gastank;

import io.github.soundgoodizerfan.feedback.core.fluid.FluidTuning;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure;
import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Joinable;
import io.github.soundgoodizerfan.feedback.core.multiblock.Pooled;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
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
public class GasTankBlockEntity extends BlockEntity implements Pooled, PressureHolder, io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder {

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

    private float ownMbPerPu() {
        return figures.get("MbPerPu", PetrochemTuning.GAS_TANK_MB_PER_PU);
    }

    /** A joined tank holds the sum of its blocks over the sum of their volumes: one pressure. */
    private float mbPerPu() {
        float sum = 0f;
        for (GasTankBlockEntity m : members())
            sum += m.ownMbPerPu();
        return sum;
    }

    private float ownCondition() {
        return figures.get("Condition", 1f);
    }

    /** The joined tank is as sound as its worst member. */
    private float shellCondition() {
        float worst = 1f;
        for (GasTankBlockEntity m : members())
            worst = Math.min(worst, m.ownCondition());
        return worst;
    }

    private void setCondition(float to) {
        float by = to - shellCondition();
        for (GasTankBlockEntity m : members())
            m.figures.put("Condition", Math.max(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.BOND_CONDITION_FLOOR, Math.min(1f, m.ownCondition() + by)));
    }

    // --- joined ----------------------------------------------------------------------------

    private static final JoinRule JOIN = JoinRule.all(VesselTuning.JOINED_MAX_BLOCKS, JoinedStructure::new);
    private Structure structure;

    @Override
    public JoinRule join() {
        return JOIN;
    }

    @Override
    public Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(Structure structure) {
        this.structure = structure;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        Multiblocks.load(this);
    }

    @Override
    public void setRemoved() {
        Multiblocks.remove(this);
        super.setRemoved();
    }

    private JoinedStructure joined() {
        return structure instanceof JoinedStructure j && !j.cells().isEmpty() ? j : null;
    }

    private GasTankBlockEntity lead() {
        JoinedStructure j = joined();
        return j != null && j.leader() instanceof GasTankBlockEntity b ? b : this;
    }

    private java.util.List<GasTankBlockEntity> members() {
        JoinedStructure j = joined();
        if (j == null)
            return java.util.List.of(this);
        var out = new java.util.ArrayList<GasTankBlockEntity>();
        for (Joinable p : j.cells())
            if (p instanceof GasTankBlockEntity b)
                out.add(b);
        return out;
    }

    @Override
    public java.util.List<? extends net.neoforged.neoforge.fluids.capability.templates.FluidTank> pooledTanks() {
        return java.util.List.of(gas);
    }

    @Override
    public int baseCapacity(int tank) {
        return Math.round(figures.get("Capacity", PetrochemTuning.GAS_TANK_MB));
    }

    /** The shell's temperature: the room, or a fire under it. */
    private float shellTu() {
        float ambient = io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable.at(level, worldPosition).value();
        return level == null ? ambient : Math.max(ambient, io.github.soundgoodizerfan.feedback.core.thermal.HeatSource.at(level, worldPosition).value());
    }

    /** The joined tank bursts as one, at the line of its weakest member. */
    private Pu danger() {
        float weakest = Float.MAX_VALUE;
        for (GasTankBlockEntity m : members())
            weakest = Math.min(weakest, m.figures.get("Danger", FluidTuning.PRESSURE_VESSEL_DANGER_PU.value()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.lines(m.ownCondition()) * m.hoop.lines(m.figures.design(), shellTu()));
        return new Pu(weakest);
    }

    private Pu critical() {
        float weakest = Float.MAX_VALUE;
        for (GasTankBlockEntity m : members())
            weakest = Math.min(weakest, m.figures.get("Critical", FluidTuning.PRESSURE_VESSEL_CRITICAL_PU.value()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.lines(m.ownCondition()) * m.hoop.lines(m.figures.design(), shellTu()));
        return new Pu(weakest);
    }

    public GasTankBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.GAS_TANK.get(), pos, state);
    }

    /** The pooled gas of the whole joined tank, whichever block is asked. */
    public HeatedTank getGas() {
        return lead().gas;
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
                return getGas().getFluid();
            }

            @Override
            public int getTankCapacity(int tank) {
                return getGas().getCapacity();
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return getGas().isFluidValid(stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                int room = (int) (danger().value() * 0.8f * mbPerPu()) - getGas().getFluidAmount();
                return room <= 0 ? 0 : getGas().fill(resource.copyWithAmount(Math.min(room, resource.getAmount())), action);
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return getGas().drain(resource, action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return getGas().drain(maxDrain, action);
            }
        };
    }

    public int compressedFill(FluidStack stack, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
        return getGas().fill(stack, action);
    }

    @Override
    public Pu getPressure() {
        return new Pu(getGas().getFluidAmount() / mbPerPu());
    }

    public void tickServer() {
        if (level == null || lead() != this)
            return;
        if (gas.isEmpty()) {
            // An empty tank has nothing to wear it, and is where a mending shell is closed up.
            if (shellCondition() < 1f) {
                float healed = io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.vessel(level, worldPosition, figures.design(), shellCondition(), 0f, 1f, 2f);
                if (healed != shellCondition())
                    setCondition(healed);
            }
            return;
        }
        gas.relax(AmbientTable.at(level, worldPosition));
        if (level.getGameTime() % 20 == 0) {
            float lost = hoop.work(figures.design(), shellTu(), getPressure().value() / danger().value());
            if (lost > 0f)
                setCondition(shellCondition() - lost);
        }
        float relief = 0f;
        for (GasTankBlockEntity m : members())
            relief += m.figures.get("Relief", 0f);
        if (relief > 0 && getPressure().value() > danger().value() * PetrochemTuning.RELIEF_OPENS_AT)
            gas.drain(Math.round(relief), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        float worn = io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.vessel(level, worldPosition, figures.design(), shellCondition(), getPressure().value(), danger().value(), critical().value());
        if (worn != shellCondition())
            setCondition(worn);
        if (PressureBurst.fails(getPressure(), danger(), critical(),
                level.random)) {
            gas.setFluid(FluidStack.EMPTY);
            // Energy is pressure times volume: the blast grows with the cube root of the blocks, and the whole tank goes.
            var all = members();
            for (GasTankBlockEntity m : all)
                if (m != this)
                    level.removeBlock(m.worldPosition, false);
            PressureBurst.burst(level, worldPosition, MachineTuning.BOILER_BURST_POWER * (float) Math.cbrt(all.size()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.blastShare(figures.design()));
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

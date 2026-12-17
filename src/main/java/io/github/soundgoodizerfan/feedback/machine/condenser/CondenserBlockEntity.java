// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.condenser;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.column.PetrochemTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Catchup;
import io.github.soundgoodizerfan.feedback.core.thermal.FireSpan;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;

/**
 * A reverse boiler: steam in, water out, and the heat the boiler spent making the steam comes
 * back into this block's own body.
 *
 * <h2>Why it has a temperature at all</h2>
 * Condensing gives up exactly the {@link PetrochemTuning#BOILER_WORK_PER_MB_STEAM} the boiler paid, so
 * every mB condensed warms this {@link ThermalBody}, and it condenses only while it is below
 * {@link MachineTuning#BOILER_WORKING_TU} -- a condenser at boiling point condenses nothing. Left to its
 * own leak it settles at a trickle. Anything that takes heat out of a {@code ThermalBody} speeds it
 * up, and nothing here names one: a Heat Exchanger against a cold body works, and a Heat Exchanger
 * against the <em>boiler</em> hands the heat back to where it came from. Nobody wrote that loop.
 * <p>
 * It takes steam of any temperature by tag (condensing live steam is allowed, and wasteful), pulling
 * from neighbours the way the engine pulls, and offers its water to anything that drains it -- a
 * pump, a bucket, a pipe.
 */
public class CondenserBlockEntity extends BlockEntity implements io.github.soundgoodizerfan.feedback.core.thermal.HeatedTanks, ThermalBody,
        io.github.soundgoodizerfan.feedback.core.multiblock.Pooled, io.github.soundgoodizerfan.feedback.core.multiblock.Part {

    private float temperature = ThermalTuning.AMBIENT_TU.value();
    /** Away-time bookkeeping: see {@link Catchup}. */
    private final Catchup offline = new Catchup();

    private final HeatedTank steamTank = new HeatedTank(PetrochemTuning.CONDENSER_TANK_MB,
            stack -> stack.is(FTags.STEAM) || ThermalProcessTable.get().condensing(stack).isPresent(), this::setChanged);
    private final HeatedTank waterTank = new HeatedTank(PetrochemTuning.CONDENSER_TANK_MB, this::setChanged);

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.CONDENSER.get(), pos, state);
    }

    @Override
    public java.util.List<HeatedTank> heatedTanks() {
        return java.util.List.of(getSteamTank(), getWaterTank());
    }

    /** The pooled steam of the whole joined condenser, whichever block is asked. */
    public HeatedTank getSteamTank() {
        return lead().steamTank;
    }

    public HeatedTank getWaterTank() {
        return lead().waterTank;
    }

    // --- joined: side by side or stacked, condensers pool one body ------------------------------

    private static final io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule JOIN = io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule.all(
            io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning.JOINED_MAX_BLOCKS, io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure::new);

    /** A condenser on top of a column's trays is that column's top, not a joined one. */
    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule join() {
        return rule() == null ? JOIN : null;
    }

    private io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure joined() {
        return structure instanceof io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure j && !j.cells().isEmpty() ? j : null;
    }

    private CondenserBlockEntity lead() {
        var j = joined();
        return j != null && j.leader() instanceof CondenserBlockEntity b ? b : this;
    }

    private java.util.List<CondenserBlockEntity> members() {
        var j = joined();
        if (j == null)
            return java.util.List.of(this);
        var out = new java.util.ArrayList<CondenserBlockEntity>();
        for (var p : j.cells())
            if (p instanceof CondenserBlockEntity b)
                out.add(b);
        return out;
    }

    /** Faces of the joined body that touch no other member, over six: the area that rejects heat. */
    private float area() {
        var j = joined();
        return j == null ? 1f : j.exposed() / 6f;
    }

    @Override
    public java.util.List<? extends net.neoforged.neoforge.fluids.capability.templates.FluidTank> pooledTanks() {
        return java.util.List.of(steamTank, waterTank);
    }

    @Override
    public int baseCapacity(int tank) {
        return PetrochemTuning.CONDENSER_TANK_MB;
    }

    @Override
    public float pooledTemperature() {
        return temperature;
    }

    @Override
    public void setPooledTemperature(float tu) {
        temperature = tu;
    }

    @Override
    public Tu getTemperature() {
        return new Tu(lead().temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        lead().temperature = tu.value();
    }

    @Override
    public ThermalMass getThermalMass() {
        return new ThermalMass(PetrochemTuning.condenserMass().workPerTu() * mass());
    }

    private int mass() {
        var j = joined();
        return j == null ? 1 : j.size();
    }

    /** The joined body rejects heat over its exposed faces, so a bigger one sheds more (and a cube sheds less per block than a row). */
    @Override
    public Conductance getLeak() {
        return new Conductance(PetrochemTuning.CONDENSER_LEAK.workPerTickPerTu() * area());
    }

    public void tickServer() {
        if (level == null || lead() != this)
            return;
        pull();

        Tu ambient = AmbientTable.at(level, worldPosition);
        long away = offline.take(level);
        if (away > 0L)
            Catchup.settle(this, FireSpan.NONE, ambient, away);
        Heat.tick(this, ambient, ambient, false);

        // Contents settle toward the body they sit in.
        steamTank.relax(this);
        waterTank.relax(this);

        var change = ThermalProcessTable.get().condensing(steamTank.getFluid());
        setChanged();
        if (change.isEmpty())
            return;
        var liquid = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(change.get().liquidFluid());
        // A different condensate cannot join what the tank holds; keep the gas rather than lose it.
        if (!waterTank.isEmpty() && waterTank.getFluid().getFluid() != liquid)
            return;
        // Only the room left below boiling can take latent heat, and taking it spends that room.
        float boil = change.get().boil().value();
        int affordable = (int) ((boil - temperature) * getThermalMass().workPerTu() / change.get().latent());
        int amount = Math.min(Math.min(Math.round(PetrochemTuning.CONDENSER_MB_PER_TICK * area()), affordable),
                Math.min(steamTank.getFluidAmount(), waterTank.getSpace()));
        if (amount <= 0)
            return;
        steamTank.drain(amount, IFluidHandler.FluidAction.EXECUTE);
        // The water leaves at the condenser's own temperature, no hotter than boiling.
        waterTank.fill(FluidHeat.stamp(new FluidStack(liquid, amount), Math.min(boil, temperature)),
                IFluidHandler.FluidAction.EXECUTE);
        Heat.warm(this, amount * change.get().latent());
    }

    /** The engine's pull, for condensable steam. See {@code SteamEngineBlockEntity#pull}. */
    private void pull() {
        int needed = steamTank.getSpace();
        var all = members();
        for (CondenserBlockEntity m : all)
            for (Direction face : Direction.values()) {
                if (needed <= 0)
                    return;
                var at = m.worldPosition.relative(face);
                if (level.getBlockEntity(at) instanceof CondenserBlockEntity other && all.contains(other))
                    continue;
                IFluidHandler neighbour = level.getCapability(Capabilities.FluidHandler.BLOCK, at, face.getOpposite());
                if (neighbour == null)
                    continue;
                FluidStack offered = neighbour.drain(needed, IFluidHandler.FluidAction.SIMULATE);
                int fits = offered.isEmpty() ? 0 : steamTank.fill(offered, IFluidHandler.FluidAction.SIMULATE);
                if (fits <= 0)
                    continue;
                FluidStack taken = neighbour.drain(offered.copyWithAmount(fits), IFluidHandler.FluidAction.EXECUTE);
                needed -= steamTank.fill(taken, IFluidHandler.FluidAction.EXECUTE);
            }
    }

    /** Steam in, water out -- the boiler's handler the other way round. */
    // --- the top of a column (spec 6.4): the condenser is a role, and its cold is what makes the cuts --------

    @org.jetbrains.annotations.Nullable
    private io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure;

    @Override
    public String role() {
        return io.github.soundgoodizerfan.feedback.machine.column.ColumnStructure.roleOf(getBlockState(),
                io.github.soundgoodizerfan.feedback.machine.column.ColumnStructure.CONDENSER);
    }

    /** Joins a column from below only; a condenser beside a boiler is not in any column. */
    @Override
    public boolean connects(net.minecraft.core.Direction face) {
        return face == net.minecraft.core.Direction.DOWN;
    }

    /** The column's rule when a column part stands under it; otherwise it is a plain condenser and joins its kind. */
    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.RoleRule rule() {
        return level != null && level.getBlockEntity(worldPosition.below()) instanceof io.github.soundgoodizerfan.feedback.core.multiblock.Part p
                && p.rule() == io.github.soundgoodizerfan.feedback.machine.column.ColumnStructure.RULE
                ? io.github.soundgoodizerfan.feedback.machine.column.ColumnStructure.RULE : null;
    }

    @org.jetbrains.annotations.Nullable
    @Override
    public io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure() {
        return structure;
    }

    @Override
    public void setStructure(@org.jetbrains.annotations.Nullable io.github.soundgoodizerfan.feedback.core.multiblock.Structure structure) {
        this.structure = structure;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.load(this);
    }

    @Override
    public void setRemoved() {
        io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks.remove(this);
        super.setRemoved();
    }

    public IFluidHandler getFluidHandler() {
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 2;
            }

            @Override
            public FluidStack getFluidInTank(int t) {
                return t == 0 ? getSteamTank().getFluid() : getWaterTank().getFluid();
            }

            @Override
            public int getTankCapacity(int t) {
                return t == 0 ? getSteamTank().getCapacity() : getWaterTank().getCapacity();
            }

            @Override
            public boolean isFluidValid(int t, FluidStack stack) {
                return t == 0 && getSteamTank().isFluidValid(stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return getSteamTank().fill(resource, action);
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return getWaterTank().drain(resource, action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return getWaterTank().drain(maxDrain, action);
            }
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("Temperature", temperature);
        tag.put("SteamTank", steamTank.writeToNBT(registries, new CompoundTag()));
        tag.put("WaterTank", waterTank.writeToNBT(registries, new CompoundTag()));
        offline.save(tag, level);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        steamTank.readFromNBT(registries, tag.getCompound("SteamTank"));
        waterTank.readFromNBT(registries, tag.getCompound("WaterTank"));
        offline.load(tag);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.reactor;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.fluid.FluidTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.core.hazard.PressureBurst;
import io.github.soundgoodizerfan.feedback.core.hazard.PressureHolder;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatedTanks;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.geology.CrudeGrade;
import io.github.soundgoodizerfan.feedback.process.ProcessRun;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * One physical operation (spec 7.4): a pressure vessel with a thermal body and a catalyst bed that
 * applies whichever {@code thermal_process} row carrying a {@code reaction} fits what is inside. It
 * names no reaction, product or catalyst; rows are data and a catalyst is an item tag.
 * <p>
 * Progress is TPu-style: it climbs by the row's triangular suitability on Tu, times a pressure
 * factor and the bed's activity, and decays when conditions slip rather than resetting. Over the
 * row's max Tu a row with an {@code over_tu} product makes that instead, so off-window is a worse
 * product and never a lock; inputs are consumed either way. A bed loses activity per mB of bad feed
 * (a crude's sulfur, an over-temperature batch's coke), not per tick.
 * The bed's material (a {@code catalyst} block) sets its activity, sulfur tolerance, regeneration and sinter
 * temperatures; a bed whose item names none uses the {@code FTuning} figures.
 * shortcut: no concentration window beyond "enough of every input"; pressure is the gas held over {@link ReactorTuning#REACTOR_GAS_MB_PER_PU}, there is no compressor yet.
 */
public class ReactorBlockEntity extends io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselCore implements PressureHolder, HeatedTanks, io.github.soundgoodizerfan.feedback.machine.Wearing {

    private static final int INPUT_TANKS = 3;

    private final HeatedTank[] inputs = new HeatedTank[INPUT_TANKS];
    /** Two product tanks: a row may give two fluids (a gas and a liquid left behind), each in the tank that already holds it or the first empty one. */
    private final HeatedTank[] outputs = new HeatedTank[2];
    private ItemStack bed = ItemStack.EMPTY;
    /** The hopper: three slots a row's item inputs are matched against and taken from, one each per batch. */
    private final java.util.List<ItemStack> hopper = new java.util.ArrayList<>(
            java.util.Collections.nCopies(3, ItemStack.EMPTY));
    private float progress;
    /** How sound the steel shell is, 1 as built: an acid or a base in a tank bites it ({@link io.github.soundgoodizerfan.feedback.core.hazard.Corrosion}) and the pressure it gives way at falls with it. */
    private float condition = 1f;
    /** Condition a corroded shell wears down to and no further: a bitten reactor is weak, never gone at once. */
    private static final float CONDITION_FLOOR = 0.3f;
    /** Away-time bookkeeping: see {@link io.github.soundgoodizerfan.feedback.core.thermal.Catchup}. */
    private final io.github.soundgoodizerfan.feedback.core.thermal.Catchup offline = new io.github.soundgoodizerfan.feedback.core.thermal.Catchup();
    @Nullable
    private ThermalProcess running;

    private final IFluidHandler handler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return INPUT_TANKS + outputs.length;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank < INPUT_TANKS ? inputs[tank].getFluid() : outputs[tank - INPUT_TANKS].getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            return ReactorTuning.REACTOR_TANK_MB;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank < INPUT_TANKS;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            for (HeatedTank tank : inputs)
                if (!tank.isEmpty() && tank.getFluid().getFluid() == resource.getFluid())
                    return tank.fill(resource, action);
            for (HeatedTank tank : inputs)
                if (tank.isEmpty())
                    return tank.fill(resource, action);
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack got = outputs[0].drain(resource, action);
            return got.isEmpty() ? outputs[1].drain(resource, action) : got;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack got = outputs[0].drain(maxDrain, action);
            return got.isEmpty() ? outputs[1].drain(maxDrain, action) : got;
        }
    };

    public ReactorBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.REACTOR.get(), pos, state);
        for (int i = 0; i < INPUT_TANKS; i++)
            inputs[i] = new HeatedTank(ReactorTuning.REACTOR_TANK_MB, this::setChanged);
        for (int i = 0; i < outputs.length; i++)
            outputs[i] = new HeatedTank(ReactorTuning.REACTOR_TANK_MB, this::setChanged);
    }

    public IFluidHandler getHandler() {
        return handler;
    }

    @Override
    public List<HeatedTank> heatedTanks() {
        return List.of(inputs[0], inputs[1], inputs[2], outputs[0], outputs[1]);
    }

    // --- the bed ---------------------------------------------------------------------------

    public boolean hasBed() {
        return !bed.isEmpty();
    }

    public boolean insertBed(ItemStack stack) {
        if (hasBed() || stack.isEmpty())
            return false;
        bed = stack.split(1);
        setChanged();
        return true;
    }

    /** Puts {@code stack} on a slot already holding the same, else the first empty one; true if any went in. */
    public boolean insertHopper(ItemStack stack) {
        if (stack.isEmpty())
            return false;
        for (int i = 0; i < hopper.size(); i++) {
            ItemStack at = hopper.get(i);
            if (at.isEmpty() || !ItemStack.isSameItemSameComponents(at, stack))
                continue;
            int moved = Math.min(at.getMaxStackSize() - at.getCount(), stack.getCount());
            if (moved > 0) {
                at.grow(moved);
                stack.shrink(moved);
                setChanged();
                return true;
            }
        }
        for (int i = 0; i < hopper.size(); i++)
            if (hopper.get(i).isEmpty()) {
                hopper.set(i, stack.split(stack.getMaxStackSize()));
                setChanged();
                return true;
            }
        return false;
    }

    public java.util.List<ItemStack> takeHopper() {
        java.util.List<ItemStack> taken = new java.util.ArrayList<>(hopper);
        java.util.Collections.fill(hopper, ItemStack.EMPTY);
        setChanged();
        return taken;
    }

    /** Whether a row wants this item as a bed (names a catalyst tag it is in), as opposed to feed. */
    public static boolean isBedFor(ItemStack stack) {
        for (ThermalProcess p : ThermalProcessTable.get().reactions())
            if (p.reaction().get().catalyst().isPresent() && stack.is(p.reaction().get().catalyst().get()))
                return true;
        return false;
    }

    public ItemStack takeBed() {
        ItemStack taken = bed;
        bed = ItemStack.EMPTY;
        setChanged();
        return taken;
    }

    /** The bed's activity, 0 to 1 (shown as a percentage, like machine condition). */
    public float activity() {
        return Math.max(0f, 1f - loss(FDataComponents.BED_COKE.get()) - loss(FDataComponents.BED_POISON.get())
                - loss(FDataComponents.BED_SINTER.get()));
    }

    /** The bed's material block, if its item has one; the figures below fall back to {@code FTuning} for a bed that names none. */
    @Nullable
    private io.github.soundgoodizerfan.feedback.process.Material.Catalyst catalyst() {
        return hasBed() ? io.github.soundgoodizerfan.feedback.process.Material.find(
                io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials(), bed.getItem())
                .flatMap(l -> l.material().get(MaterialFacets.CATALYST)).orElse(null) : null;
    }

    private float regenTu() {
        var c = catalyst();
        return c == null ? ReactorTuning.REACTOR_REGEN_TU : c.regenerationTemperature().value();
    }

    private float sinterTu() {
        var c = catalyst();
        return c == null ? ReactorTuning.REACTOR_SINTER_TU : c.sinterTemperature().value();
    }

    private float loss(net.minecraft.core.component.DataComponentType<Float> type) {
        return bed.getOrDefault(type, 0f);
    }

    private void addLoss(net.minecraft.core.component.DataComponentType<Float> type, float amount) {
        if (hasBed() && amount != 0f) {
            bed.set(type, Math.max(0f, loss(type) + amount));
            setChanged();
        }
    }

    /**
     * With no row running (the feed stopped) a bed regenerates (spec 7.5): hot enough and an oxidiser
     * flowing burns coke off, a reducing gas flowing sweeps poison off, each by its own tank and its own
     * pace. Both are read off the fluid's {@code oxygen_balance} and phase, never its name. A bed held
     * over the sinter line loses activity for good, whether it is working or regenerating.
     */
    private void regenerate() {
        if (!hasBed())
            return;
        if (temperature > sinterTu())
            addLoss(FDataComponents.BED_SINTER.get(), ReactorTuning.REACTOR_SINTER_PER_TICK
                    * (temperature - sinterTu()) / sinterTu());
        // A seed worn down far enough to stall its row is bathed even with feed in the hopper: the metal it needs is that feed.
        if (temperature >= regenTu() && activity() < ReactorTuning.REACTOR_BATH_BELOW)
            bath();
        if (running != null || temperature < regenTu())
            return;
        for (HeatedTank tank : inputs) {
            if (tank.isEmpty())
                continue;
            var m = io.github.soundgoodizerfan.feedback.core.fluid.Fluids.material(tank.getFluid().getFluid());
            if (m == null || m.get(MaterialFacets.COMBUSTION).isEmpty())
                continue;
            float balance = m.get(MaterialFacets.COMBUSTION).get().oxygenBalance();
            int used = tank.drain((int) ReactorTuning.REACTOR_REGEN_MB_PER_TICK, IFluidHandler.FluidAction.SIMULATE).getAmount();
            if (balance > 0f && loss(FDataComponents.BED_COKE.get()) > 0f) {
                tank.drain(used, IFluidHandler.FluidAction.EXECUTE);
                addLoss(FDataComponents.BED_COKE.get(), -used * ReactorTuning.REACTOR_COKE_CLEAR_PER_MB);
                Heat.warm(this, used * ReactorTuning.REACTOR_REGEN_HEAT_PER_MB);
            } else if (balance < 0f && io.github.soundgoodizerfan.feedback.core.fluid.Fluids.isGas(tank.getFluid())
                    && loss(FDataComponents.BED_POISON.get()) > 0f) {
                tank.drain(used, IFluidHandler.FluidAction.EXECUTE);
                addLoss(FDataComponents.BED_POISON.get(), -used * ReactorTuning.REACTOR_POISON_CLEAR_PER_MB);
            }
        }
    }

    /**
     * A bed whose material names a {@code bath} is reactivated in the melt of that material: at the regeneration temperature, each piece
     * of it in the hopper (found by its material, never its id) melts into the bath and clears fouling from the bed.
     */
    private void bath() {
        var c = catalyst();
        if (c == null || c.bath().isEmpty() || loss(FDataComponents.BED_COKE.get()) <= 0f)
            return;
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials();
        for (ItemStack held : hopper) {
            if (held.isEmpty() || loss(FDataComponents.BED_COKE.get()) <= 0f)
                continue;
            var found = io.github.soundgoodizerfan.feedback.process.Material.find(materials, held.getItem());
            if (found.isPresent() && found.get().id().equals(c.bath().get())) {
                held.shrink(1);
                addLoss(FDataComponents.BED_COKE.get(), -ReactorTuning.REACTOR_BATH_CLEAR_PER_PIECE);
                setChanged();
            }
        }
    }

    // --- thermal and pressure --------------------------------------------------------------

    /** A reactor or a column's reboiler holds no workpieces: its contents are its fluids. */
    @Override
    protected java.util.List<net.minecraft.world.item.ItemStack> processSlots() {
        return java.util.List.of();
    }

    @Override
    public ThermalMass getThermalMass() {
        return ReactorTuning.REACTOR_MASS;
    }

    @Override
    public Conductance getLeak() {
        return MachineTuning.BOILER_LEAK;
    }

    /** Gas held over a fixed volume: a fluid whose type is lighter than air. */
    @Override
    public Pu getPressure() {
        float gas = 0f;
        for (HeatedTank tank : inputs)
            if (!tank.isEmpty() && io.github.soundgoodizerfan.feedback.core.fluid.Fluids.isGas(tank.getFluid()))
                gas += tank.getFluidAmount();
        return new Pu(gas / ReactorTuning.REACTOR_GAS_MB_PER_PU);
    }

    // --- the tick --------------------------------------------------------------------------

    public void tickServer() {
        if (level == null)
            return;
        Tu fireTu = HeatSource.at(level, worldPosition);
        Tu ambient = AmbientTable.at(level, worldPosition);
        // No fire reaches it: a cold head against it chills it instead (cryogenic rows).
        if (fireTu.value() <= ambient.value())
            fireTu = HeatSource.coldAt(level, worldPosition);
        // The body first, so the tanks below close their own gap against the temperature it now has.
        long away = offline.take(level);
        if (away > 0L)
            io.github.soundgoodizerfan.feedback.core.thermal.Catchup.settle(this, HeatSource.spanAt(level, worldPosition, away), ambient, away);
        Heat.tick(this, fireTu, ambient, fireTu.value() != ambient.value());
        measureDelta();
        pull();
        for (HeatedTank tank : heatedTanks())
            tank.relax(this);
        react();
        ions();
        regenerate();
        // A spatially unstable fluid held at or over its boiling point makes premature transitions, once a second.
        if (level.getGameTime() % 20 == 0) {
            for (HeatedTank tank : heatedTanks())
                if (io.github.soundgoodizerfan.feedback.core.hazard.SpatialHop.boiling(tank.getFluid(), temperature))
                    io.github.soundgoodizerfan.feedback.core.hazard.SpatialHop.hop(level, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), tank.getFluidAmount());
            corrode();
        }
        float lines = io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.lines(condition);
        if (PressureBurst.fails(getPressure(), new io.github.soundgoodizerfan.feedback.core.unit.Pu(FluidTuning.PRESSURE_VESSEL_DANGER_PU.value() * lines),
                new io.github.soundgoodizerfan.feedback.core.unit.Pu(FluidTuning.PRESSURE_VESSEL_CRITICAL_PU.value() * lines), level.random)) {
            for (HeatedTank tank : heatedTanks())
                tank.setFluid(FluidStack.EMPTY);
            PressureBurst.burst(level, worldPosition, MachineTuning.BOILER_BURST_POWER);
            return;
        }
        pushOutput();
        setChanged();
    }

    /** An acid or a base in any tank bites the steel a little each second; nothing corrosive, or a steel that resists it, leaves the shell as it was. */
    private void corrode() {
        boolean bitten = false;
        for (HeatedTank tank : heatedTanks())
            bitten |= io.github.soundgoodizerfan.feedback.core.hazard.Corrosion.corrosive(tank.getFluid());
        if (!bitten || condition <= CONDITION_FLOOR)
            return;
        var steel = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials()
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("feedback", "steel"));
        float resistance = steel == null ? 0f : steel.corrosionResistance().orElse(0f);
        condition = Math.max(CONDITION_FLOOR, condition - io.github.soundgoodizerfan.feedback.core.hazard.Corrosion.wearPerSecond(resistance));
    }

    @Override
    public float getCondition() {
        return condition;
    }

    @Override
    public boolean isRunning() {
        return running != null;
    }

    /** Reaches for any fluid some reaction row lists as an input, from any side, when an input tank has room. The reactor names nothing: the rows do. */
    private void pull() {
        for (Direction face : Direction.values()) {
            IFluidHandler neighbour = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(face), face.getOpposite());
            if (neighbour == null)
                continue;
            FluidStack offered = neighbour.drain(ReactorTuning.REACTOR_PUSH_MB, IFluidHandler.FluidAction.SIMULATE);
            if (offered.isEmpty() || !isInput(offered))
                continue;
            int fits = handler.fill(offered, IFluidHandler.FluidAction.SIMULATE);
            if (fits > 0)
                handler.fill(neighbour.drain(offered.copyWithAmount(fits), IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    private static boolean isInput(FluidStack stack) {
        var id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
        if (io.github.soundgoodizerfan.feedback.process.IonTable.get().isIonic(id))
            return true;
        for (ThermalProcess p : ThermalProcessTable.get().reactions()) {
            for (ThermalProcess.Amount a : p.reaction().get().fluidInputs())
                if (a.matches(id))
                    return true;
            if (p.reaction().get().medium().filter(m -> m.matches(id)).isPresent())
                return true;
        }
        return false;
    }

    private boolean fits(ThermalProcess p) {
        ThermalProcess.Reaction r = p.reaction().get();
        if (!p.inputs().isEmpty() && ThermalProcessTable.match(p.inputs(), hopper) == null)
            return false;
        for (ThermalProcess.Amount a : r.fluidInputs())
            if (ProcessRun.held(List.of(inputs), a) < a.mb())
                return false;
        if (r.medium().isPresent() && ProcessRun.held(List.of(inputs), r.medium().get()) < r.medium().get().mb())
            return false;
        if (r.light() > 0 && level.getMaxLocalRawBrightness(worldPosition.above()) < r.light())
            return false;
        return r.catalyst().isEmpty() || (hasBed() && bed.is(r.catalyst().get()));
    }

    private float pressureFactor(ThermalProcess.Reaction r) {
        float pu = getPressure().value();
        if (r.minPu().isPresent() && pu < r.minPu().get().value())
            return 0f;
        if (r.optimalPu().isPresent() && r.minPu().isPresent() && pu < r.optimalPu().get().value()
                && r.optimalPu().get().value() > r.minPu().get().value())
            return (pu - r.minPu().get().value()) / (r.optimalPu().get().value() - r.minPu().get().value());
        return 1f;
    }

    private void react() {
        ThermalProcess row = null;
        for (ThermalProcess p : ThermalProcessTable.get().reactions())
            if (fits(p)) {
                row = p;
                break;
            }
        if (row != running) {
            running = row;
            progress = 0f;
        }
        if (row == null)
            return;
        ThermalProcess.Reaction r = row.reaction().get();
        boolean over = (!r.overTu().isEmpty() || !row.spoiled().isEmpty()) && temperature >= row.maxTemperature().value();
        float rate = over ? 1f : row.suitability(getTemperature()) * pressureFactor(r);
        if (r.catalyst().isPresent())
            rate *= (activity() <= r.activityFloor() ? 0f : (activity() - r.activityFloor()) / (1f - r.activityFloor()))
                    * (catalyst() == null ? 1f : catalyst().activity());
        progress = ProcessRun.hold(progress, ProcessRun.limited(row, rate, lastDelta));
        if (progress < row.requiredFor(hopper))
            return;

        // The batch happens, in window or out: inputs are consumed either way.
        float[] sulfur = {0f};
        for (ThermalProcess.Amount a : r.fluidInputs())
            ProcessRun.draw(List.of(inputs), a, a.mb(), (fluid, taking) -> {
                if (fluid.has(FDataComponents.CRUDE_GRADE.get()))
                    sulfur[0] += CrudeGrade.of(fluid).sulfur() * taking;
            });
        ItemStack coated = ItemStack.EMPTY;
        if (!row.inputs().isEmpty()) {
            int[] used = ThermalProcessTable.match(row.inputs(), hopper);
            if (used != null) {
                // A row that grows a coat hands the first input back wearing it (a head in the deposition gas).
                if (row.fire().isPresent() && used.length > 0)
                    coated = hopper.get(used[0]).copyWithCount(1);
                for (int slot : used)
                    hopper.get(slot).shrink(1);
            }
        }
        if (!coated.isEmpty())
            net.minecraft.world.level.block.Block.popResource(level, worldPosition.above(),
                    over ? coated : io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.fired(coated, row.fire().get()));
        if (!over && !row.result().isEmpty())
            net.minecraft.world.level.block.Block.popResource(level, worldPosition.above(), row.result().copy());
        if (over && !row.spoiled().isEmpty())
            net.minecraft.world.level.block.Block.popResource(level, worldPosition.above(), row.spoiled().copy());
        if (!over)
            for (ThermalProcess.Byproduct extra : r.byproducts())
                if (extra.chance() >= 1f || level.random.nextFloat() < extra.chance())
                    net.minecraft.world.level.block.Block.popResource(level, worldPosition.above(), extra.stack().copy());
        for (ThermalProcess.Amount a : over ? r.overTu() : r.fluidOutputs())
            emit(FluidHeat.stamp(a.stack(), temperature));
        if (r.catalyst().isPresent()) {
            addLoss(FDataComponents.BED_POISON.get(), sulfur[0] * ReactorTuning.REACTOR_SULFUR_FOUL_PER_MB
                    / (catalyst() == null ? 1f : Math.max(0.01f, catalyst().sulfurTolerance())));
            addLoss(FDataComponents.BED_COKE.get(), (over ? ReactorTuning.REACTOR_COKE_FOUL_PER_BATCH : 0f) + r.bedWear());
        }
        r.heat().ifPresent(w -> Heat.warm(this, w));
        progress = 0f;
    }

    /**
     * Where fluids meet, the ion grid runs (once a second, when no row is running): the stock acids, bases and solutions in the input tanks are
     * summed into one ledger and settled. A mix that reacts (a precipitate, a neutralisation, a weak acid let go, a boiled solution) is taken
     * out of the tanks whole and what it made leaves as fluids in the output tanks and dust over the reactor; a mix that does not react is left alone.
     */
    private void ions() {
        if (running != null || level.getGameTime() % 20 != 0)
            return;
        var table = io.github.soundgoodizerfan.feedback.process.IonTable.get();
        List<HeatedTank> taking = new java.util.ArrayList<>();
        List<FluidStack> held = new java.util.ArrayList<>();
        int volume = 0;
        for (HeatedTank tank : inputs)
            if (!tank.isEmpty() && table.isIonic(BuiltInRegistries.FLUID.getKey(tank.getFluid().getFluid()))) {
                taking.add(tank);
                held.add(tank.getFluid().copy());
                volume += tank.getFluidAmount();
            }
        var plan = io.github.soundgoodizerfan.feedback.process.IonMixing.mix(held, temperature);
        if (plan.isEmpty())
            return;
        int room = 0;
        for (HeatedTank tank : outputs)
            room += tank.isEmpty() ? tank.getCapacity() : tank.getCapacity() - tank.getFluidAmount();
        if (plan.get().fluids().stream().mapToInt(FluidStack::getAmount).sum() > room + volume)
            return;
        for (HeatedTank tank : taking)
            tank.drain(tank.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
        for (FluidStack out : plan.get().fluids())
            emit(FluidHeat.stamp(out, temperature));
        for (ItemStack solid : plan.get().items())
            net.minecraft.world.level.block.Block.popResource(level, worldPosition.above(), solid);
    }

    /** A product goes to the output tank already holding that fluid, else the first empty one; with neither, or what a full tank cannot take, it is lost (a toxic gas then lets a {@link io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud} go). */
    private void emit(FluidStack product) {
        int left = ProcessRun.deposit(List.of(outputs), product);
        if (left > 0) {
            io.github.soundgoodizerfan.feedback.core.hazard.FumeCloud.vent(level, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), product.copyWithAmount(left));
            io.github.soundgoodizerfan.feedback.core.hazard.SpatialHop.loose(level, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), product.copyWithAmount(left));
        }
    }

    private void pushOutput() {
        for (HeatedTank output : outputs) {
            if (output.isEmpty())
                continue;
            for (Direction d : Direction.values()) {
                IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(d),
                        d.getOpposite());
                if (target == null || target == handler)
                    continue;
                int fits = target.fill(output.drain(ReactorTuning.REACTOR_PUSH_MB, IFluidHandler.FluidAction.SIMULATE),
                        IFluidHandler.FluidAction.SIMULATE);
                if (fits > 0)
                    target.fill(output.drain(fits, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    // --- persistence -----------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        offline.save(tag, level);
        tag.putFloat("Temperature", temperature);
        tag.putFloat("Progress", progress);
        tag.putFloat("Condition", condition);
        for (int i = 0; i < INPUT_TANKS; i++)
            tag.put("In" + i, inputs[i].writeToNBT(registries, new CompoundTag()));
        for (int i = 0; i < outputs.length; i++)
            tag.put("Out" + i, outputs[i].writeToNBT(registries, new CompoundTag()));
        if (hasBed())
            tag.put("Bed", bed.save(registries));
        for (int i = 0; i < hopper.size(); i++)
            if (!hopper.get(i).isEmpty())
                tag.put("Hopper" + i, hopper.get(i).save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        offline.load(tag);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        progress = tag.getFloat("Progress");
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
        for (int i = 0; i < INPUT_TANKS; i++)
            if (tag.contains("In" + i))
                inputs[i].readFromNBT(registries, tag.getCompound("In" + i));
        for (int i = 0; i < outputs.length; i++)
            if (tag.contains("Out" + i))
                outputs[i].readFromNBT(registries, tag.getCompound("Out" + i));
        for (int i = 0; i < hopper.size(); i++)
            hopper.set(i, tag.contains("Hopper" + i) ? ItemStack.parseOptional(registries, tag.getCompound("Hopper" + i)) : ItemStack.EMPTY);
        bed = tag.contains("Bed") ? ItemStack.parseOptional(registries, tag.getCompound("Bed")) : ItemStack.EMPTY;
    }
}

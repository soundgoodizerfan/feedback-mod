// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.boiler;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinRule;
import io.github.soundgoodizerfan.feedback.core.multiblock.JoinedStructure;
import io.github.soundgoodizerfan.feedback.core.multiblock.Multiblocks;
import io.github.soundgoodizerfan.feedback.core.multiblock.Pooled;
import io.github.soundgoodizerfan.feedback.core.multiblock.Structure;
import io.github.soundgoodizerfan.feedback.core.multiblock.Joinable;
import io.github.soundgoodizerfan.feedback.core.fluid.FluidTuning;
import io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.MachineTuning;
import io.github.soundgoodizerfan.feedback.machine.vessel.VesselTuning;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.tags.FluidTags;
import io.github.soundgoodizerfan.feedback.registry.FTags;
import io.github.soundgoodizerfan.feedback.core.hazard.PressureBurst;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Catchup;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.fitting.Fittable;
import io.github.soundgoodizerfan.feedback.fitting.SidedFitting;
import io.github.soundgoodizerfan.feedback.fitting.UpgradeFitting;
import io.github.soundgoodizerfan.feedback.fitting.upgrade.ReliefValveFitting;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import io.github.soundgoodizerfan.feedback.core.thermal.FluidHeat;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatedTank;
import io.github.soundgoodizerfan.feedback.process.PhaseChange;
import io.github.soundgoodizerfan.feedback.process.ThermalProcessTable;

/**
 * Fire in, Steam out, and nothing else -- see {@code FTuning}'s {@code --- the boiler ---}
 * section for why this deliberately does not know rotation exists.
 * <p>
 * A {@link ThermalBody} heated from below exactly like a crucible -- see
 * {@link HeatSource#at} -- with a water tank and a steam tank. Above
 * the boiling point in the phase-change table (default {@link MachineTuning#BOILER_WORKING_TU}) it turns water into Steam, stamped at the boiler's own temperature, at a flat rate; below it, nothing
 * happens beyond ordinary heat loss. What burns under it is this block's problem alone; what
 * eventually spends the Steam is somebody else's.
 * <p>
 * A {@link Fittable} for Upgrades only (no face to mount a sensor on yet): the one it honours is
 * a {@link ReliefValveFitting}, at most one. Fitted, the boiler vents steam over
 * {@link FTuning#BOILER_RELIEF_PU}, below the seep line, so it never reaches the danger line; the
 * price is the steam and a scald. Unfitted, the seams are the only relief.
 */
public class BoilerBlockEntity extends io.github.soundgoodizerfan.feedback.machine.vessel.ThermalVesselCore implements Pooled, io.github.soundgoodizerfan.feedback.core.thermal.HeatedTanks, io.github.soundgoodizerfan.feedback.core.hazard.PressureHolder, io.github.soundgoodizerfan.feedback.machine.Reachable, io.github.soundgoodizerfan.feedback.modular.bake.FigureHolder {

    /** Away-time bookkeeping: see {@link Catchup}. */
    private final Catchup offline = new Catchup();

    private final HeatedTank steamTank = new HeatedTank(VesselTuning.BOILER_STEAM_TANK_MB,
            stack -> stack.is(FTags.STEAM), this::setChanged);

    private final FigureStore figures = new FigureStore();
    private final io.github.soundgoodizerfan.feedback.machine.ShellFit hoop = new io.github.soundgoodizerfan.feedback.machine.ShellFit();

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(FDataComponents.BLOCK_FIGURES.get()), input.get(FModular.BUILD.get()), input.get(FModular.FIGURES.get()));
        hoop.set(input.get(FDataComponents.SHRINK_FIT.get()), input.get(FDataComponents.HEAT_CYCLE.get()));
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

    /** How sound the shell is, 1 as built: it wears above its danger line, and a worn shell's lines are lower ({@code MachineKinds#vessel}). */
    private float ownCondition() {
        return figures.get("Condition", 1f);
    }

    /** The joined vessel is as sound as its worst member. */
    private float shellCondition() {
        float worst = 1f;
        for (BoilerBlockEntity m : members())
            worst = Math.min(worst, m.ownCondition());
        return worst;
    }

    /** Wear is a change in the weakest member's condition, shared by every block of the vessel. */
    private void setCondition(float to) {
        float by = to - shellCondition();
        for (BoilerBlockEntity m : members())
            m.figures.put("Condition", Math.max(io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.BOND_CONDITION_FLOOR, Math.min(1f, m.ownCondition() + by)));
    }

    @Override
    public Reach reach() {
        return Reach.pressure(dangerPu());
    }

    /** The vessel bursts as one, at the line of its weakest member (a thinner shell or a different metal sets it). */
    private float dangerPu() {
        float weakest = Float.MAX_VALUE;
        for (BoilerBlockEntity m : members())
            weakest = Math.min(weakest, m.ownDangerPu());
        return weakest;
    }

    private float criticalPu() {
        float weakest = Float.MAX_VALUE;
        for (BoilerBlockEntity m : members())
            weakest = Math.min(weakest, m.ownCriticalPu());
        return weakest;
    }

    private float ownDangerPu() {
        return figures.get("Danger", FluidTuning.PRESSURE_VESSEL_DANGER_PU.value()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.lines(ownCondition()) * hoop.lines(figures.design(), temperature);
    }

    private float ownCriticalPu() {
        return figures.get("Critical", FluidTuning.PRESSURE_VESSEL_CRITICAL_PU.value()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.lines(ownCondition()) * hoop.lines(figures.design(), temperature);
    }

    /** The shell's danger line over the fixed one: a stronger shell lifts the pressure its valve and seams are set at with it. */
    private float shellScale() {
        return dangerPu() / FluidTuning.PRESSURE_VESSEL_DANGER_PU.value();
    }

    public BoilerBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.BOILER.get(), pos, state);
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

    /** The boiler that runs the joined vessel (the first block of it), this one when alone. */
    private BoilerBlockEntity lead() {
        JoinedStructure j = joined();
        return j != null && j.leader() instanceof BoilerBlockEntity b ? b : this;
    }

    /** How many blocks the vessel is: its water and steam space and its mass. */
    private int size() {
        JoinedStructure j = joined();
        return j == null ? 1 : j.size();
    }

    /** Blocks in the bottom layer, the heated area: wide and flat boils fast, tall and narrow holds more steam. */
    private int footprint() {
        JoinedStructure j = joined();
        return j == null ? 1 : j.footprint();
    }

    private java.util.List<BoilerBlockEntity> members() {
        JoinedStructure j = joined();
        if (j == null)
            return java.util.List.of(this);
        var out = new ArrayList<BoilerBlockEntity>();
        for (Joinable p : j.cells())
            if (p instanceof BoilerBlockEntity b)
                out.add(b);
        return out;
    }

    @Override
    public java.util.List<? extends net.neoforged.neoforge.fluids.capability.templates.FluidTank> pooledTanks() {
        return java.util.List.of(tank, steamTank);
    }

    @Override
    public int baseCapacity(int tank) {
        return tank == 0 ? VesselTuning.BOILER_WATER_TANK_MB : VesselTuning.BOILER_STEAM_TANK_MB;
    }

    @Override
    public float pooledTemperature() {
        return temperature;
    }

    @Override
    public void setPooledTemperature(float tu) {
        temperature = tu;
    }

    /** A boiler holds no workpieces: it is a closed vessel whose contents are the water and the steam. */
    @Override
    protected List<net.minecraft.world.item.ItemStack> processSlots() {
        return List.of();
    }

    @Override
    public java.util.List<HeatedTank> heatedTanks() {
        return java.util.List.of(getWaterTank(), getSteamTank());
    }

    /** The pooled water of the whole joined vessel, whichever block is asked. */
    public HeatedTank getWaterTank() {
        return lead().tank;
    }

    public HeatedTank getSteamTank() {
        return lead().steamTank;
    }

    // --- thermal ----------------------------------------------------------------------------

    /** One temperature for the whole joined vessel, held by its first block, so a heat exchanger on any block reads and moves the same heat. */
    @Override
    public Tu getTemperature() {
        return new Tu(lead().temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        lead().temperature = tu.value();
    }

    /** The boiler's walls as Work per Tu: a wrought iron tank of 90 Mu, about the 40 it always had. */
    private static float wall() {
        return io.github.soundgoodizerfan.feedback.machine.vessel.VesselWalls.of("wrought_iron", 90f, VesselTuning.BOILER_MASS).workPerTu();
    }

    @Override
    public ThermalMass getThermalMass() {
        return new ThermalMass(wall() * size());
    }

    /** Heat leaks by the faces that touch no other member (square-cube law): a cube keeps its heat, a long run loses it. */
    @Override
    public Conductance getLeak() {
        JoinedStructure j = joined();
        return new Conductance(MachineTuning.BOILER_LEAK.workPerTickPerTu() * (j == null ? 1f : j.exposed() / 6f));
    }

    public TuRate getHeatingRate() {
        return new TuRate(lastDelta);
    }

    // --- the tick ---------------------------------------------------------------------------

    public void tickServer() {
        if (level == null || lead() != this)
            return;

        Tu ambient = AmbientTable.at(level, worldPosition);
        Tu fireTu = ambient;
        float contact = 0f;
        // Fire is per footprint cell: each block of the bottom layer is heated by what stands under it, so a part-lit footprint gives part output.
        java.util.List<Float> fires = new ArrayList<>();
        for (BoilerBlockEntity m : bottomBoilers()) {
            float f = HeatSource.at(level, m).value();
            fires.add(f);
            if (f > fireTu.value())
                fireTu = new Tu(f);
        }
        for (float f : fires)
            if (fireTu.value() > ambient.value())
                contact += Math.max(0f, Math.min(1f, (f - ambient.value()) / (fireTu.value() - ambient.value())));
        long away = offline.take(level);
        if (away > 0L) {
            // shortcut: away-time heat uses the leader's own fire span over the whole footprint; upgrade when a part-lit boiler left running matters.
            var span = HeatSource.spanAt(level, this, away);
            long lit = Math.min(span.litTicks(), away);
            Heat.relax(this, new Tu(span.tu()), ambient, true, lit, footprint());
            Heat.relax(this, ambient, ambient, false, away - lit);
        }
        Heat.tick(this, fireTu, ambient, fireTu.value() > ambient.value(), contact);
        measureDelta();

        setChanged();
        // Contents settle toward the body they sit in.
        steamTank.relax(this);
        tank.relax(this);
        boilOff();
        holdPressure();
    }

    private java.util.List<BoilerBlockEntity> bottomBoilers() {
        JoinedStructure j = joined();
        if (j == null)
            return java.util.List.of(this);
        var out = new ArrayList<BoilerBlockEntity>();
        for (Joinable p : j.bottom())
            if (p instanceof BoilerBlockEntity b)
                out.add(b);
        return out;
    }

    /** The water's boiling point, from the phase-change table; the working temperature when none applies. */
    private float workingTu() {
        return ThermalProcessTable.get().boiling(tank.getFluid()).map(c -> c.boil().value())
                .orElse(MachineTuning.BOILER_WORKING_TU.value());
    }

    // --- what a boiler is, beside the vessel core's boil-off -----------------------------------

    @Override
    protected int tankCapacity() {
        return VesselTuning.BOILER_WATER_TANK_MB;
    }

    @Override
    protected boolean tankTakes(FluidStack stack) {
        return stack.is(FluidTags.WATER);
    }

    /** Only the heat above the boiling point can boil anything, and a boiler turns a fixed quantity a tick, not a share of its tank. */
    @Override
    protected int boilAmount(PhaseChange cut, float wanted) {
        int affordable = (int) ((temperature - cut.boil().value()) * wall() * size() / cut.latent());
        return (int) (Math.min(VesselTuning.BOILER_STEAM_PER_TICK_MB * footprint(), affordable)
                * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, worldPosition));
    }

    @Override
    protected float boilWork(PhaseChange cut, int mB) {
        // Water that comes in hot (condensate returned, a preheated line) needs less lifting to the boiling point: cold feed pays for the climb.
        float climb = Math.max(0f, cut.boil().value() - tank.temperature().value());
        return mB * cut.latent() * (1f + climb * VesselTuning.FEED_SENSIBLE_PER_TU);
    }

    @Override
    protected int vapourRoom() {
        return steamTank.getSpace();
    }

    /** The steam goes into the steam tank at the heat it boiled at; every so often the stand bubbles. */
    @Override
    protected void vent(PhaseChange change, int mB, float at) {
        var gas = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(change.gasFluid());
        steamTank.fill(FluidHeat.stamp(new FluidStack(gas, mB), at), IFluidHandler.FluidAction.EXECUTE);
        if (level.random.nextInt(30) == 0)
            level.playSound(null, worldPosition, net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW,
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.1f + level.random.nextFloat() * 0.3f);
    }

    /**
     * The steam held, over a fixed volume, plus what a shut-in boiler's heat adds to it.
     *
     * <h3>Pressure is not temperature, and it is not only steam either</h3>
     * A boiler making steam into an open line spends its heat on the work of boiling (see
     * {@link #boilAmount}), so its temperature is held near working however big the fire.
     * Steam with nowhere to go removes that outlet: the tank is full, nothing is boiled, and the
     * fire carries on pushing the temperature up. That surplus is paid as pressure, linearly in
     * how far over working temperature the boiler sits. A full tank on its own is
     * {@code 4 Pu}, under the danger line; it is the heat on top that crosses it, which is why
     * the only mistake that kills a boiler is a restricted line under a real fire.
     */
    @Override
    public Pu getPressure() {
        BoilerBlockEntity lead = lead();
        if (lead != this)
            return lead.getPressure();
        float held = steamTank.getFluidAmount() / (VesselTuning.BOILER_STEAM_MB_PER_PU * size());
        boolean trapped = steamTank.getSpace() <= VesselTuning.BOILER_STEAM_PER_TICK_MB * footprint();
        float over = trapped ? Math.max(0f, temperature - workingTu()) : 0f;
        return new Pu(held + over * VesselTuning.BOILER_PU_PER_TU_OVER);
    }

    /**
     * The ways a pressurised boiler tells the player about it, in the order they happen: a fitted
     * relief valve lifts at {@link FTuning#BOILER_RELIEF_PU} (steam lost, a scald, and never
     * lower than that line); its seams weep (steam lost, whoever stands beside it scalded -- loud, local, and survivable),
     * and then, if nothing was done, it lets go. The weep is also a partial relief, so a boiler a
     * little over the line loses steam and may settle; one under a real fire does not.
     */
    private static final long BACK_OFF_TICKS = 600;
    /** Game time its seams last wept, or -1; transient. */
    private long weptAt = -1;
    /** Ticks it has held at its relief line; transient. */
    private int heldTicks;

    private void holdPressure() {
        Pu pressure = getPressure();
        if (level.getGameTime() % 20 == 0) {
            float lost = hoop.work(figures.design(), temperature, pressure.value() / dangerPu());
            if (lost > 0f)
                setCondition(shellCondition() - lost);
        }
        float relief = pressure.value() - FTuning.BOILER_RELIEF_PU.value() * shellScale();
        if (relief > 0f && hasReliefValve()) {
            // Venting un-traps a full tank, which drops the over-temperature term with it -- so
            // pressure is re-read: the seams only weep if the valve could not keep up.
            int vented = Math.min(steamTank.getFluidAmount(),
                    Math.max(1, Math.round(relief * VesselTuning.BOILER_RELIEF_MB_PER_PU)));
            steamTank.drain(vented, IFluidHandler.FluidAction.EXECUTE);
            if (level.getGameTime() % HazardTuning.CONTACT_INTERVAL_TICKS == 0) {
                PressureBurst.weep(level, worldPosition);
            }
            pressure = getPressure();
        }
        float over = pressure.value() - VesselTuning.BOILER_SEEP_PU.value() * shellScale();
        if (over > 0f) {
            int lost = Math.min(steamTank.getFluidAmount(),
                    Math.max(1, Math.round(over * VesselTuning.BOILER_SEEP_MB_PER_PU)));
            steamTank.drain(lost, IFluidHandler.FluidAction.EXECUTE);
            weptAt = level.getGameTime();
            if (level.getGameTime() % HazardTuning.CONTACT_INTERVAL_TICKS == 0) {
                PressureBurst.weep(level, worldPosition);
            }
        } else if (weptAt >= 0 && level.getGameTime() - weptAt <= BACK_OFF_TICKS) {
            // Its seams wept and it came back under their line unaided by a burst: the boiler was read and backed off in time.
            weptAt = -1;
            io.github.soundgoodizerfan.feedback.core.Awards.near(level, worldPosition, "progress/hazard/back_off");
        } else if (weptAt >= 0) {
            weptAt = -1;
        }
        float worn = io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.vessel(level, worldPosition, figures.design(), shellCondition(), pressure.value(), dangerPu(), criticalPu());
        if (worn != shellCondition())
            setCondition(worn);
        if (PressureBurst.fails(pressure, new Pu(dangerPu()), new Pu(criticalPu()), level.random)) {
            steamTank.setFluid(FluidStack.EMPTY);
            tank.setFluid(FluidStack.EMPTY);
            // Energy is pressure times volume: the blast grows with the cube root of the blocks, and the whole vessel goes.
            var all = members();
            for (BoilerBlockEntity m : all)
                if (m != this)
                    level.removeBlock(m.worldPosition, false);
            PressureBurst.burst(level, worldPosition, MachineTuning.BOILER_BURST_POWER * (float) Math.cbrt(all.size()) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.blastShare(figures.design()));
            return;
        }
        // a prototype: holding pressure at the relief line proves it, and one worn out lets go like any boiler
        heldTicks = pressure.value() >= 0.9f * FTuning.BOILER_RELIEF_PU.value() * shellScale() ? heldTicks + 1 : 0;
        if (level.getGameTime() % 20 == 0 && pressure.value() > 0f && level instanceof net.minecraft.server.level.ServerLevel server) {
            if (heldTicks >= 200)
                io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.running(server, worldPosition, 20);
            if (io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.work(server, worldPosition, 20))
                PressureBurst.burst(level, worldPosition, MachineTuning.BOILER_BURST_POWER);
        }
    }

    // --- fitting ----------------------------------------------------------------------------

    private boolean hasReliefValve() {
        return members().stream().anyMatch(m -> m.upgrades.stream().anyMatch(ReliefValveFitting.class::isInstance));
    }

    /** No faces yet: a boiler takes Upgrades only. */
    @Override
    public SidedFitting getSidedFitting(Direction side) {
        return null;
    }

    @Override
    public void setSidedFitting(Direction side, SidedFitting fitting) {
    }

    @Override
    public boolean canMount(SidedFitting fitting, Direction side) {
        return false;
    }

    /** The only upgrade this boiler reads is a relief valve, one of it. */
    @Override
    public boolean canAdd(UpgradeFitting upgrade) {
        return upgrade instanceof ReliefValveFitting && !hasReliefValve();
    }

    // --- persistence ------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        figures.save(tag, registries);
        hoop.save(tag);
        tag.putFloat("Temperature", temperature);
        tag.put("WaterTank", tank.writeToNBT(registries, new CompoundTag()));
        tag.put("SteamTank", steamTank.writeToNBT(registries, new CompoundTag()));
        tag.putBoolean("ReliefValve", upgrades.stream().anyMatch(ReliefValveFitting.class::isInstance));
        offline.save(tag, level);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        figures.load(tag, registries);
        hoop.load(tag);
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        if (tag.contains("WaterTank"))
            tank.readFromNBT(registries, tag.getCompound("WaterTank"));
        if (tag.contains("SteamTank"))
            steamTank.readFromNBT(registries, tag.getCompound("SteamTank"));
        upgrades.clear();
        if (tag.getBoolean("ReliefValve"))
            upgrades.add(new ReliefValveFitting());
        offline.load(tag);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.dynamo;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricNode;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricRules;
import io.github.soundgoodizerfan.feedback.core.electric.ElectricTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.core.rotation.Rotatable;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPort;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPorts;
import io.github.soundgoodizerfan.feedback.core.thermal.AmbientTable;
import io.github.soundgoodizerfan.feedback.core.thermal.Heat;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalBody;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Power;
import io.github.soundgoodizerfan.feedback.core.rotation.Referral;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.machine.Weldable;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.registry.FBlockEntities;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The motor and the dynamo as one placed machine (roadmap E5), built at the Engineering Table from a frame, a winding, a core and a
 * housing ({@code ModularBake#machine}); the figures are copied into the block at build and ride the item and the block alike
 * ({@link FDataComponents#DYNAMOTOR}).
 *
 * <h2>A band set by the winding, Eu from the shaft</h2>
 * The winding picks the band the machine puts on a line and the speed it is built for (a discrete choice made at the Engineering Table).
 * As a generator it offers that band whenever the shaft turns, and the Eu a tick it can give is the shaft's power: its torque
 * ceiling times its RPM times {@link ElectricTuning#EU_PER_SU_RPM}, so a slow shaft offers fewer packets a tick and never a smaller
 * packet. What the line draws loads the shaft the other way, {@code Eu/t / (EU_PER_SU_RPM x RPM)} Su: a dynamo that is not drawn from
 * costs the shaft nothing, and power passes through a generator and a motor unchanged apart from the shaft's friction and the machines'
 * own heat -- which is what makes the pair a band converter (the motor-generator set). Run as a motor, the packet it is
 * delivered sets the speed it drives toward and the current it is delivered sets the torque.
 *
 * <h2>The torque-speed line</h2>
 * A real DC motor's back-EMF rises with speed until it cancels the supply, so the current it draws falls linearly from stall to
 * nothing at its no-load speed, its rated speed times the share of its rated packet the line delivers. The rated amps stand in for
 * the stall current. An idle motor draws next to nothing, a loaded one slows until the current it pulls carries the load, a lower band
 * or a long cable runs it slow rather than not at all, and a higher band runs it fast.
 *
 * <h2>Heat and wear</h2>
 * The core's loss (a share of the power through it) and the winding's (amps squared times the conductor's drop over its
 * length) both go into the body as heat; the housing sheds it to air at its conductivity over the frame's wall area, and a
 * jacket with water in it, while the body is above ambient, sheds at {@link ElectricMachineTuning#JACKET_SHED_MULTIPLE} times that and
 * spends a millibucket every {@link ElectricMachineTuning#JACKET_TICKS_PER_MB} ticks. A draw over the rated current (a generator) or a band
 * past the rated band (a motor) are force that cannot go into the work, so they go into the body as more heat and as lost
 * condition, and so does running past the housing's service temperature. Condition stops at
 * {@link ElectricMachineTuning#MACHINE_CONDITION_FLOOR}; it never refuses a line and is never destroyed.
 *
 * <h2>Why it owns no rotation port</h2>
 * It is an {@link ElectricNode} and stands beside a shaft, not in it. It asks {@link RotationPorts} for the {@link RotationPort} on its
 * facing face (or the machine it is fitted to) and couples to that port's run the way a Pulley's belt couples to a far run, through
 * {@code RotationNetwork.carry} and a {@code Coupling}, every tick: its speed target and torque follow the amps every tick, which is
 * what a {@code Coupling} is for, whereas a port is a standing member of the run (ratio, drag, inertia) and the shaft it turns already
 * has those, so neither propagator learns that the other exists. Its torque is on the shaft it sits on, so the network is given it times that shaft's |ratio|,
 * as {@code RotationNetwork.recalculate} does for every machine: a generator on a geared-up shaft loads the run no more than the power it makes. It does not spin on screen yet:
 * placeholder art.
 */
public class DynamotorBlockEntity extends ElectricNode implements ThermalBody, Weldable, io.github.soundgoodizerfan.feedback.core.hazard.Corrodible {

    // Figures baked at the Engineering Table; the defaults are the smallest, coarsest machine, for a block placed with none.
    private float frameSu = FTuning.FRAME_SU_SMALL;
    private float ratedRpm = ModularTuning.WINDING_RATED_RPM[0];
    private float ratedAmps = Math.min(FTuning.FRAME_SU_SMALL / suPerAmp(ModularTuning.WINDING_BAND[0], ModularTuning.WINDING_RATED_RPM[0]), FTuning.WINDING_AMPS_PER_AMPACITY);
    private VoltageBand band = ModularTuning.WINDING_BAND[0];
    private float mass = FTuning.FRAME_MASS_SMALL.workPerTu();
    private float leak = 0.04f;
    private float serviceTu = FTuning.MACHINE_SERVICE_TU;
    private float windingDrop;
    private float coreLoss = FTuning.CORE_LOSS_DEFAULT;
    private boolean jacketed;

    // State.
    private float condition = 1f;
    private float maxCondition = 1f;
    private float temperature = ThermalTuning.AMBIENT_TU.value();
    private int water;
    private int coolTicks;
    private boolean cooling;
    /** The shaft's speed last tick. Not persisted: one tick after loading it is read again. */
    private float shaftRpm;

    public DynamotorBlockEntity(BlockPos pos, BlockState state) {
        super(FBlockEntities.DYNAMOTOR.get(), pos, state);
    }

    private boolean generator() {
        return getBlockState().getValue(DynamotorBlock.MODE) == DynamotorBlock.Mode.GENERATOR;
    }

    // --- figures ------------------------------------------------------------------------------

    /** The Su each amp costs the shaft at the rated speed (a motor's torque per amp, or a generator's load at that speed). */
    public float getSuPerAmp() {
        return suPerAmp(band, ratedRpm);
    }

    private static float suPerAmp(VoltageBand band, float rpm) {
        return Power.ofEuPerTick(ElectricRules.packetEu(band)).torqueAt(new Rpm(rpm)).value();
    }

    public boolean isJacketed() {
        return jacketed;
    }

    public int getWater() {
        return water;
    }

    /** The speed of the shaft it sits on, for display and tests. */
    public float getShaftRpm() {
        return shaftRpm;
    }

    // --- electric -----------------------------------------------------------------------------

    @Override
    public Role role() {
        return generator() ? Role.SOURCE : Role.SINK;
    }

    @Override
    public VoltageBand ratedBand() {
        return band;
    }

    @Override
    public VoltageBand sourceBand() {
        return shaftRpm > 0 ? band : null;
    }

    @Override
    public float sourceAmps() {
        // A slow shaft has less power to give: the packets a tick fall with the speed under the rated one.
        return shaftRpm > 0 ? ratedAmps * condition * Math.min(1f, shaftRpm / ratedRpm)
                * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, worldPosition) : 0;
    }

    /** The speed the packet it sees would carry a motor to with no load at all: the rated speed at the rated packet, more for a bigger one. */
    public float noLoadRpm() {
        return ratedRpm * getPacketEu() / ElectricRules.packetEu(band);
    }

    @Override
    public float wantedAmps() {
        if (generator())
            return 0f;
        float free = noLoadRpm();
        // Seeing no voltage yet reads as stalled, so it asks for the stall current and is told.
        float back = free > 0 ? Math.min(1f, shaftRpm / free) : 0f;
        return ratedAmps * (1f - back);
    }

    @Override
    public void onResolved(VoltageBand band, float eu, float amps, float wanted, boolean blocked) {
        super.onResolved(band, eu, amps, wanted, blocked);
        if (level == null)
            return;
        float power = eu * amps;
        float excess = generator() ? (ratedAmps > 0f ? Math.max(0f, amps / ratedAmps - 1f) : 0f) : Math.max(ElectricRules.overVoltage(band, eu, this.band), ElectricRules.overCurrent(amps, eu, this.band, ratedAmps));
        if (power > 0f)
            Heat.warm(this, power * coreLoss + amps * amps * windingDrop + ElectricMachineTuning.MACHINE_HEAT_PER_EXCESS * power * excess);
        float lost = ElectricMachineTuning.MACHINE_WEAR_PER_EXCESS * excess;
        if (temperature > serviceTu)
            lost += (temperature - serviceTu) * ElectricMachineTuning.MACHINE_HEAT_WEAR_PER_TU;
        if (lost > 0f) {
            condition = Math.max(ElectricMachineTuning.MACHINE_CONDITION_FLOOR, condition - lost * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(design));
            setChanged();
        }
        Tu ambient = AmbientTable.at(level, worldPosition);
        cooling = jacketed && water > 0 && temperature > ambient.value();
        if (cooling && ++coolTicks >= ElectricMachineTuning.JACKET_TICKS_PER_MB) {
            coolTicks = 0;
            water--;
            setChanged();
        }
        Heat.tick(this, ambient, ambient, false);
        if (host != null)
            tickServer();
    }

    // --- the shaft ------------------------------------------------------------------------------

    /** The torque the Eu a tick drawn last tick costs the shaft as a generator, in Su: those Eu over what a shaft turning at this speed carries per Su. */
    public Su getShaftLoad() {
        return Power.ofEuPerTick(getAmps() * getPacketEu()).torqueAt(new Rpm(shaftRpm));
    }

    /** The torque the current delivered last tick puts on the shaft as a motor, in Su, as much as the winding's condition lets through. */
    public Su getShaftTorque() {
        return new Su(getAmps() * getSuPerAmp() * condition * io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.output(level, worldPosition));
    }

    public void tickServer() {
        RotationPort shaft = shaft();
        shaftRpm = shaft == null ? 0 : Math.abs(shaft.getRpm().value());
        if (shaft == null || shaft.getNetwork() == null)
            return;
        if (getAmps() > 0 && shaftRpm > 0 && level instanceof net.minecraft.server.level.ServerLevel server && server.getGameTime() % 20 == 0) {
            io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.running(server, worldPosition, 20);
            if (io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes.work(server, worldPosition, 20))
                return;
        }
        if (generator()) {
            if (getAmps() > 0)
                shaft.getNetwork().carry(Referral.torque(getShaftLoad(), shaft.getRatio()));
        } else if (shaft.getRatio() != 0 && getAmps() > 0) {
            // Into the run's own frame through the coupling node's ratio, speed by 1/ratio and torque by |ratio|.
            shaft.getNetwork().couple(new io.github.soundgoodizerfan.feedback.core.rotation.Coupling(
                    new Rpm((leftWound() ? -1f : 1f) * noLoadRpm() / shaft.getRatio()), Referral.torque(getShaftTorque(), shaft.getRatio()), shaft.getRatio()));
        }
    }

    /** Whether the winding was wound the other way ({@code reverse} on its variant): the motor then drives its shaft backwards. */
    private boolean leftWound() {
        if (design == null)
            return false;
        var part = design.fill("machine_winding");
        var view = part == null ? null : io.github.soundgoodizerfan.feedback.modular.schema.GearBake.View.of(part, io.github.soundgoodizerfan.feedback.modular.schema.GearData.known());
        return view != null && view.variant().map(v -> v.params().getOrDefault("reverse", 0f) > 0.5f).orElse(false);
    }

    /** The rotation node on the shaft face whose own axle points at this block, or null. */
    /** The machine this motor is flanged onto as a Motor Fitting; null for a placed block. */
    private RotationPort host;

    /** Makes this a motor fitted to {@code machine}: it turns that shaft and the run's resolve steps it. */
    public void mountedOn(io.github.soundgoodizerfan.feedback.fitting.adapter.AdaptedBlockEntity machine) {
        host = RotationPorts.of(machine);
    }

    @Nullable
    private RotationPort shaft() {
        if (level == null)
            return null;
        if (host != null)
            return host;
        Direction facing = getBlockState().getValue(DynamotorBlock.FACING);
        BlockPos at = worldPosition.relative(facing);
        if (!level.isLoaded(at))
            return null;
        BlockState state = level.getBlockState(at);
        return state.getBlock() instanceof Rotatable rotatable && rotatable.hasShaftTowards(level, at, state, facing.getOpposite())
                ? RotationPorts.of(level.getBlockEntity(at)) : null;
    }

    // --- Wearing, ThermalBody -------------------------------------------------------------------

    @Override
    public float getCondition() {
        return condition;
    }

    @Override
    public void corrode(float amount) {
        condition = Math.max(ElectricMachineTuning.MACHINE_CONDITION_FLOOR, condition - amount);
        setChanged();
    }

    @Override
    public float maxCondition() {
        return maxCondition;
    }

    @Override
    public void weld(float newCondition, float newMax) {
        condition = newCondition;
        maxCondition = newMax;
        setChanged();
    }

    /** A machine on a shaft is working and cannot be measured, like any machine (philosophy 10). */
    @Override
    public boolean isRunning() {
        return getAmps() > 0f;
    }

    @Override
    public Tu getTemperature() {
        return new Tu(temperature);
    }

    @Override
    public void setTemperature(Tu tu) {
        temperature = tu.value();
    }

    @Override
    public ThermalMass getThermalMass() {
        return new ThermalMass(mass);
    }

    @Override
    public Conductance getLeak() {
        return new Conductance(leak * (cooling ? ElectricMachineTuning.JACKET_SHED_MULTIPLE : 1f));
    }

    // --- the jacket -------------------------------------------------------------------------------

    /** The jacket's fluid face: water fills, nothing drains. Only a jacketed housing has one. */
    public final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return new FluidStack(Fluids.WATER, water);
        }

        @Override
        public int getTankCapacity(int tank) {
            return jacketed ? ElectricMachineTuning.JACKET_TANK_MB : 0;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return jacketed && stack.is(FluidTags.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!jacketed || !resource.is(FluidTags.WATER))
                return 0;
            int take = Math.min(resource.getAmount(), ElectricMachineTuning.JACKET_TANK_MB - water);
            if (take > 0 && action.execute()) {
                water += take;
                setChanged();
            }
            return Math.max(0, take);
        }

        @Override
        public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    // --- persistence ----------------------------------------------------------------------------

    /** The design the machine was built from, kept so the broken block drops the same item. */
    private GearBuild design;
    private ModularFigures figures;

    /** The figures and the state, as the item carries them ({@code FDataComponents.DYNAMOTOR}) and the block saves them. */
    private CompoundTag writeState(CompoundTag tag) {
        tag.putFloat("FrameSu", frameSu);
        tag.putFloat("RatedRpm", ratedRpm);
        tag.putFloat("RatedAmps", ratedAmps);
        tag.putString("Band", band.getSerializedName());
        tag.putFloat("Mass", mass);
        tag.putFloat("Leak", leak);
        tag.putFloat("ServiceTu", serviceTu);
        tag.putFloat("WindingDrop", windingDrop);
        tag.putFloat("CoreLoss", coreLoss);
        tag.putBoolean("Jacketed", jacketed);
        tag.putFloat("Condition", condition);
        tag.putFloat("MaxCondition", maxCondition);
        tag.putFloat("Temperature", temperature);
        tag.putInt("Water", water);
        tag.putInt("CoolTicks", coolTicks);
        return tag;
    }

    private void readState(CompoundTag tag) {
        frameSu = tag.contains("FrameSu") ? tag.getFloat("FrameSu") : frameSu;
        ratedRpm = tag.contains("RatedRpm") ? Math.max(1e-3f, tag.getFloat("RatedRpm")) : ratedRpm;
        ratedAmps = tag.contains("RatedAmps") ? tag.getFloat("RatedAmps") : ratedAmps;
        if (tag.contains("Band"))
            band = VoltageBand.CODEC.parse(NbtOps.INSTANCE, StringTag.valueOf(tag.getString("Band"))).result().orElse(ModularTuning.WINDING_BAND[0]);
        mass = tag.contains("Mass") ? tag.getFloat("Mass") : mass;
        leak = tag.contains("Leak") ? tag.getFloat("Leak") : leak;
        serviceTu = tag.contains("ServiceTu") ? tag.getFloat("ServiceTu") : serviceTu;
        windingDrop = tag.contains("WindingDrop") ? tag.getFloat("WindingDrop") : windingDrop;
        coreLoss = tag.contains("CoreLoss") ? tag.getFloat("CoreLoss") : coreLoss;
        jacketed = tag.getBoolean("Jacketed");
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
        maxCondition = tag.contains("MaxCondition") ? tag.getFloat("MaxCondition") : 1f;
        temperature = tag.contains("Temperature") ? tag.getFloat("Temperature") : ThermalTuning.AMBIENT_TU.value();
        water = Math.max(0, tag.getInt("Water"));
        coolTicks = tag.getInt("CoolTicks");
    }

    /** The design it was built as, or null: the client colours the frame and windings from it. */
    public GearBuild design() {
        return design;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        CompoundTag state = input.get(FDataComponents.DYNAMOTOR.get());
        if (state != null)
            readState(state);
        // A machine fresh from the Engineering Table has no saved state: its start condition rides the item.
        else if (input.get(FDataComponents.TOOL_CONDITION.get()) != null)
            condition = input.get(FDataComponents.TOOL_CONDITION.get());
        design = input.get(FModular.BUILD.get());
        figures = input.get(FModular.FIGURES.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(FDataComponents.DYNAMOTOR.get(), writeState(new CompoundTag()));
        if (design != null)
            components.set(FModular.BUILD.get(), design);
        if (figures != null)
            components.set(FModular.FIGURES.get(), figures);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeState(tag);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        if (design != null)
            GearBuild.CODEC.encodeStart(ops, design).result().ifPresent(t -> tag.put("Design", t));
        if (figures != null)
            ModularFigures.CODEC.encodeStart(ops, figures).result().ifPresent(t -> tag.put("Figures", t));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readState(tag);
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        design = tag.contains("Design") ? GearBuild.CODEC.parse(ops, tag.get("Design")).result().orElse(null) : null;
        figures = tag.contains("Figures") ? ModularFigures.CODEC.parse(ops, tag.get("Figures")).result().orElse(null) : null;
    }
}

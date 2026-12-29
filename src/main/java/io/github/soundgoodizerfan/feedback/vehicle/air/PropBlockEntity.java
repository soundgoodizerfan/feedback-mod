// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.air;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes;
import net.minecraft.server.level.ServerLevel;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.vehicle.VehicleTuning;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPropagator;
import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;
import io.github.soundgoodizerfan.feedback.vehicle.AirDensityTable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A propeller (flight A2): a load on the shaft that pushes the craft along {@link PropBlock#FACING}.
 * Its numbers are the design's and the air's, nothing else. With {@code n} turns a second, disc
 * diameter {@code D}, air density {@code rho} and airspeed {@code V} along the shaft, the advance ratio
 * is {@code J = V / (n D)}; thrust is {@code Ct rho n^2 D^4} with {@code Ct = Ct0 (1 - J / J0)} (to
 * zero at {@code J0}, which pitch sets: a fine prop pulls hard and quits early, a coarse one pulls
 * less and keeps on to speed), and the power it absorbs is {@code Cp rho n^3 D^5}. That torque is a drag
 * on the shaft, and the same torque pushes back on the airframe against the spin, so a lone prop rolls
 * its craft. Thin air thins both; a blade tip faster than its metal survives (or past the speed
 * of sound) loses thrust and wears, which is misuse; water is air at 816 times the density.
 *
 * <p>Cost: no work unless the shaft turns. The server tick reads one speed and one density; the
 * physics step is one impulse and one torque with nothing allocated.
 */
public class PropBlockEntity extends RotationNode implements BlockEntitySubLevelActor, io.github.soundgoodizerfan.feedback.machine.Mendable,
        io.github.soundgoodizerfan.feedback.control.Analog, io.github.soundgoodizerfan.feedback.control.data.DataNode, io.github.soundgoodizerfan.feedback.vehicle.VehiclePart {

    /** The modular build this was made from, kept so its parts' attunements act while it is placed and it can be reworked after it is picked up. */
    @Nullable
    private io.github.soundgoodizerfan.feedback.modular.schema.GearBuild build;
    @Nullable
    private volatile PropDesign design;
    /** The propeller's weight on the vehicle: its design's mass (the bench's mass figure), carried. */
    private final io.github.soundgoodizerfan.feedback.vehicle.CarriedMass carried = new io.github.soundgoodizerfan.feedback.vehicle.CarriedMass();
    private volatile float condition = 1f;
    /** The share of its thrust the disc delivers: less than 1 for a prototype. */
    private volatile float output = 1f;
    /** Set by the physics step while this disc pulls mostly upward; with the three below, a prototype's proof. */
    private volatile boolean lifting;
    private double lastY, baseY = Double.MAX_VALUE;
    private int hoverTicks;
    /** Written by the server tick, read by the physics thread. */
    private volatile float rpm;
    private volatile float rhoKgM3;
    private volatile float tipLimit = Float.MAX_VALUE;
    private float dragSu;
    /** What the airflow offers the shaft (set by the physics step): the free speed in RPM and the torque it drives with. */
    private volatile float windRpm, windSu;
    /** The wind figures the rotation network was last built with. */
    private float windRpmApplied, windSuApplied;
    /** The card's pitch level, 0 reverse to 1 coarse; negative while no card has set it (a servo then holds the built pitch). */
    private volatile float pitchLevel = -1f;
    private final java.util.Set<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef> links = new java.util.HashSet<>();
    /** 0 idle, 1 pulling, 2 stalled (past its zero-thrust advance ratio or too thin an air), 3 blade tips over their limit; set by the physics step. */
    private volatile int status;

    private final ForceTotal force = new ForceTotal();
    private final Vector3d centre = new Vector3d(), dir = new Vector3d(), lin = new Vector3d(), up = new Vector3d(),
            worldDir = new Vector3d(), pushed = new Vector3d(), torque = new Vector3d();

    public PropBlockEntity(BlockPos pos, BlockState state) {
        super(FVehicles.PROPELLER_ENTITY.get(), pos, state);
    }

    @Nullable
    public PropDesign design() {
        return design;
    }

    /** 0 idle, 1 pulling, 2 stalled, 3 over-speed. */
    public int status() {
        return status;
    }

    public float condition() {
        return condition;
    }

    @Override
    public float mendableCondition() {
        return condition;
    }

    @Override
    public void mend(float by) {
        condition = Math.min(1f, condition + by);
        setChanged();
    }


    @Nullable
    private Material material() {
        return design == null ? null : MaterialTable.get().materials().get(design.material());
    }

    /** Disc area factor from the blade count, against a three-blade prop. */
    private static float solidity(PropDesign d) {
        return (float) Math.pow(d.blades() / 3f, VehicleTuning.PROP_BLADE_EXPONENT);
    }

    // --- the pitch linkage ----------------------------------------------------------------------

    @Override
    public void setLevel(int channel, float level) {
        // a prototype takes no card (the field "level" is shadowed by the card's)
        if (getNodeLevel() != null && Prototypes.is(getNodeLevel(), worldPosition))
            return;
        pitchLevel = Math.clamp(level, 0f, 1f);
    }

    @Override
    public String[] channelKeys() {
        return new String[] {"feedback.analog.pitch"};
    }

    @Override
    public BlockPos getNodePos() {
        return worldPosition;
    }

    @Nullable
    @Override
    public Direction getNodeSide() {
        return null;
    }

    @Override
    public net.minecraft.world.level.Level getNodeLevel() {
        return level;
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntity getNodeOwner() {
        return this;
    }

    @Override
    public java.util.Set<io.github.soundgoodizerfan.feedback.control.data.DataNodeRef> getNodeLinks() {
        return links;
    }

    /** True while a card holds the blades in reverse pitch (a linkage only). */
    private static boolean reversed(PropDesign d, float lvl) {
        return d.servo() && lvl >= 0f && lvl < VehicleTuning.PROP_REVERSE_BAND;
    }

    /** The pitch index, 0 fine to 2 coarse (fractional between steps); the built step when no card sets it. */
    private static float pitchIndex(PropDesign d, float lvl) {
        if (!d.servo() || lvl < 0f)
            return d.pitch();
        float band = VehicleTuning.PROP_REVERSE_BAND;
        return lvl < band ? 0f : (lvl - band) / (1f - band) * 2f;
    }

    private static float between(float[] table, float idx) {
        int i = Math.min(1, (int) idx);
        return table[i] + (table[i + 1] - table[i]) * (idx - i);
    }

    /** Thrust coefficient at rest for the pitch now: fades to nothing as a reverse level nears the feathered band edge. */
    private static float ct0(PropDesign d, float lvl) {
        float c = between(VehicleTuning.PROP_CT0, pitchIndex(d, lvl));
        return reversed(d, lvl) ? c * (1f - lvl / VehicleTuning.PROP_REVERSE_BAND) : c;
    }

    private static float j0(PropDesign d, float lvl) {
        return between(VehicleTuning.PROP_J0, pitchIndex(d, lvl));
    }

    // --- the shaft ------------------------------------------------------------------------------

    /** The power coefficient: what the disc absorbs from the shaft, a share of its zero-airspeed thrust times where it quits. */
    private static float cp(PropDesign d, float lvl) {
        // A reversed disc still loads the shaft like a fine one; only its push fades toward feathered.
        float c = between(VehicleTuning.PROP_CT0, pitchIndex(d, lvl));
        return VehicleTuning.PROP_CP_PER_CT0_J0 * c * j0(d, lvl) * solidity(d);
    }

    /** Torque the disc takes from the shaft in N m at {@code n} turns a second and density {@code rho}: {@code Cp rho n^2 D^5 / 2 pi}. */
    private static float torqueNm(PropDesign d, float lvl, float n, float rho) {
        return (float) (cp(d, lvl) * rho * n * n * Math.pow(d.diameter(), 5) / (2 * Math.PI));
    }

    @Override
    public Drag getDragSuPerRpm() {
        return dragSu <= 0f ? NO_DRAG : new Drag(dragSu);
    }

    /**
     * Autorotation: a disc past its zero-thrust advance ratio ({@code J > J0}, airflow along its thrust faster than it can pull against) is
     * turned by the air. It free-runs where thrust is zero, {@code n = V / (D J0)}, and drives the shaft toward that speed with the torque it
     * would take there ({@link #torqueNm}) times {@link VehicleTuning#PROP_WIND_EFFICIENCY}, falling to nothing as the shaft reaches it; so a
     * freewheel has something to free, and a prop on a dead shaft in a dive spins up instead of braking. Only in the powered sense.
     */
    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Rpm getGeneratedRpm() {
        return new io.github.soundgoodizerfan.feedback.core.unit.Rpm(windRpmApplied);
    }

    @Override
    public io.github.soundgoodizerfan.feedback.core.unit.Su getCapacitySu() {
        return new io.github.soundgoodizerfan.feedback.core.unit.Su(windSuApplied);
    }

    /** The wind figures for airflow {@code forward} blocks a second along the thrust direction, at {@code turn} RPM and density {@code rho}. */
    private void wind(PropDesign d, double forward, float turn, float rho) {
        float lvl = pitchLevel;
        double nFree = Math.max(0, forward) / (d.diameter() * j0(d, lvl));
        double n = Math.max(0, turn) / 60.0;
        if (reversed(d, lvl) || nFree * 60 < VehicleTuning.PROP_WIND_MIN_RPM || n >= nFree) {
            windRpm = 0f;
            windSu = 0f;
            return;
        }
        windRpm = (float) (nFree * 60);
        windSu = (float) (torqueNm(d, lvl, (float) nFree, rho) * (1 - n / nFree) * condition * VehicleTuning.PROP_WIND_EFFICIENCY);
    }

    // --- the server tick --------------------------------------------------------------------------

    public void tickServer() {
        PropDesign d = design;
        if (level == null || d == null)
            return;
        carried.tick(this, d.mass());
        float turn = getRpm().value();
        rpm = turn;
        Vec3 at = Vec3.atCenterOf(worldPosition);
        if (SableCompanion.INSTANCE.getContaining(this) instanceof ServerSubLevel body)
            at = body.logicalPose().transformPosition(at);
        double y = at.y;
        output = Prototypes.output(level, worldPosition);
        if (output < 1f && Math.abs(turn) >= 1f && level instanceof ServerLevel server) {
            if (Prototypes.work(server, worldPosition, 1))
                return;
            hover(server, y);
        }
        boolean wet = level.getFluidState(BlockPos.containing(at)).is(FluidTags.WATER);
        float rho = wet ? 1.225f * VehicleTuning.WATER_OVER_AIR_DENSITY
                : 2 * VehicleTuning.AIR_HALF_DENSITY_KPG_PER_BLOCK3 * 1000f * AirDensityTable.at(level, y);
        rhoKgM3 = rho;
        Material m = MaterialTable.get().materials().get(d.material());
        float limit = wet ? VehicleTuning.PROP_TIP_SPEED_WATER : VehicleTuning.PROP_TIP_SPEED_CAP;
        if (m != null && m.mechanical().yieldStrength().isPresent() && m.density().muPerMb() > 0f)
            limit = Math.min(limit, VehicleTuning.PROP_TIP_SPEED_PER_SQRT_SPECIFIC_YIELD
                    * ModularBake.spin(m));
        tipLimit = limit;
        float n = Math.abs(turn) / 60f;
        float tip = (float) (Math.PI * d.diameter() * n);
        if (tip > limit && condition > VehicleTuning.PROP_CONDITION_FLOOR) {
            condition = Math.max(VehicleTuning.PROP_CONDITION_FLOOR, condition - VehicleTuning.PROP_WEAR_PER_TICK * (tip / limit - 1f) * io.github.soundgoodizerfan.feedback.modular.attunement.MachineKinds.wearShare(this));
            setChanged();
        }
        float drag = Math.abs(turn) < 1f ? 0f : torqueNm(d, pitchLevel, n, rho) / Math.abs(turn);
        boolean rebuild = false;
        if (drag > 0f ? Math.abs(drag - dragSu) > 0.15f * dragSu : dragSu > 0f) {
            dragSu = drag;
            rebuild = true;
        }
        float wr = windRpm, ws = windSu;
        if (Math.abs(wr - windRpmApplied) > 0.1f * Math.max(wr, windRpmApplied) + 0.5f || Math.abs(ws - windSuApplied) > 0.1f * Math.max(ws, windSuApplied) + 0.05f) {
            windRpmApplied = wr;
            windSuApplied = ws;
            rebuild = true;
        }
        if (rebuild)
            RotationPropagator.rebuildFrom(level, worldPosition);
    }

    /** A prototype's proof: the craft has risen on it and then holds its height. */
    private void hover(ServerLevel server, double y) {
        double drift = Math.abs(y - lastY) * FTuning.TICKS_PER_SECOND;
        lastY = y;
        baseY = lifting ? Math.min(baseY, y) : Double.MAX_VALUE;
        hoverTicks = y - baseY >= VehicleTuning.PROTOTYPE_HOVER_RISE && drift <= VehicleTuning.PROTOTYPE_HOVER_DRIFT ? hoverTicks + 1 : 0;
        if (hoverTicks >= VehicleTuning.PROTOTYPE_HOVER_TICKS) {
            hoverTicks = 0;
            Prototypes.running(server, worldPosition, VehicleTuning.PROTOTYPE_HOVER_TICKS);
        }
    }

    // --- the physics step -------------------------------------------------------------------------

    @Override
    public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle handle, double dt) {
        PropDesign d = design;
        float turn = rpm, rho = rhoKgM3;
        if (d == null || rho <= 0f) {
            status = 0;
            windRpm = 0f;
            windSu = 0f;
            return;
        }
        Direction facing = getBlockState().getValue(PropBlock.FACING);
        dir.set(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        var pose = subLevel.logicalPose();
        pose.transformNormal(dir, worldDir);
        handle.getLinearVelocity(lin);
        // Airflow along the thrust, whatever the shaft is doing: past the zero-thrust advance ratio it turns the disc (autorotation).
        wind(d, lin.dot(worldDir), turn, rho);
        if (Math.abs(turn) < 1f) {
            status = 0;
            lifting = false;
            return;
        }
        // A reversed shaft pushes the other way and is measured against motion along its own thrust direction.
        float lvl = pitchLevel;
        boolean flipped = reversed(d, lvl);
        float sense = Math.signum(turn) * (flipped ? -1f : 1f);
        double airspeed = Math.max(0, lin.dot(worldDir) * sense);
        float n = Math.abs(turn) / 60f;
        double diameter = d.diameter();
        double j = airspeed / (n * diameter);
        float ct0 = ct0(d, lvl), j0 = j0(d, lvl);
        double ct = ct0 * solidity(d) * Math.max(0, 1 - j / j0);
        double tip = Math.PI * diameter * n, limit = tipLimit;
        status = tip > limit ? 3 : ct <= 1e-4 ? 2 : 1;
        if (tip > limit)
            ct *= limit / tip;
        double thrustKpg = ct * rho * n * n * Math.pow(diameter, 4) / 1000.0 * condition; // N -> kpg blocks / s^2
        if (sense < 0)
            thrustKpg *= VehicleTuning.PROP_REVERSE_EFFICIENCY;
        thrustKpg *= output;
        lifting = status == 1 && worldDir.y * sense >= VehicleTuning.PROTOTYPE_HOVER_UP;
        centre.set(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
        pushed.set(dir).mul(sense * thrustKpg * dt);
        force.applyImpulseAtPoint(subLevel.getMassTracker(), centre, pushed);
        io.github.soundgoodizerfan.feedback.vehicle.ForceLedger.record(subLevel, io.github.soundgoodizerfan.feedback.vehicle.ForceLedger.Cause.PROPULSION,
                centre.x, centre.y, centre.z, pushed.x, pushed.y, pushed.z);
        // The spin's reaction on the airframe: the torque the disc takes from the shaft, against its sense.
        double q = torqueNm(d, lvl, n, rho) / Units.SU_PER_KPG_TORQUE;
        force.applyTorqueImpulse(torque.set(dir).mul(-Math.signum(turn) * q * dt));
        handle.applyForcesAndReset(force);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        carried.release(this);
    }

    // --- save ---------------------------------------------------------------------------------------

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        design = input.get(FVehicles.PROP_DESIGN.get());
        build = input.get(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (design != null)
            components.set(FVehicles.PROP_DESIGN.get(), design);
        if (build != null)
            components.set(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get(), build);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (design != null)
            PropDesign.CODEC.encodeStart(NbtOps.INSTANCE, design).ifSuccess(t -> tag.put("Design", t));
        if (build != null)
            io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.CODEC.encodeStart(NbtOps.INSTANCE, build).ifSuccess(t -> tag.put("Build", t));
        tag.putFloat("Condition", condition);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        design = tag.contains("Design") ? PropDesign.CODEC.parse(NbtOps.INSTANCE, tag.get("Design")).result().orElse(null) : null;
        build = tag.contains("Build") ? io.github.soundgoodizerfan.feedback.modular.schema.GearBuild.CODEC.parse(NbtOps.INSTANCE, tag.get("Build")).result().orElse(null) : null;
        condition = tag.contains("Condition") ? tag.getFloat("Condition") : 1f;
    }
}

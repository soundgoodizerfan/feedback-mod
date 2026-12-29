// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import org.joml.Vector3d;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.force.ForceTotal;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import io.github.soundgoodizerfan.feedback.modular.bake.FigureStore;
import io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FVehicles;
import io.github.soundgoodizerfan.feedback.space.BodyScale;
import io.github.soundgoodizerfan.feedback.vehicle.engine.FuelBlend;

import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A liquid-fuel thruster (petrochemistry spec 9.2): a fuel from the line, an oxidiser, a combustion
 * chamber and a nozzle, pushing the body it is part of along its facing at the block. The fuel is a
 * {@link FuelBlend}, so whatever arrives mixes by mass and nothing is filtered by name; thrust scales
 * with the blend's flame temperature, and the burn is the chamber's, not a timer.
 * <p>
 * The oxidiser is air, which a thruster has only in an atmosphere (not the End, not underwater), or
 * the fuel's own {@code oxygen_balance}: a fuel that carries oxygen burns anywhere, and a mixture is
 * judged by the sum. With neither, it makes no thrust: a physical impossibility, not a refusal.
 * There is no wear, because nothing about running it correctly or not damages it yet.
 * <p>
 * A gimbal nozzle ({@code Gimbal} figure, degrees) swings the thrust off the facing by two analog channels, pitch and yaw, each a
 * level from -1 to 1 of the nozzle's range; it turns toward the commanded angle at {@link VehicleTuning#GIMBAL_SLEW_DEG_PER_TICK}, and with
 * nothing commanded it is centred. The push stays at the same point of the block, so any torque comes from the body's own physics.
 */
public class ThrusterBlockEntity extends BlockEntity implements BlockEntitySubLevelActor,
        io.github.soundgoodizerfan.feedback.control.Switchable, io.github.soundgoodizerfan.feedback.control.data.DataNode,
        io.github.soundgoodizerfan.feedback.control.Analog {

    /** A gimbal's commanded levels, -1 to 1 (not saved: a thruster that loads has no signal and is centred), and its angles in degrees. */
    private float pitchLevel, yawLevel;
    private volatile float pitch, yaw;
    /** The angles last told to clients, in {@link VehicleTuning#GIMBAL_SYNC_STEP_DEG} steps. */
    private float sentPitch, sentYaw;

    /** The nozzle's range in degrees; 0 for a fixed one. */
    private float gimbal() {
        return figures.get("Gimbal", 0f);
    }

    @Override
    public void setLevel(int channel, float level) {
        if (gimbal() <= 0f || getNodeLevel() != null && Prototypes.is(getNodeLevel(), worldPosition))
            return;
        if (channel == 1)
            yawLevel = Math.clamp(level, -1f, 1f);
        else
            pitchLevel = Math.clamp(level, -1f, 1f);
    }

    /** Only a gimbal nozzle has channels; a fixed one offers none, so a program sees a plain switch. */
    @Override
    public String[] channelKeys() {
        return gimbal() > 0f ? new String[] {"feedback.analog.gimbal_pitch", "feedback.analog.gimbal_yaw"} : new String[0];
    }

    public float gimbalPitch() {
        return pitch;
    }

    public float gimbalYaw() {
        return yaw;
    }

    /** Turns toward the commanded angles, and tells clients when they have moved a step. */
    private void steer() {
        float max = gimbal();
        if (max <= 0f)
            return;
        float step = VehicleTuning.GIMBAL_SLEW_DEG_PER_TICK;
        pitch += Math.clamp(pitchLevel * max - pitch, -step, step);
        yaw += Math.clamp(yawLevel * max - yaw, -step, step);
        float qp = quantised(pitch), qy = quantised(yaw);
        if ((qp != sentPitch || qy != sentYaw) && level != null) {
            sentPitch = qp;
            sentYaw = qy;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private static float quantised(float degrees) {
        return Math.round(degrees / VehicleTuning.GIMBAL_SYNC_STEP_DEG) * VehicleTuning.GIMBAL_SYNC_STEP_DEG;
    }

    /** The push direction in the world, unit length: the facing, turned by the gimbal's two angles about the up-drawn model's x and z axes. */
    private Vector3d thrustDirection() {
        Direction facing = getBlockState().getValue(ThrusterBlock.FACING);
        Vector3d along = new Vector3d(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        if (gimbal() <= 0f || pitch == 0f && yaw == 0f)
            return along;
        double p = Math.toRadians(pitch), w = Math.toRadians(yaw);
        return ThrusterBlock.turned(facing, new Vector3d(-Math.sin(w), Math.cos(w) * Math.cos(p), Math.cos(w) * Math.sin(p)));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putFloat("GimbalPitch", sentPitch);
        tag.putFloat("GimbalYaw", sentYaw);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    /** The client takes the two angles only: the rest of the thruster is the server's. */
    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        pitch = tag.getFloat("GimbalPitch");
        yaw = tag.getFloat("GimbalYaw");
    }

    /** A block update arrives here, not at {@link #handleUpdateTag}, and would load the tag as a save. */
    @Override
    public void onDataPacket(net.minecraft.network.Connection net, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    // A switch, never a dial (the jet is the throttled one): redstone, a Timer and a Controller's actuator card start and stop the burn.
    @Override
    public boolean isEngaged() {
        return running;
    }

    @Override
    public void setEngaged(boolean engaged) {
        // a prototype is worked by hand only
        if (level != null && !level.isClientSide && !Prototypes.is(level, worldPosition))
            setRunning(engaged);
    }

    @Override
    public BlockPos getNodePos() {
        return getBlockPos();
    }

    @Override
    public Direction getNodeSide() {
        return null;
    }

    @Override
    public Level getNodeLevel() {
        return level;
    }

    @Override
    public BlockEntity getNodeOwner() {
        return this;
    }


    private final FuelBlend fuel = new FuelBlend(this::setChanged);
    private boolean running;
    private float owed;
    /** Share of a reference fuel's thrust this tick; read by the physics step, written by the server tick. */
    private volatile float power;
    /** Set by the physics step once the body moves the way it is pushed; what proves a prototype. */
    private volatile boolean moved;
    /** The nozzle it was built with; a thruster placed with no figures runs on the fixed constants. */
    private final FigureStore figures = new FigureStore();
    /** The nozzle's weight on the vehicle: the bench's mass figure, carried. */
    private final io.github.soundgoodizerfan.feedback.vehicle.CarriedMass carried = new io.github.soundgoodizerfan.feedback.vehicle.CarriedMass();

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        figures.set(input.get(FDataComponents.BLOCK_FIGURES.get()), input.get(FModular.BUILD.get()), input.get(FModular.FIGURES.get()));
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        figures.collect(components);
    }

    /** Force at the block for a reference fuel: the constant, times the nozzle's {@code Force}. */
    private float force() {
        return FTuning.THRUSTER_FORCE * figures.get("Force", 1f);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        carried.release(this);
    }

    public ThrusterBlockEntity(BlockPos pos, BlockState state) {
        super(FVehicles.THRUSTER_ENTITY.get(), pos, state);
    }

    public FuelBlend getFuel() {
        return fuel;
    }

    public boolean running() {
        return running;
    }

    public void setRunning(boolean on) {
        running = on;
        setChanged();
    }

    /**
     * The push it would make with the fuel aboard and air to burn, in Sable's force unit: what the
     * Lift's balance gauge weighs against the body. Zero with an empty tank; it ignores whether the
     * switch is on, since the gauge is read before a flight.
     */
    public float potentialThrust() {
        return fuel.isEmpty() ? 0f : force() * fuel.flame() / FTuning.ENGINE_REFERENCE_FLAME_TU * Prototypes.output(level, worldPosition);
    }

    public float power() {
        return power;
    }

    /** Air by place: an atmosphere, with the nozzle in the open. */
    private boolean hasAir(Level level) {
        double y = worldPosition.getY();
        if (SableCompanion.INSTANCE.getContaining(this) instanceof ServerSubLevel body)
            y = body.logicalPose().transformPosition(Vec3.atCenterOf(worldPosition)).y;
        return AirDensityTable.oxygen(level) && AirDensityTable.at(level, y) >= VehicleTuning.THRUSTER_MIN_AIR_DENSITY && level.getFluidState(worldPosition).isEmpty();
    }

    public void tickServer() {
        if (!(level instanceof ServerLevel server))
            return;
        carried.tick(this, figures.mass());
        steer();
        float flame = running && !fuel.isEmpty() ? fuel.flame() : 0f;
        if (flame <= 0f || (!hasAir(server) && fuel.oxygen() <= 0f)) {
            power = 0f;
            return;
        }
        // Without air, what the fuel carries is the whole supply, so thrust is cut to it.
        float oxidised = hasAir(server) ? 1f : Math.min(1f, fuel.oxygen());
        float factor = flame / FTuning.ENGINE_REFERENCE_FLAME_TU;
        power = factor * oxidised * Prototypes.output(server, worldPosition);
        if (Prototypes.is(server, worldPosition)) {
            if (Prototypes.work(server, worldPosition, 1))
                return;
            if (moved && server.getGameTime() % 20 == 0) {
                moved = false;
                Prototypes.running(server, worldPosition, 20);
            }
        }
        owed += figures.get("Burn", FTuning.THRUSTER_FUEL_MB_PER_TICK) / factor;
        int drawn = (int) owed;
        owed -= drawn;
        if (drawn > 0)
            fuel.burn(drawn);
        if (server.getGameTime() % 2 == 0) {
            Vector3d out = thrustDirection().negate();
            // A particle's size is fixed, so on a scaled body (the Gap) the flame is an orange dust of the body's scale and spread.
            double k = SableCompanion.INSTANCE.getContaining(this) instanceof ServerSubLevel body ? BodyScale.of(body) : 1.0;
            net.minecraft.core.particles.ParticleOptions fire = k < 1.0
                    ? new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1f, 0.55f, 0.12f), (float) Math.max(0.01, k))
                    : ParticleTypes.FLAME;
            server.sendParticles(fire, worldPosition.getX() + 0.5 + out.x * 0.7,
                    worldPosition.getY() + 0.5 + out.y * 0.7, worldPosition.getZ() + 0.5 + out.z * 0.7,
                    2, 0.1 * k, 0.1 * k, 0.1 * k, 0.02 * k);
        }
    }

    /** Every physics step, on the server: a push at the block along the facing, in the body's own frame. */
    @Override
    public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle handle, double timeStep) {
        float p = power;
        if (p <= 0f)
            return;
        Vector3d at = new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
        Vector3d impulse = thrustDirection()
                .mul(force() * p * timeStep * io.github.soundgoodizerfan.feedback.space.BodyScale.force(subLevel));
        ForceTotal one = new ForceTotal();
        one.applyImpulseAtPoint(subLevel.getMassTracker(), at, impulse);
        ForceLedger.record(subLevel, ForceLedger.Cause.PROPULSION, at.x, at.y, at.z, impulse.x, impulse.y, impulse.z);

        handle.applyForcesAndReset(one);

        if (!moved) {
            Vector3d along = thrustDirection();
            subLevel.logicalPose().transformNormal(along);
            moved = handle.getLinearVelocity(new Vector3d()).dot(along) >= VehicleTuning.PROTOTYPE_MOVE_SPEED;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Running", running);
        CompoundTag fuelTag = new CompoundTag();
        fuel.save(fuelTag);
        tag.put("Fuel", fuelTag);
        figures.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        running = tag.getBoolean("Running");
        if (tag.contains("Fuel"))
            fuel.load(tag.getCompound("Fuel"));
        figures.load(tag, registries);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;

import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import io.github.soundgoodizerfan.feedback.fitting.adapter.AdaptedBlockEntity;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base block entity for a machine that is, from end to end, a place on a shaft: shafts, cranks, wheels, most machines. It
 * owns one {@link RotationPort} and answers for it ({@link RotationPort.Host}); everything about being in a run (ratio,
 * network, the ledger, the synced speed and angle) lives in the port, and the network and propagator ask {@link RotationPorts}
 * for it and never test this class. A block that only <em>has</em> a shaft somewhere in it owns a port directly and does not
 * extend this.
 * <p>
 * The port knows very little, deliberately: its <em>ratio</em> (how its speed relates to the network's) and the Su it supplies or
 * demands. Speed belongs to {@link RotationNetwork}: the whole run turns as one object, which is what makes momentum possible.
 */
public abstract class RotationNode extends AdaptedBlockEntity implements RotationPort.Host, RotationHolder {

    private final RotationPort port = new RotationPort(this, this);

    public RotationNode(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The "this contributes nothing" answers, named once: records are immutable, so one instance per zero is free. */
    protected static final Rpm ZERO_RPM = new Rpm(0);
    protected static final Su NO_SU = new Su(0);
    protected static final Drag NO_DRAG = new Drag(0);

    /** Degrees a tick per RPM; see {@link RotationPort#DEGREES_PER_TICK_PER_RPM}. */
    public static final float DEGREES_PER_TICK_PER_RPM = RotationPort.DEGREES_PER_TICK_PER_RPM;

    // --- the port -----------------------------------------------------------------------------

    public RotationPort rotationPort() {
        return port;
    }

    @Nullable
    @Override
    public RotationPort rotationPort(int voxel) {
        return voxel == PortAddress.WHOLE ? port : null;
    }

    @Override
    public List<RotationPort> rotationPorts() {
        return List.of(port);
    }

    // --- what subclasses define -------------------------------------------------------------

    /** RPM this node produces on its own. Zero for anything that merely passes rotation along. */
    @Override
    public Rpm getGeneratedRpm() {
        return ZERO_RPM;
    }

    /** Torque in Su this node can supply on its own shaft; the network refers it by |ratio|. Meaningless unless {@link #isSource()}. */
    @Override
    public Su getCapacitySu() {
        return NO_SU;
    }

    /**
     * Su this node demands regardless of speed -- a machine's working draw, a torque on this node's own shaft.
     * The network refers it to the run's shaft by |ratio| (power is the same each side of a gear).
     * <p>
     * Split from {@link #getDragSuPerRpm()} so the network can hold one figure for each and
     * recompute live load from speed without walking every member each tick.
     */
    @Override
    public Su getLoadSu() {
        return NO_SU;
    }

    /** Whether this node stands in a finespace voxel (its port answers at one): it is then a voxel's share of its full-size figures. */
    protected final boolean inVoxel() {
        return port.address().isVoxel();
    }

    /** {@code full} as this node holds it: scaled to a voxel when hosted in one. */
    protected final Drag fitDrag(Drag full) {
        return inVoxel() ? new Drag(full.suPerRpm() * io.github.soundgoodizerfan.feedback.vehicle.VehicleTuning.MICRO_ROTATION_DRAG_SCALE) : full;
    }

    /** {@code full} as this node holds it: scaled to a voxel when hosted in one. */
    protected final Inertia fitInertia(Inertia full) {
        return inVoxel() ? new Inertia(full.suTicksPerRpm() * io.github.soundgoodizerfan.feedback.vehicle.VehicleTuning.MICRO_ROTATION_INERTIA_SCALE) : full;
    }

    /** Su this node demands per RPM: friction, which costs nothing while stopped. */
    @Override
    public Drag getDragSuPerRpm() {
        return NO_DRAG;
    }

    /** How much this node resists a change in the network's speed. */
    @Override
    public Inertia getInertia() {
        return RotationTuning.SHAFT_INERTIA;
    }

    @Override
    public boolean isSource() {
        return getGeneratedRpm().value() != 0;
    }

    /** Whether this node is turning: the one answer to "am I running" for anything on a shaft. */
    public boolean isTurning() {
        return port.isTurning();
    }

    /** See {@link RotationPort#loadChanged()}. */
    public void loadChanged() {
        port.loadChanged();
    }

    // --- speed ------------------------------------------------------------------------------

    /** This node's actual speed; see {@link RotationPort#getRpm()}. */
    public Rpm getRpm() {
        return port.getRpm();
    }

    public float getRatio() {
        return port.getRatio();
    }

    public void setRatio(float ratio) {
        port.setRatio(ratio);
    }

    @Nullable
    public RotationNetwork getNetwork() {
        return port.getNetwork();
    }

    public boolean isOverstressed() {
        return port.isOverstressed();
    }

    public Su getNetworkLoadSu() {
        return port.getNetworkLoadSu();
    }

    /**
     * Start this node's looping sound, if it is turning. Called on the client when a sync arrives,
     * so a loop starts the moment the client learns the part moves; the loop ends itself.
     * A passive part whirs; a source with a voice of its own overrides this.
     */
    protected void startSound() {
        io.github.soundgoodizerfan.feedback.client.BlockLoops.whir(this, port);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        startSound();
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        super.onDataPacket(net, packet, registries);
        startSound();
    }

    public void tickClient() {
        port.tickClient();
    }

    /** Accumulated rotation in degrees. Client-side; the server never renders anything. */
    public float getVisualAngle() {
        return port.getVisualAngle(0f);
    }

    /**
     * Rotation in degrees at a point partway through the current tick: frames are far shorter than ticks, so drawing the
     * tick's angle directly makes a slow shaft step twenty times a second.
     */
    public float getVisualAngle(float partialTick) {
        return port.getVisualAngle(partialTick);
    }

    // --- lifecycle --------------------------------------------------------------------------

    @Override
    public void onLoad() {
        super.onLoad();
        port.added();
    }

    @Override
    protected void leaveGrids() {
        port.removed(unloaded);
    }

    // --- persistence ------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        port.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        port.load(tag);
    }
}

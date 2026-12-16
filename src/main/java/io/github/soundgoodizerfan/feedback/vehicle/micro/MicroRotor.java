/*
 * Feedback -- a Minecraft technology mod.
 * Copyright (C) 2026 soundgoodizerfan
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * Assets under src/main/resources/assets are NOT covered by this licence.
 * See LICENSE-ASSETS.
 */
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import io.github.soundgoodizerfan.feedback.core.port.Place;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.vehicle.VehicleTuning;
import io.github.soundgoodizerfan.feedback.core.rotation.MicroRotation;
import io.github.soundgoodizerfan.feedback.core.port.PortAddress;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationPort;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNetwork;
import io.github.soundgoodizerfan.feedback.core.rotation.RotationNode;
import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * One rotation voxel in a micro cell ({@code docs/dev/vehicle.md}): a member of a rotation network that is not a block entity. Held by its
 * {@link MicroCellBlockEntity}, one per voxel whose block is a {@link MicroRotation}; it generates
 * and demands nothing, and drags and weighs its full-size part scaled by
 * {@link VehicleTuning#MICRO_ROTATION_DRAG_SCALE} and {@link VehicleTuning#MICRO_ROTATION_INERTIA_SCALE}.
 * Speed and angle mirror {@link RotationNode}'s: the network's, scaled by the ratio, on the server;
 * the last synced, extrapolated, on the client.
 */
public final class MicroRotor implements RotationPort.Host {

    private static final Rpm ZERO_RPM = new Rpm(0);
    private static final Su NO_SU = new Su(0);

    private final MicroCellBlockEntity cell;
    private final int index;
    private final BlockState state;
    private final RotationPort port;

    /** A flywheel voxel's rim condition, 1 down to {@link FTuning#FLYWHEEL_CONDITION_FLOOR}; a strained rim carries less inertia. */
    private float condition = 1f;
    /** A differential voxel's share, how far it has moved its speed from even (see {@code DifferentialBlock.step}); zero for any other part. */
    private float share;
    /** A pulley voxel's belt condition, 1 down to 0; 0 means unset (read as new). */
    private float beltWear;
    /** Client: game time the synced figures are from; MIN_VALUE until first drawn. */
    private long syncTick = Long.MIN_VALUE;

    MicroRotor(MicroCellBlockEntity cell, int index, BlockState state) {
        this.cell = cell;
        this.index = index;
        this.state = state;
        this.port = new RotationPort(this, new Place() {
            @Override
            public Level level() {
                return cell.getLevel();
            }

            @Override
            public BlockState state() {
                return state;
            }

            @Override
            public boolean live() {
                Level level = cell.getLevel();
                return level != null && !cell.isRemoved() && cell.rotor(index) == MicroRotor.this
                        && level.getBlockEntity(cell.getBlockPos()) == cell;
            }
        }, new PortAddress(cell.getBlockPos(), index));
    }

    /** This voxel's place on a shaft run. */
    public RotationPort port() {
        return port;
    }

    public MicroCellBlockEntity cell() {
        return cell;
    }

    public int index() {
        return index;
    }

    public BlockState state() {
        return state;
    }

    MicroRotation part() {
        return (MicroRotation) state.getBlock();
    }

    public float condition() {
        return condition;
    }

    public float share() {
        return share;
    }

    public void setShare(float share) {
        this.share = share;
    }

    float beltWear() {
        return beltWear;
    }

    void setBeltWear(float wear) {
        this.beltWear = wear;
    }

    void setCondition(float condition) {
        this.condition = condition;
    }

    @Nullable
    public RotationNetwork getNetwork() {
        return port.getNetwork();
    }

    public void setNetwork(@Nullable RotationNetwork network) {
        port.setNetwork(network);
    }

    public float getRatio() {
        return port.getRatio();
    }

    public Rpm getRpm() {
        return port.getRpm();
    }

    float liveRpm() {
        return port.liveRpm();
    }

    float livePhase() {
        return port.livePhase();
    }

    @Override
    public Rpm getGeneratedRpm() {
        return ZERO_RPM;
    }

    @Override
    public Su getCapacitySu() {
        return NO_SU;
    }

    @Override
    public Su getLoadSu() {
        return NO_SU;
    }

    @Override
    public Drag getDragSuPerRpm() {
        return new Drag(part().getDragSuPerRpm().suPerRpm() * VehicleTuning.MICRO_ROTATION_DRAG_SCALE);
    }

    @Override
    public Inertia getInertia() {
        var bearing = cell.bearing(index);
        // A turned body's inertia is the real body's: no micro scale on it.
        return new Inertia(part().getInertia().suTicksPerRpm() * VehicleTuning.MICRO_ROTATION_INERTIA_SCALE * condition
                + (bearing == null ? 0 : bearing.runInertia()));
    }

    /** A rotor shows no ledger readout, so the Su figures need no saving; the cell saves its own speed and angle. */
    @Override
    public void setChanged() {
    }

    @Override
    public void sync() {
        cell.syncSpin();
    }

    /** Figures from a saved or synced tag; the client restarts its extrapolation from them. */
    void load(float rpm, float phase) {
        port.hear(rpm, phase);
        this.syncTick = Long.MIN_VALUE;
    }

    /**
     * Client: the angle in degrees at {@code partialTick}, extrapolated from the last sync at the
     * synced speed, with the same figure {@link io.github.soundgoodizerfan.feedback.core.rotation.RotationNode#getVisualAngle(float)} uses.
     */
    public float angle(long gameTime, float partialTick) {
        if (syncTick == Long.MIN_VALUE)
            syncTick = gameTime;
        // In double: a steady run syncs once and then extrapolates for as long as it turns.
        return (float) ((port.heardPhase() + (double) port.heardRpm() * RotationPort.DEGREES_PER_TICK_PER_RPM
                * (gameTime - syncTick + partialTick)) % 360.0);
    }
}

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
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.unit.Drag;
import io.github.soundgoodizerfan.feedback.core.unit.Inertia;
import io.github.soundgoodizerfan.feedback.core.unit.Rpm;
import io.github.soundgoodizerfan.feedback.core.unit.Su;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A place a shaft run can be joined: the one thing {@link RotationNetwork} and {@link RotationPropagator} count and walk.
 * <p>
 * A port is not a block entity and not a class to extend. A block entity (or a micro cell's voxel) <em>owns</em> one and
 * answers for it through a {@link Host}: what it supplies, demands and weighs, and how it tells clients. The port holds
 * everything membership needs and nothing else: its {@link #ratio}, the {@link RotationNetwork} it is in, the ledger
 * the network last reported, the speed and angle the client last heard, and the {@link PortAddress} it answers at. So a
 * block that merely has a shaft in it (the puddling furnace's rabble, a dynamotor's rotor) owns a port and is not a "rotation node";
 * and the finespace voxel address ({@code (pos, voxel)}, entry 11) is the same port with a voxel in its address.
 * <p>
 * Who asks: {@link RotationPorts#at}, the lookup for "the port at this place". Nothing outside this package tests a class.
 * <p>
 * Speed and angle belong to the network (the whole run turns as one object); a port scales them by its ratio, and on the
 * client, where there is no network, reports what the server last said. Derived in design from Create's
 * {@code KineticBlockEntity} (MIT), much smaller.
 */
public final class RotationPort {

    /** What the owner of a port supplies, and the two things it does for it. */
    public interface Host {

        /** RPM produced on its own: zero for anything that merely passes rotation along. */
        Rpm getGeneratedRpm();

        /** Torque in Su supplied on the owner's own shaft; the network refers it by |ratio|. Meaningless unless {@link #isSource()}. */
        Su getCapacitySu();

        /** Su demanded regardless of speed, on the owner's own shaft (referred to the run by |ratio|). */
        Su getLoadSu();

        /** Su demanded per RPM: friction, which costs nothing while stopped. */
        Drag getDragSuPerRpm();

        /** How much the owner resists a change in the run's speed. */
        Inertia getInertia();

        default boolean isSource() {
            return getGeneratedRpm().value() != 0;
        }

        /** Mark the owner dirty (the ledger moved). */
        void setChanged();

        /** Send the owner's state, speed and angle included, to clients now. */
        void sync();
    }

    /** Where a port stands: the world around it, the block it is in, whether it still stands there. */
    public interface Place {
        @Nullable
        Level level();

        BlockState state();

        /** False once the port is no longer what stands in the world (broken, replaced by a reload, taken out of its cell). */
        boolean live();

        /** A block entity standing in its own block. */
        static Place of(BlockEntity be) {
            return new Place() {
                @Override
                public Level level() {
                    return be.getLevel();
                }

                @Override
                public BlockState state() {
                    return be.getBlockState();
                }

                @Override
                public boolean live() {
                    return be.getLevel() != null && be.getLevel().getBlockEntity(be.getBlockPos()) == be;
                }
            };
        }
    }

    /**
     * Degrees of rotation per tick, per RPM. One revolution is 360 degrees and RPM counts revolutions per 60 seconds of 20
     * ticks, so one RPM is 360/1200 = 0.3 degrees per tick. The renderer extrapolates with exactly this figure; were the two
     * to disagree the shaft would lurch around the angle the simulation holds.
     */
    public static final float DEGREES_PER_TICK_PER_RPM = 0.3f;

    /** A sync is due when the speed is this far (RPM) or this share of the faster of the two from what the client heard. */
    private static final float SYNC_RPM = 5f, SYNC_SHARE = 0.05f;
    /** Or when the client, turning at the speed it heard, would be this many degrees off the run's true angle. */
    private static final float SYNC_ANGLE_TOLERANCE = 15f;

    private final Host host;
    private Place place;
    private PortAddress address;

    /** This port's speed as a multiple of the network's. 1 for a plain shaft; gearing makes it something else, negative turns the other way. */
    private float ratio = 1f;
    @Nullable
    private RotationNetwork network;

    private float networkCapacitySu;
    private float networkLoadSu;

    /** Speed as the client last heard it; on the server, the speed last sent. */
    private float syncedRpm;
    /** Client side: accumulated (or, with no ticking owner, last heard) angle in degrees. */
    private float visualAngle;
    /** Server side: the run's angle and the game time when clients were last sent this port's speed; -1 until the first send. */
    private float syncedPhase;
    private long syncedTick = -1L;
    private int speedSyncs;

    /** A port of {@code be}, answered for by {@code host}, in the block entity's own block. */
    public RotationPort(Host host, BlockEntity be) {
        this(host, Place.of(be), PortAddress.block(be.getBlockPos()));
    }

    public RotationPort(Host host, Place place, PortAddress address) {
        this.host = host;
        this.place = place;
        this.address = address;
    }

    // --- where --------------------------------------------------------------------------------

    public PortAddress address() {
        return address;
    }

    public BlockPos getBlockPos() {
        return address.pos();
    }

    @Nullable
    public Level getLevel() {
        return place.level();
    }

    /** The state of the block in this port's place, which decides how it couples to its neighbours. */
    public BlockState state() {
        return place.state();
    }

    public boolean isLive() {
        return place.live();
    }

    /** The owner moved house: a machine hosted in a micro cell now answers at a voxel of the cell. */
    public void moveTo(Place place, PortAddress address) {
        this.place = place;
        this.address = address;
    }

    // --- what the owner says ---------------------------------------------------------------------

    public Rpm getGeneratedRpm() {
        return host.getGeneratedRpm();
    }

    public Su getCapacitySu() {
        return host.getCapacitySu();
    }

    public Su getLoadSu() {
        return host.getLoadSu();
    }

    public Drag getDragSuPerRpm() {
        return host.getDragSuPerRpm();
    }

    public Inertia getInertia() {
        return host.getInertia();
    }

    public boolean isSource() {
        return host.isSource();
    }

    // --- membership ----------------------------------------------------------------------------

    public float getRatio() {
        return ratio;
    }

    public void setRatio(float ratio) {
        this.ratio = ratio;
    }

    @Nullable
    public RotationNetwork getNetwork() {
        return network;
    }

    public void setNetwork(@Nullable RotationNetwork network) {
        this.network = network;
    }

    public boolean isOverstressed() {
        return network != null && network.isOverstressed();
    }

    /** The Su ledger the network last reported: what the run can supply and what it demands. */
    public Su getNetworkCapacitySu() {
        return new Su(networkCapacitySu);
    }

    public Su getNetworkLoadSu() {
        return new Su(networkLoadSu);
    }

    /** The Su ledger moved. */
    public void onNetworkChanged(Su capacitySu, Su loadSu) {
        this.networkCapacitySu = capacitySu.value();
        this.networkLoadSu = loadSu.value();
        host.setChanged();
    }

    /** Server side: this port came into the world; its run is rebuilt next tick. */
    public void added() {
        Level level = getLevel();
        if (level != null && !level.isClientSide)
            RotationPropagator.queue(level, address.pos());
    }

    /** Server side: this port left the world. Unloaded only leaves its run; broken also rebuilds what it held together. */
    public void removed(boolean unloaded) {
        Level level = getLevel();
        if (level == null || level.isClientSide)
            return;
        if (!unloaded)
            RotationPropagator.onRemoved(level, address.pos(), this);
        else if (network != null)
            network.remove(this);
    }

    /**
     * Call when the owner's load, capacity or whether it is a source may have changed without anything on the run changing.
     * The network keeps a cached ledger that only {@code recalculate()} refreshes.
     */
    public void loadChanged() {
        Level level = getLevel();
        if (level != null && !level.isClientSide && network != null)
            network.recalculate();
    }

    // --- speed ---------------------------------------------------------------------------------

    /**
     * This port's actual speed: on the server the run's live speed scaled by the ratio; on the client, with no network to
     * ask, whatever the server last told us.
     */
    public Rpm getRpm() {
        return new Rpm(liveRpm());
    }

    /** Whether this port is turning: the one answer to "am I running". */
    public boolean isTurning() {
        return RotationTuning.turning(getRpm());
    }

    public float liveRpm() {
        Level level = getLevel();
        if (level == null || level.isClientSide || network == null)
            return syncedRpm;
        return network.getCurrentRpm().value() * ratio;
    }

    /**
     * The run's shared angle scaled by gearing. Taken from the network rather than accumulated per block, because a shaft
     * run is bolted together and its parts cannot be at different angles: every port reads the same number.
     */
    public float livePhase() {
        Level level = getLevel();
        if (level == null || level.isClientSide || network == null)
            return visualAngle;
        return network.getPhase() * ratio;
    }

    /** The speed the client last heard (the server: last sent). */
    public float heardRpm() {
        return syncedRpm;
    }

    /** The angle the client last heard, or accumulated since. */
    public float heardPhase() {
        return visualAngle;
    }

    /** Client side: a figure from a tag; extrapolation restarts from it. */
    public void hear(float rpm, float phase) {
        this.syncedRpm = rpm;
        this.visualAngle = phase;
    }

    /** The network's speed moved; called every tick while it does, so keep it cheap. */
    public void onNetworkSpeedChanged() {
        onNetworkSpeedChanged(false);
    }

    /**
     * A sync when the speed moved {@link #SYNC_RPM} or {@link #SYNC_SHARE}, left or crossed zero, reached its target
     * ({@code settled}), or the client, extrapolating at the speed it heard ({@link #DEGREES_PER_TICK_PER_RPM} a tick), would be
     * {@link #SYNC_ANGLE_TOLERANCE} degrees off the run's true angle.
     */
    public void onNetworkSpeedChanged(boolean settled) {
        float rpm = liveRpm();
        float gap = Math.abs(rpm - syncedRpm);
        boolean crossed = rpm != syncedRpm && (rpm == 0 || syncedRpm == 0 || Math.signum(rpm) != Math.signum(syncedRpm));
        boolean due = crossed || settled && gap > 0f || gap >= Math.max(SYNC_RPM, SYNC_SHARE * Math.max(Math.abs(rpm), Math.abs(syncedRpm)));
        Level level = getLevel();
        if (!due && syncedTick >= 0 && level != null) {
            float predicted = syncedPhase + syncedRpm * DEGREES_PER_TICK_PER_RPM * (level.getGameTime() - syncedTick);
            float off = Math.floorMod((int) Math.round(livePhase() - predicted) + 180, 360) - 180;
            due = Math.abs(off) >= SYNC_ANGLE_TOLERANCE;
        }
        if (due) {
            syncedRpm = rpm;
            syncedPhase = livePhase();
            syncedTick = level == null ? -1L : level.getGameTime();
            if (++speedSyncs % 1000 == 0)
                io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("Rotation port {} has synced speed {} times", address, speedSyncs);
            host.sync();
        }
    }

    /**
     * Push this port's speed to clients whether or not it changed. A rebuild can hand a port a speed identical to the one its
     * old network had (adding a shaft to a run already turning), and then nothing ever changes and nothing ever syncs, so the
     * client goes on believing the run is stopped while the server turns it.
     */
    public void syncSpeedNow() {
        syncedRpm = liveRpm();
        visualAngle = livePhase();
        syncedPhase = visualAngle;
        Level level = getLevel();
        syncedTick = level == null ? -1L : level.getGameTime();
        host.sync();
    }

    /** Client side, once a tick: advance the extrapolated angle. */
    public void tickClient() {
        visualAngle = (visualAngle + liveRpm() * DEGREES_PER_TICK_PER_RPM) % 360f;
    }

    /** The angle in degrees partway through the current tick, extrapolated from the last tick at the current speed. */
    public float getVisualAngle(float partialTick) {
        return visualAngle + liveRpm() * DEGREES_PER_TICK_PER_RPM * partialTick;
    }

    // --- persistence ---------------------------------------------------------------------------

    /**
     * Write what is true NOW, not what was last cached: on the server the live values are on the network and change every
     * tick, and shipping the cached ones made every sync hand the client a stale angle (a machine changing speed rubber-banded).
     */
    public void save(CompoundTag tag) {
        tag.putFloat("Rpm", liveRpm());
        tag.putFloat("Phase", livePhase());
        tag.putFloat("Ratio", ratio);
        tag.putFloat("CapacitySu", networkCapacitySu);
        tag.putFloat("LoadSu", networkLoadSu);
    }

    public void load(CompoundTag tag) {
        syncedRpm = tag.getFloat("Rpm");
        visualAngle = tag.getFloat("Phase");
        ratio = tag.contains("Ratio") ? tag.getFloat("Ratio") : 1f;
        networkCapacitySu = tag.getFloat("CapacitySu");
        networkLoadSu = tag.getFloat("LoadSu");
    }
}

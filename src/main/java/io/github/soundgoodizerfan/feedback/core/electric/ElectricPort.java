// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.electric;

import io.github.soundgoodizerfan.feedback.core.port.Place;
import io.github.soundgoodizerfan.feedback.core.port.PortAddress;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A place an electrical run can be joined: the one thing {@link ElectricPropagator} walks and {@link ElectricRun} resolves. The same shape
 * as {@code RotationPort}: not a block entity and not a class to extend, but an object a block entity (or a fitting's hidden node, or a
 * machine hosted in a finespace voxel) <em>owns</em> and answers for through its {@link ElectricMember} (the {@code Host}: role, offered
 * band, wanted amps, and the {@code onResolved} callback). The port holds what membership needs: its {@link PortAddress}, {@link Place},
 * the {@link ElectricRun} it is in, the figures the run last resolved for it, and the one face it touches the line across when it is a
 * fitting. Found only through {@link ElectricPorts}.
 */
public final class ElectricPort implements ElectricMember {

    private final ElectricMember host;
    private Place place;
    private PortAddress address;
    @Nullable
    private Direction mountFace;

    @Nullable
    private ElectricRun run;
    private VoltageBand band = VoltageBand.LV;
    private float seenEu;
    private float amps;
    private float wanted;
    private boolean blocked;

    /** A port of {@code be}, answered for by {@code host} (usually {@code be} itself), in the block entity's own block. */
    public ElectricPort(ElectricMember host, BlockEntity be) {
        this(host, Place.of(be), PortAddress.block(be.getBlockPos()));
    }

    public ElectricPort(ElectricMember host, Place place, PortAddress address) {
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

    /** The owner this port answers for (what a {@link #joins} test is shown, and what a caller that needs the machine itself asks for). */
    public ElectricMember host() {
        return host;
    }

    /**
     * Marks this port as an adapter fitting on a machine ({@code fitting/adapter/Adapters}): it shares the host's position and joins the
     * line only across {@code face}.
     */
    public void mount(Direction face) {
        mountFace = face;
    }

    /** The one face a fitted port touches the line across; null for a block, which touches on all six. */
    @Nullable
    public Direction mountFace() {
        return mountFace;
    }

    // --- the run ------------------------------------------------------------------------------

    @Nullable
    public ElectricRun getRun() {
        return run;
    }

    void setRun(@Nullable ElectricRun run) {
        this.run = run;
    }

    /** True once the owner is unloaded or removed: the propagator never rebuilds through a port that is gone. */
    public boolean isGone() {
        return host.isGone();
    }

    // --- the reading --------------------------------------------------------------------------

    /** The run's band here; LV when nothing arrives (read with {@link #getPacketEu}). */
    public VoltageBand getBand() {
        return band;
    }

    /** Eu in the packet here: on a wire, what is left after the loss behind it; at a sink, what it receives; at a source, what it sends. */
    public float getPacketEu() {
        return seenEu;
    }

    /** Whether any packet reaches this port. */
    public boolean hasPacket() {
        return seenEu > 0f;
    }

    /** Current through a wire, delivered to a sink, or drawn from a source. */
    public float getAmps() {
        return amps;
    }

    /** SINK: the current it asked for. A reading below this is a starved sink. */
    public float getWantedAmps() {
        return wanted;
    }

    /** SOURCE: active but outbid by a higher voltage on its run, so supplying nothing. */
    public boolean isBlocked() {
        return blocked;
    }

    @Nullable
    public VoltageBand touchBand() {
        return host.touchBand();
    }

    // --- ElectricMember: the run's view, which is the owner's answers -------------------------

    @Override
    public Role role() {
        return host.role();
    }

    @Nullable
    @Override
    public VoltageBand sourceBand() {
        return host.sourceBand();
    }

    @Override
    public float sourceAmps() {
        return host.sourceAmps();
    }

    @Override
    public boolean reserve() {
        return host.reserve();
    }

    @Override
    public float reserveWantedAmps() {
        return host.reserveWantedAmps();
    }

    @Override
    public float wantedAmps() {
        return host.wantedAmps();
    }

    @Override
    public VoltageBand ratedBand() {
        return host.ratedBand();
    }

    @Override
    public boolean conducting() {
        return host.conducting();
    }

    @Override
    public boolean joins(ElectricMember other) {
        return host.joins(other instanceof ElectricPort port ? port.host : other);
    }

    @Override
    public boolean bare() {
        return host.bare();
    }

    @Override
    public float lossPerPacket() {
        return host.lossPerPacket();
    }

    @Override
    public void onResolved(VoltageBand band, float eu, float amps, float wanted, boolean blocked) {
        this.band = band;
        this.seenEu = eu;
        this.amps = amps;
        this.wanted = wanted;
        this.blocked = blocked;
        host.onResolved(band, eu, amps, wanted, blocked);
    }
}

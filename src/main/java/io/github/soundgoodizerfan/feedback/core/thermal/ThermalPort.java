// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import io.github.soundgoodizerfan.feedback.core.port.Place;
import io.github.soundgoodizerfan.feedback.core.port.PortAddress;
import io.github.soundgoodizerfan.feedback.core.unit.Conductance;
import io.github.soundgoodizerfan.feedback.core.unit.ThermalMass;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A place something that holds a temperature can be reached: the thermal counterpart of {@code RotationPort} and {@code ElectricPort}, with the
 * same {@link Place} and {@link PortAddress}. The {@link ThermalBody} is the host: temperature, mass and leak stay with it (nothing here is
 * state, so a port is a cheap addressed view and is made when asked), and the port adds where it is: a block, or a voxel of a finespace
 * cell. Found only through {@link ThermalPorts}; an electric kiln or heater owns a thermal body and an electric member and answers to
 * both lookups, whatever it extends.
 */
public final class ThermalPort {

    private final ThermalBody host;
    private final Place place;
    private final PortAddress address;

    public ThermalPort(ThermalBody host, BlockEntity be) {
        this(host, Place.of(be), PortAddress.block(be.getBlockPos()));
    }

    public ThermalPort(ThermalBody host, Place place, PortAddress address) {
        this.host = host;
        this.place = place;
        this.address = address;
    }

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

    /** The body this port answers for, for the code that works on the body itself (a process step, a catch-up). */
    public ThermalBody host() {
        return host;
    }

    public Tu getTemperature() {
        return host.getTemperature();
    }

    public Tu slotTemperature(int slot) {
        return host.slotTemperature(slot);
    }

    public void setTemperature(Tu tu) {
        host.setTemperature(tu);
    }

    public ThermalMass getThermalMass() {
        return host.getThermalMass();
    }

    public Conductance getLeak() {
        return host.getLeak();
    }

    public boolean hasThermowell() {
        return host.hasThermowell();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** The one lookup for "the thermal port here"; see {@code RotationPorts}. */
public final class ThermalPorts {

    private ThermalPorts() {
    }

    /** The whole-block thermal port of {@code be}, or null. */
    @Nullable
    public static ThermalPort of(@Nullable BlockEntity be) {
        return be instanceof ThermalHolder holder ? holder.thermalPort(PortAddress.WHOLE) : null;
    }

    @Nullable
    public static ThermalPort at(Level level, BlockPos pos) {
        return level.isLoaded(pos) ? of(level.getBlockEntity(pos)) : null;
    }

    /** The port at {@code address} (a block, or a hosted machine's voxel of a cell). */
    @Nullable
    public static ThermalPort at(Level level, PortAddress address) {
        if (!level.isLoaded(address.pos()) || !(level.getBlockEntity(address.pos()) instanceof ThermalHolder holder))
            return null;
        return holder.thermalPort(address.voxel());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.electric;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** The one lookup for "the electric port here"; see {@code RotationPorts} for why this is not a registered capability. */
public final class ElectricPorts {

    private ElectricPorts() {
    }

    /** The port {@code be} owns for its whole block (not a fitting's), or null. */
    @Nullable
    public static ElectricPort of(@Nullable BlockEntity be) {
        if (be instanceof ElectricHolder holder)
            for (ElectricPort port : holder.electricPorts())
                if (port.mountFace() == null && !port.address().isVoxel())
                    return port;
        return null;
    }

    @Nullable
    public static ElectricPort at(Level level, BlockPos pos) {
        return level.isLoaded(pos) ? of(level.getBlockEntity(pos)) : null;
    }

    /** The fitting mounted on face {@code face} of {@code be}, or null. */
    @Nullable
    public static ElectricPort mountedOn(@Nullable BlockEntity be, Direction face) {
        if (be instanceof ElectricHolder holder)
            for (ElectricPort port : holder.electricPorts())
                if (port.mountFace() == face)
                    return port;
        return null;
    }

    /** Every live port in the block at {@code pos}: the block's own, its fittings', or each machine a finespace cell hosts. */
    public static List<ElectricPort> allAt(Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof ElectricHolder holder))
            return List.of();
        return holder.electricPorts().stream().filter(p -> !p.isGone()).toList();
    }

    /** The hosted port at voxel {@code voxel} of the micro cell at {@code at}, or null. */
    @Nullable
    public static ElectricPort at(Level level, PortAddress at) {
        if (!at.isVoxel() || !level.isLoaded(at.pos()) || !(level.getBlockEntity(at.pos()) instanceof ElectricHolder holder))
            return null;
        for (ElectricPort port : holder.electricPorts())
            if (port.address().voxel() == at.voxel())
                return port;
        return null;
    }
}

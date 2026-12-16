// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The one lookup for "the rotation port here": the capability seam. A block entity exposes ports by implementing
 * {@link RotationHolder}; callers ask here and never test a class. (NeoForge's capability registry is per block entity
 * type and built for item, fluid and energy handlers; this is the same shape for a domain that is ours, and swapping the
 * body for a registered capability changes nothing for a caller.)
 */
public final class RotationPorts {

    private RotationPorts() {
    }

    /** The whole-block port of {@code be}, or null. */
    @Nullable
    public static RotationPort of(@Nullable BlockEntity be) {
        return be instanceof RotationHolder holder ? holder.rotationPort(PortAddress.WHOLE) : null;
    }

    /** The whole-block port at {@code pos} (null if not loaded or none). */
    @Nullable
    public static RotationPort at(Level level, BlockPos pos) {
        return level.isLoaded(pos) ? of(level.getBlockEntity(pos)) : null;
    }

    /** The port at {@code address}. */
    @Nullable
    public static RotationPort at(Level level, PortAddress address) {
        if (!level.isLoaded(address.pos()))
            return null;
        return level.getBlockEntity(address.pos()) instanceof RotationHolder holder ? holder.rotationPort(address.voxel()) : null;
    }

    /** Every port in the block at {@code pos}: the block's own, a micro cell's voxels, or none. */
    public static List<RotationPort> allAt(Level level, BlockPos pos) {
        if (!level.isLoaded(pos))
            return List.of();
        return level.getBlockEntity(pos) instanceof RotationHolder holder ? holder.rotationPorts() : List.of();
    }
}

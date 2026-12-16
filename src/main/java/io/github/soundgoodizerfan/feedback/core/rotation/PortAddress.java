// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.rotation;

import net.minecraft.core.BlockPos;

/**
 * Where a port answers: a block, and a finespace voxel inside it. {@link #WHOLE} is the block itself (an ordinary
 * machine's shaft); {@code 0..63} is a voxel of the 4x4x4 area in a micro cell, indexed as {@code x + 4y + 16z}.
 * The same pair addresses a link's far end ({@code RotationNetworks.Link}).
 */
public record PortAddress(BlockPos pos, int voxel) {

    public static final int WHOLE = -1;

    public static PortAddress block(BlockPos pos) {
        return new PortAddress(pos.immutable(), WHOLE);
    }

    public boolean isVoxel() {
        return voxel != WHOLE;
    }
}

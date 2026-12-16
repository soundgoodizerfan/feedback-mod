// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;

import org.jetbrains.annotations.Nullable;

/** Implemented by a block entity that owns {@link ThermalPort}s; looked up only through {@link ThermalPorts}. A {@link ThermalBody} is one for its own block. */
public interface ThermalHolder {

    /** The port at {@code voxel} ({@link PortAddress#WHOLE} for the block itself), or null if there is none there. */
    @Nullable
    ThermalPort thermalPort(int voxel);
}

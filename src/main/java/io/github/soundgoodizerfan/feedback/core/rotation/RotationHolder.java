// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.rotation;

import io.github.soundgoodizerfan.feedback.core.port.PortAddress;

import java.util.List;

import org.jetbrains.annotations.Nullable;

/**
 * Implemented by a block entity that owns {@link RotationPort}s: one for the block (an ordinary machine), or one per rotating
 * voxel (a micro cell). Looked up only through {@link RotationPorts}; nothing tests whether a block entity "is a rotation node".
 */
public interface RotationHolder {

    /** The port at {@code voxel} ({@link PortAddress#WHOLE} for the block itself), or null if there is none there. */
    @Nullable
    RotationPort rotationPort(int voxel);

    /** Every port this block entity owns. */
    List<RotationPort> rotationPorts();
}

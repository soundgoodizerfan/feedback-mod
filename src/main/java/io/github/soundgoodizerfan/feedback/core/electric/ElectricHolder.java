// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.electric;

import java.util.List;

/**
 * Implemented by a block entity that owns {@link ElectricPort}s: its own (an {@link ElectricNode}, or any machine that owns one directly),
 * the hidden ports of the adapter fittings mounted on it, or a micro cell's hosted machines'. Looked up only through {@link ElectricPorts}.
 */
public interface ElectricHolder {

    /** Every electric port this block entity answers for, a fitting's included. */
    List<ElectricPort> electricPorts();
}

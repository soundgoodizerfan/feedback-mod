// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.machine.vessel;

import net.minecraft.network.chat.Component;

/** What a held piece is doing in a thermal vessel this tick, in words and never a figure. */
public enum ProcessState {
    IDLE, MELTING, COOKING, CHARRING, HEATING, NEEDS_HEAT, TOO_HOT, TOO_FAST, NEEDS_COOLING, NEEDS_STIRRING;

    private static final ProcessState[] VALUES = values();

    public static ProcessState of(int ordinal) {
        return ordinal < 0 || ordinal >= VALUES.length ? IDLE : VALUES[ordinal];
    }

    public Component label() {
        return Component.translatable("feedback.process_state." + name().toLowerCase(java.util.Locale.ROOT));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Another mod's pot asking whether it boils: the temperature that reaches it answers, never which block is under it. */
public final class ForeignHeat {

    private ForeignHeat() {
    }

    /** Whether the heat reaching {@code pos} boils water. */
    public static boolean boils(Level level, BlockPos pos) {
        return HeatSource.at(level, pos).value() >= FTuning.POT_BOIL_TU.value();
    }

    /** Debug line for a hook's first use, so the log shows the mixin took. */
    public static void took(String hook) {
        if (SEEN.add(hook))
            Feedback.LOGGER.debug("thermal compat: {} reads Feedback heat", hook);
    }

    private static final java.util.Set<String> SEEN = java.util.concurrent.ConcurrentHashMap.newKeySet();
}

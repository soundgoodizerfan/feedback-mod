// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.HeatSource;
import io.github.soundgoodizerfan.feedback.core.unit.Mb;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.machine.bellows.Blown;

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

    /** Another mod's bellows blowing at {@code target}: whatever takes Feedback's air there gets it. */
    public static void blow(Level level, BlockPos target, Mb air, String hook) {
        if (!level.isClientSide && level.getBlockEntity(target) instanceof Blown blown) {
            took(hook);
            blown.addAir(air);
        }
    }

    /** Debug line for a hook's first use, so the log shows the mixin took. */
    public static void took(String hook) {
        if (SEEN.add(hook))
            Feedback.LOGGER.debug("thermal compat: {} is on Feedback heat", hook);
    }

    private static final java.util.Set<String> SEEN = java.util.concurrent.ConcurrentHashMap.newKeySet();
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import net.minecraft.world.entity.LivingEntity;

/** The Wager twist on a word that is worn or held and acts all the time; a blow's coin is tossed as it lands ({@link AttunementKinds}). */
public final class WagerKinds {

    private WagerKinds() {
    }

    /** Ticks a worn or held word keeps the side its coin fell on. [OPEN] until played */
    private static final long HOLD_TICKS = 200;

    /** Whether the coin of {@code holder}'s wagered {@code kind} lies in their favour now: one toss each few seconds, the same however often it is asked. */
    static boolean holds(LivingEntity holder, String kind) {
        return new java.util.SplittableRandom(holder.getUUID().getLeastSignificantBits() ^ kind.hashCode()
                ^ holder.level().getGameTime() / HOLD_TICKS * 0x9E3779B97F4A7C15L).nextBoolean();
    }
}

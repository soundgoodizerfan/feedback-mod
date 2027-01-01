// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts.Cast;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The opened casts of gun mounts, blades, springs, masks and thrusters, and the last of those that need no suit. {@link Casts#ALL} takes them in. */
final class FightCasts {

    private FightCasts() {
    }

    static final List<Cast> ALL = List.of();

    /** The casts a second press finishes, free and with no rearm, and whether that is what a press would do now. */
    static final Map<String, Predicate<ServerPlayer>> FINISH = Map.of();
}

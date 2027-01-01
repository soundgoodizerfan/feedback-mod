// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.cast.Casts.Cast;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The opened casts that get a fighter about. {@link Casts#ALL} takes them in. */
final class MoveCasts {

    private MoveCasts() {
    }

    static final List<Cast> ALL = List.of(
            new Cast("grind", 15, Grind::act, Grind.HOLD),
            new Cast("toboggan", 15, Toboggan::act, Toboggan.HOLD),
            new Cast("updraft", 15, Updraft::act, Updraft.HOLD),
            new Cast("kite", 10, Kite::act, Kite.HOLD),
            new Cast("pendulum", 20, Pendulum::act, Pendulum.HOLD),
            new Cast("zipline", 25, Zipline::act),
            new Cast("skim", 15, Skim::act, Skim.HOLD),
            new Cast("ice_line", 10, IceLine::act, IceLine.HOLD),
            new Cast("blast_jump", 25, BlastJump::act),
            new Cast("kickback", 15, Kickback::act),
            new Cast("pole_vault", 15, PoleVault::act),
            new Cast("cling", 10, Cling::act, Cling.HOLD),
            new Cast("pinball", 20, Pinball::act),
            new Cast("follow_the_blade", 20, FollowTheBlade::act),
            new Cast("burrow", 25, Burrow::act),
            new Cast("rotor", 20, Rotor::act, Rotor.HOLD));

    /** The casts a second press finishes, free and with no rearm, and whether that is what a press would do now. */
    static final Map<String, Predicate<ServerPlayer>> FINISH = Map.of();
}

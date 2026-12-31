// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;
import io.github.soundgoodizerfan.feedback.core.hazard.HazardTuning;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.suit.SuitServer;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What the casts a suit's lifting thrusters open have in common: whether they light, what stops one that is held, and how hot the exhaust is. */
final class Exhaust {

    /** Whatever burns in a thruster burns hot enough to sear. */
    static final Tu HEAT = HazardTuning.CONTACT_SEAR_TU;

    private Exhaust() {
    }

    /** Whether {@code p}'s thrusters would light for {@code cast}; says why not. */
    static boolean lights(ServerPlayer p, String cast) {
        String why = !SuitServer.live(p) ? "thrust_power" : !SuitServer.burns(p) ? "thrust_fuel" : null;
        return why == null || refuse(p, cast, why);
    }

    /** {@link #lights} for a cast that carries the fighter, which something else may be in the way of. */
    static boolean carries(ServerPlayer p, String cast) {
        return broken(p) ? refuse(p, cast, "thrust_broken") : lights(p, cast);
    }

    private static boolean refuse(ServerPlayer p, String cast, String why) {
        p.displayClientMessage(Component.translatable("message.feedback.cast_refused." + why, Component.translatable("skill.feedback.move." + cast)), true);
        return false;
    }

    /** Whether something other than the suit ends a held thrust. */
    static boolean broken(ServerPlayer p) {
        return !p.isAlive() || p.isSpectator() || p.isPassenger() || p.isInWater() || p.isInLava()
                || CombatState.of(p).phase() == CombatPhase.STAGGER;
    }
}

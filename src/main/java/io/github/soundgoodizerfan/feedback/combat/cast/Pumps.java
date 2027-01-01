// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.suit.PumpDrive;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What the casts of a heat pump share. */
final class Pumps {

    private Pumps() {
    }

    /** {@code p}'s heat pump under power to cast {@code cast} with; says why not. */
    @Nullable
    static PumpDrive drive(ServerPlayer p, String cast) {
        PumpDrive d = PumpDrive.of(p);
        if (d == null)
            p.displayClientMessage(Component.translatable("message.feedback.cast_refused.pump_power", Component.translatable("skill.feedback.move." + cast)), true);
        return d;
    }
}

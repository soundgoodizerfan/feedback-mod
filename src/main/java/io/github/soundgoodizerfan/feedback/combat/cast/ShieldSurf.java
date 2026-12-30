// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import net.minecraft.server.level.ServerPlayer;

/** Shield Surf, held: the fighter slides along riding their shield. */
final class ShieldSurf {

    private ShieldSurf() {
    }

    static final Casts.Hold HOLD = new Casts.Hold(0f, ShieldSurf::tick, ShieldSurf::letGo);

    static boolean act(ServerPlayer p) {
        return false;
    }

    private static boolean tick(ServerPlayer p) {
        return false;
    }

    private static void letGo(ServerPlayer p) {
    }
}

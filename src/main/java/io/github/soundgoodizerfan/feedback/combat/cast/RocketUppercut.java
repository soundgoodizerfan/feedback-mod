// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.cast;

import net.minecraft.server.level.ServerPlayer;

/** Rocket Uppercut, held: an Uppercut under thrust, which carries the fighter and the body struck up together. */
final class RocketUppercut {

    private RocketUppercut() {
    }

    static final Casts.Hold HOLD = new Casts.Hold(0f, RocketUppercut::tick, RocketUppercut::letGo);

    static boolean act(ServerPlayer p) {
        return false;
    }

    private static boolean tick(ServerPlayer p) {
        return false;
    }

    private static void letGo(ServerPlayer p) {
    }
}

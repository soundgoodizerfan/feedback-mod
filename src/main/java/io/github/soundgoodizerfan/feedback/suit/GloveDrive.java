// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import net.minecraft.server.level.ServerPlayer;

/** The powered glove driven past its rating: what a tick of it takes from the suit. */
public final class GloveDrive {

    /** The glove's place among the suit's pieces. */
    private static final int GLOVE = 4;

    private GloveDrive() {
    }

    /** One tick of {@code eu} of work and {@code tu} of heat; false when the suit is out or cut, or the glove is off. */
    public static boolean run(ServerPlayer p, float eu, float tu) {
        if (!SuitServer.live(p) || SuitMounts.glove(p).isEmpty() || !SuitServer.wind(p, eu, GLOVE))
            return false;
        SuitServer.warm(p, tu);
        return true;
    }
}

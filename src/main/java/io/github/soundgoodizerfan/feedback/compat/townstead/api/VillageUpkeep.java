// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

/** Villagers feeding fireboxes and ice boxes, and the order sheets a Feedback computer reads. */
final class VillageUpkeep {

    private VillageUpkeep() {
    }

    static void register() {
        StokeFirebox.register();
        IceStock.register();
        StokeRoom.register();
        OrderReading.register();
    }
}

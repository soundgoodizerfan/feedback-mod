// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Villagers at Feedback's vessels, campfires, skillet and stockpot: the adapters that are the hands, the fuel lines, and the smelting rows. The
 * workstation and career files under {@code data/townstead/} say who works where.
 */
final class FireStations {

    private FireStations() {
    }

    static void register() {
        VesselStationAdapter.register();
        CampfireStationAdapter.register();
        SkilletStationAdapter.register();
        StockpotStationAdapter.register();
        VesselRows.register();
        VesselFuel.register();
        // Townstead sets up its furnace fuel line in its own common setup; wrap it once the server is starting, after that has run.
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> VesselFuel.wrapFurnaceLine());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.neoforged.bus.api.IEventBus;

/**
 * Everything that names Townstead's or MCA's classes starts here: compiled against local copies of their jars ({@code libs/townstead.jar},
 * {@code libs/mca.jar}), left out of a build without them, called by reflection from {@code TownsteadCompat}.
 */
public final class TownsteadApi {

    private TownsteadApi() {
    }

    public static void init(IEventBus modBus) {
        FireStations.register();
        BenchStations.register();
        VillageUpkeep.register();
        Feedback.LOGGER.info("townstead compat: api linked");
    }
}

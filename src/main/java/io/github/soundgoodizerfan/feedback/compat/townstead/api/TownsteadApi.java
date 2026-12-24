// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import com.aetherianartificer.townstead.hunger.VillagerConsumptionManager;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.mca.GuardGuns;
import net.conczin.mca.entity.VillagerEntityMCA;

import net.neoforged.bus.api.IEventBus;

/**
 * Everything that names Townstead's or MCA's classes starts here: compiled against local copies of their jars ({@code libs/townstead.jar},
 * {@code libs/mca.jar}), left out of a build without them, called by reflection from {@code TownsteadCompat}.
 */
public final class TownsteadApi {

    private TownsteadApi() {
    }

    public static void init(IEventBus modBus) {
        GuardGuns.freeHand = v -> {
            if (v instanceof VillagerEntityMCA m)
                VillagerConsumptionManager.finishRecreationalDrink(m);
        };
        FireStations.register();
        BenchStations.register();
        VillageUpkeep.register();
        Feedback.LOGGER.info("townstead compat: api linked");
    }
}

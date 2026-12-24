// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead.api;

import java.util.Set;

import com.aetherianartificer.townstead.hunger.VillagerConsumptionManager;
import com.aetherianartificer.townstead.profession.career.PlayerWorkEvents;
import com.aetherianartificer.townstead.profession.career.PlayerWorkHooks;
import com.aetherianartificer.townstead.profession.def.WorkTaskTypes;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandBlockEntity;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.mca.GuardGuns;
import io.github.soundgoodizerfan.feedback.compat.townstead.TownsteadCompat;
import io.github.soundgoodizerfan.feedback.process.CookCredit;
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
        CookCredit.listener = (cook, food, amount, method) -> {
            PlayerWorkHooks.onCookingCompleted(cook, food, amount, method);
            TownsteadCompat.applied("players earn Cook experience");
        };
        BrewingStandBlockEntity.brewed = (brewer, bottle, bottles) -> {
            PlayerWorkEvents.creditStation(brewer, Set.of(WorkTaskTypes.BREW_POTION), Feedback.id("brewing_stand"), bottle, PlayerWorkEvents.XP_STATION * bottles);
            TownsteadCompat.applied("players earn Cleric experience");
        };
        FireStations.register();
        BenchStations.register();
        VillageUpkeep.register();
        Feedback.LOGGER.info("townstead compat: api linked");
    }
}

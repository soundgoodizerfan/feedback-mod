// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Rowelled spurs snag the rungs: the wearer climbs slower. A player's climbing is their own client's, so it is done here. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class RowelClient {

    /** [OPEN] stand-in: the share of climbing speed kept. */
    private static final double CLIMB = 0.7;

    private RowelClient() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.onClimbable() && player.getDeltaMovement().y > 0
                && ModularTraits.worn(player).stream().anyMatch(w -> w.id().equals("rowel")))
            player.setDeltaMovement(player.getDeltaMovement().multiply(1, CLIMB, 1));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.EmplacementPayloads;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** While a gun of this player's stands, attack and use fire it and do nothing else. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class EmplacementClient {

    private static boolean standing, held;

    private EmplacementClient() {
    }

    public static void standing(boolean on) {
        standing = on;
        held = false;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!standing)
            return;
        Minecraft mc = Minecraft.getInstance();
        boolean now = mc.player != null && mc.screen == null && (mc.options.keyAttack.isDown() || mc.options.keyUse.isDown());
        if (now != held && mc.player != null)
            PacketDistributor.sendToServer(new EmplacementPayloads.Pull(now));
        held = now;
    }

    @SubscribeEvent
    public static void onInput(InputEvent.InteractionKeyMappingTriggered event) {
        if (standing && (event.isAttack() || event.isUseItem())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        standing(false);
    }
}

// Copyright (C) 2026 soundgoodizerfan/feedback
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.suit;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** The suit's key: tap the screen key for the diagnostic, where the switches are toggled (casts are on the cast keys). */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class SuitKeys {

    public static final KeyMapping SCREEN = new KeyMapping("key.feedback.suit_screen", InputConstants.KEY_J, "key.categories.feedback");

    private SuitKeys() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            SuitClient.clear();
            return;
        }
        boolean worn = SuitClient.worn();
        while (SCREEN.consumeClick())
            if (worn && mc.screen == null)
                mc.setScreen(new SuitScreen());
    }
}

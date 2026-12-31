// Copyright (C) 2026 soundgoodizerfan/feedback
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.suit;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.net.SuitPayload;
import io.github.soundgoodizerfan.feedback.suit.Ability;
import io.github.soundgoodizerfan.feedback.suit.Wrist;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** The suit's key: tap the screen key for the diagnostic, where the switches are toggled (casts are on the cast keys), or with no suit for the exo bracer's wrist screen; jump and the movement keys fly the pack. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class SuitKeys {

    public static final KeyMapping SCREEN = new KeyMapping("key.feedback.suit_screen", InputConstants.KEY_J, "key.categories.feedback");

    /** The jump and movement bits last sent ({@link SuitPayload#FLY}). */
    private static int sentFly;

    private SuitKeys() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            SuitClient.clear();
            WristClient.clear();
            Breadcrumbs.clear();
            sentFly = 0; // a new login starts the server's run with no jet held
            return;
        }
        boolean worn = SuitClient.worn();
        // jump and the movement keys, sent only when they change and only to a suit with a pack switch: the server decides if anything burns
        var in = mc.player.input;
        int fly = worn && SuitClient.can(Ability.PACK) && in != null
                ? (in.jumping ? 1 : 0) | (in.up ? 2 : 0) | (in.down ? 4 : 0) | (in.left ? 8 : 0) | (in.right ? 16 : 0) : 0;
        if (fly != sentFly) {
            // debug (pack flight): each press and release of jump as the server hears it
            if ((fly & 1) != (sentFly & 1))
                Feedback.LOGGER.info("Suit pack: jump {} (keys {}, on ground {})", (fly & 1) != 0 ? "held" : "let go", fly, mc.player.onGround());
            sentFly = fly;
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new SuitPayload(SuitPayload.FLY, fly));
        }
        while (SCREEN.consumeClick())
            if (mc.screen == null) {
                if (worn)
                    mc.setScreen(new SuitScreen());
                else if (!Wrist.worn(mc.player).isEmpty())
                    mc.setScreen(new WristScreen());
            }
    }
}

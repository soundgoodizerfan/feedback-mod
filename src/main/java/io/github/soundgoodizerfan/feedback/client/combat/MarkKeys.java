// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.hud.MarkHud;
import io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The picker keys of Mark and fire while a volley is laid: left and right move the sights between creatures (so does the wheel),
 * up and down move them up and down the body, attack queues a shot and use queues a sure one (Dead to rights). They are sent to the server, which decides.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class MarkKeys {

    public static final KeyMapping LEFT = new KeyMapping("key.feedback.mark_left", InputConstants.KEY_LEFT, "key.categories.feedback");
    public static final KeyMapping RIGHT = new KeyMapping("key.feedback.mark_right", InputConstants.KEY_RIGHT, "key.categories.feedback");
    public static final KeyMapping UP = new KeyMapping("key.feedback.mark_up", InputConstants.KEY_UP, "key.categories.feedback");
    public static final KeyMapping DOWN = new KeyMapping("key.feedback.mark_down", InputConstants.KEY_DOWN, "key.categories.feedback");

    private MarkKeys() {
    }

    private static void send(int action) {
        PacketDistributor.sendToServer(new CastPayloads.MarkInput(action));
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        KeyMapping[] keys = {LEFT, RIGHT, UP, DOWN};
        for (int i = 0; i < keys.length; i++)
            while (keys[i].consumeClick())
                if (MarkHud.active() && Minecraft.getInstance().screen == null)
                    send(i);
    }

    /** Attack queues a shot instead of swinging while the picker is up. */
    /** Ahead of the gun's own handler, which cancels these presses. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!MarkHud.active() || !event.isAttack() && !event.isUseItem())
            return;
        event.setCanceled(true);
        event.setSwingHand(false);
        send(event.isAttack() ? 4 : 5);
    }

    @SubscribeEvent
    static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (!MarkHud.active() || Minecraft.getInstance().screen != null)
            return;
        event.setCanceled(true);
        send(event.getScrollDeltaY() > 0 ? 0 : 1);
    }
}

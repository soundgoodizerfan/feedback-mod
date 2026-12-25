// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;
import io.github.soundgoodizerfan.feedback.net.FeastRollPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Rolling a placed flatbread: use held on it with an empty hand while the view sweeps across, either way. The press is kept from the game
 * until it is known what it was: a sweep rolls the bread or opens it ({@link FeastRollPayload}), and a release with the view still on it is the
 * plain click, which picks it up. Only the player's own view is measured, so the sweep may run off the edge of the dish.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class FeastSweep {

    /** How far the view turns from where the press began, in degrees: about the width of a dish at arm's length. */
    private static final float SWEEP = 20f;
    /** Turned further than this, a release is a sweep given up and not a click. */
    private static final float TAP = 5f;

    private static BlockPos at;
    private static Vec3 from;
    private static boolean halfway, done;

    private FeastSweep() {
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!event.isUseItem() || player == null)
            return;
        if (at == null) {
            if (player.isSpectator() || player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty() || !(mc.hitResult instanceof BlockHitResult hit)
                    || !(player.level().getBlockEntity(hit.getBlockPos()) instanceof FeastBlockEntity feast) || !feast.rolls())
                return;
            at = hit.getBlockPos().immutable();
            from = player.getViewVector(1f);
            halfway = done = false;
        }
        // The game repeats a held use every few ticks: all of them belong to the sweep until the key is let go.
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (at == null)
            return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || !player.getMainHandItem().isEmpty()) {
            at = null;
            return;
        }
        double turned = Math.toDegrees(Math.acos(Math.clamp(from.dot(player.getViewVector(1f)), -1.0, 1.0)));
        if (!mc.options.keyUse.isDown()) {
            BlockPos dish = at;
            at = null;
            Feedback.LOGGER.debug("flatbread press at {} let go: turned {} degrees, rolled {}", dish, turned, done);
            if (!done && turned <= TAP && mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(dish)
                    && mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit).shouldSwing())
                player.swing(InteractionHand.MAIN_HAND);
            return;
        }
        if (done)
            return;
        if (!halfway && turned >= SWEEP / 2) {
            halfway = true;
            player.playSound(SoundEvents.WOOL_HIT, 0.5f, 1.2f);
        }
        if (turned >= SWEEP) {
            done = true;
            player.swing(InteractionHand.MAIN_HAND);
            PacketDistributor.sendToServer(new FeastRollPayload(at));
        }
    }
}

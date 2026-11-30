// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import java.util.HashMap;
import java.util.Map;

import org.joml.Quaternionf;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.kick.KickTumblePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/**
 * Bodies a hard kick has launched, drawn turning over their own middle until they come down, then finishing the turn
 * upright. Drawing only: the hitbox, the aim and the camera never turn.
 *
 * <p>The living renderer posts {@code RenderLivingEvent.Pre} with the pose at the body's feet, along the world's axes,
 * before it turns the body to its facing; the turn is pushed there and popped before the name tag, which is drawn
 * inside the same call.
 *
 * <p>A launched body spinning in flight follows One Kick (LostPatrol, MIT, the spin of its kicked bodies); no code is
 * copied. Rejected: spinning every kicked body, changing the body's real rotation.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class KickTumble {

    private static final class Spin {
        final float dx, dz, rate;
        float angle, was;
        int age;
        /** The whole turn the body is finishing, or 0 while it still spins freely. */
        float upright;

        Spin(float dx, float dz, float rate) {
            this.dx = dx;
            this.dz = dz;
            this.rate = rate;
        }

        void settle() {
            if (upright == 0)
                upright = Math.max(1, Mth.ceil(angle / 360f)) * 360f;
        }
    }

    private static final Map<Integer, Spin> SPINS = new HashMap<>();
    /** The body whose turn is on the pose stack now, or -1. */
    private static int pushed = -1;

    private KickTumble() {
    }

    public static void accept(KickTumblePayload payload) {
        Feedback.LOGGER.info("[kick] tumble entity={} rate={}", payload.entity(), payload.rate());
        if (payload.rate() > 0)
            SPINS.put(payload.entity(), new Spin(payload.dx(), payload.dz(), payload.rate()));
        else if (SPINS.get(payload.entity()) instanceof Spin spin)
            spin.settle();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            SPINS.clear();
            return;
        }
        if (Minecraft.getInstance().isPaused())
            return;
        SPINS.entrySet().removeIf(entry -> {
            Entity body = level.getEntity(entry.getKey());
            if (body == null || body.isRemoved())
                return true;
            Spin s = entry.getValue();
            s.was = s.angle;
            // The ground news of a body just launched is stale for a few ticks.
            if (++s.age > CombatPoseTuning.TUMBLE_GRACE_TICKS && (body.onGround() || body.isInWater() || body.isPassenger()
                    || s.age > CombatPoseTuning.TUMBLE_MAX_TICKS))
                s.settle();
            if (s.upright == 0)
                s.angle += s.rate;
            else if (s.angle < s.upright)
                s.angle = Math.min(s.upright, s.angle + Math.max(s.rate, CombatPoseTuning.TUMBLE_SETTLE_DEG));
            else
                return true;
            return false;
        });
    }

    /** Last, so a listener that cancels the drawing has done so before anything is pushed. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        Spin s = SPINS.get(event.getEntity().getId());
        if (s == null)
            return;
        float angle = Mth.lerp(event.getPartialTick(), s.was, s.angle);
        float middle = event.getEntity().getBbHeight() / 2;
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, middle, 0);
        // About the level axis across the flight, the head going over the way the body travels.
        pose.mulPose(new Quaternionf().rotationAxis(angle * Mth.DEG_TO_RAD, s.dz, 0, -s.dx));
        pose.translate(0, -middle, 0);
        pushed = event.getEntity().getId();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onNameTag(RenderNameTagEvent event) {
        pop(event.getEntity().getId(), event.getPoseStack());
    }

    @SubscribeEvent
    public static void onRendered(RenderLivingEvent.Post<?, ?> event) {
        pop(event.getEntity().getId(), event.getPoseStack());
    }

    private static void pop(int entity, com.mojang.blaze3d.vertex.PoseStack pose) {
        if (pushed != entity)
            return;
        pose.popPose();
        pushed = -1;
    }
}

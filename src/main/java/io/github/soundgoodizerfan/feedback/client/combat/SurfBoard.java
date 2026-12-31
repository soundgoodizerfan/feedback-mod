// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.ShieldSurf;
import io.github.soundgoodizerfan.feedback.combat.cast.Surfing;
import io.github.soundgoodizerfan.feedback.registry.FCombat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** A surfed shield as it looks: flat under the feet, face down, the body stood on it, and gone from the hand. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class SurfBoard {

    /** A texel of the shield model, blocks. */
    private static final float TEXEL = 1f / 16f;
    /** The plate's top over the ground, which the body is lifted by: the rim's texel and the board's. */
    private static final float LIFT = 2 * TEXEL;

    /** The held copy of the shield surfed by the body drawn now. Render thread only. */
    private static ItemStack ridden;

    private SurfBoard() {
    }

    private static boolean surfing(LivingEntity e) {
        return e instanceof Player && !e.isInvisible() && e.getData(FCombat.SURF) != 0;
    }

    /** Whether the shield renderer must skip this draw: the copy in the hand of a body standing on it. */
    public static boolean hides(ItemStack stack, ItemDisplayContext context) {
        return stack == ridden && (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
    }

    @SubscribeEvent
    public static void onLiving(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        ridden = surfing(e) ? e.getItemInHand(Surfing.hand(e.getData(FCombat.SURF))) : null;
        if (ridden != null)
            event.getPoseStack().translate(0f, LIFT, 0f);
    }

    @SubscribeEvent
    public static void onLivingDone(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        ridden = null;
        if (!surfing(e))
            return;
        PoseStack pose = event.getPoseStack();
        pose.translate(0f, -LIFT, 0f);
        ItemStack shield = e.getItemInHand(Surfing.hand(e.getData(FCombat.SURF)));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(event.getPartialTick(), e.yBodyRotO, e.yBodyRot)));
        if (e.getData(FCombat.PLOW)) { // the nose is up
            pose.translate(0f, 3 * TEXEL, 0f);
            pose.mulPose(Axis.XP.rotationDegrees(-22f));
        }
        // the model's rim reaches three texels toward its face: laid face down, raised by that it rests on the ground
        pose.translate(0f, 3 * TEXEL, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(90f));
        pose.translate(0.5f, 0.5f, 0.5f); // the item renderer draws from a corner
        Minecraft.getInstance().getItemRenderer().renderStatic(e, shield, ItemDisplayContext.NONE, false, pose, event.getMultiBufferSource(),
                e.level(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, e.getId());
        pose.popPose();
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player != null && ShieldSurf.holds(player, event.getHand()))
            event.setCanceled(true);
    }
}

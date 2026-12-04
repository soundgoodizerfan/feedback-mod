// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.skill.Features;
import io.github.soundgoodizerfan.feedback.registry.FCombat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * A staff guard as it looks: both arms out, and the staff itself turning end over end in a disc before the body, in third person
 * and first. The held copy is not drawn while it spins ({@link #hides}).
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class StaffSpin {

    /** Degrees a tick, so a full turn takes about seven ticks. */
    private static final float SPEED = 52f;
    /** The shaft's middle below the item model's own origin, blocks ({@code StaffRenderer}: pixel 1 of 16, less the half block). */
    private static final float MIDDLE_DOWN = 7f / 16f;

    /** The stack being spun by the entity drawn now, which its hand must not also draw. Render thread only. */
    private static ItemStack spinning;

    private StaffSpin() {
    }

    private static boolean guarding(LivingEntity e) {
        return e.getData(FCombat.STAFF_GUARD) && Features.staff(e.getMainHandItem());
    }

    /** Whether the staff renderer must skip this draw. */
    public static boolean hides(ItemStack stack, ItemDisplayContext context) {
        return stack == spinning && (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
    }

    @SubscribeEvent
    public static void onLiving(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        spinning = guarding(e) ? e.getMainHandItem() : null;
        if (spinning != null && event.getRenderer().getModel() instanceof HumanoidModel<?> model) {
            model.rightArmPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
            model.leftArmPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }
    }

    @SubscribeEvent
    public static void onLivingDone(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        spinning = null;
        if (!guarding(e))
            return;
        float partial = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
        pose.translate(0f, e.getBbHeight() * 0.62f, 0.65f);
        draw(e, pose, event.getMultiBufferSource(), event.getPackedLight(), partial, 1f);
        pose.popPose();
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || !guarding(player))
            return;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND)
            return;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0f, -0.3f, -1.1f);
        draw(player, pose, event.getMultiBufferSource(), event.getPackedLight(), event.getPartialTick(), 0.75f);
        pose.popPose();
    }

    /** No blow while the staff turns; the swing is not even started. */
    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (player != null && event.isAttack() && guarding(player)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    private static void draw(LivingEntity e, PoseStack pose, MultiBufferSource buffers, int light, float partial, float scale) {
        float turn = (e.tickCount + partial) * SPEED % 360f;
        pose.mulPose(Axis.ZP.rotationDegrees(turn));
        pose.scale(scale, scale, scale);
        pose.translate(0f, MIDDLE_DOWN, 0f);
        Minecraft.getInstance().getItemRenderer().renderStatic(e, e.getMainHandItem(), ItemDisplayContext.NONE, false, pose, buffers,
                e.level(), light, OverlayTexture.NO_OVERLAY, e.getId());
    }
}

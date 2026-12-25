// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.vehicle.ThrusterBlock;
import io.github.soundgoodizerfan.feedback.vehicle.ThrusterBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * A gimbal nozzle's moving half: the bell's nozzle model turned about the chamber's foot by the two angles the server last told us. The chamber
 * is the block's own model; every other nozzle is part of its block model and is not drawn here.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ThrusterRenderer implements BlockEntityRenderer<ThrusterBlockEntity> {

    private static final ModelResourceLocation NOZZLE = MovingParts.part("thruster_gimbal_nozzle");

    /** The chamber's foot, in sixteenths of the model drawn thrusting up: where the nozzle hangs from. */
    private static final float PIVOT_Y = 6f;

    public ThrusterRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        event.register(NOZZLE);
    }

    @Override
    public void render(ThrusterBlockEntity thruster, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (thruster.getBlockState().getValue(ThrusterBlock.NOZZLE) != ThrusterBlock.Nozzle.GIMBAL)
            return;
        int[] turn = ThrusterBlock.turnDegrees(thruster.getBlockState().getValue(ThrusterBlock.FACING));
        pose.pushPose();
        // The blockstate's turn (x, then y), then the gimbal about the foot: pitch about x, yaw about z, in the up-drawn model's frame.
        pose.translate(0.5f, 0.5f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-turn[1]));
        pose.mulPose(Axis.XP.rotationDegrees(-turn[0]));
        pose.translate(-0.5f, -0.5f, -0.5f);
        pose.translate(0.5f, PIVOT_Y / 16f, 0.5f);
        pose.mulPose(Axis.XP.rotationDegrees(thruster.gimbalPitch()));
        pose.mulPose(Axis.ZP.rotationDegrees(thruster.gimbalYaw()));
        pose.translate(-0.5f, -PIVOT_Y / 16f, -0.5f);
        MovingParts.draw(pose, buffers, NOZZLE, light, overlay);
        pose.popPose();
    }
}

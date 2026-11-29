// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.machine.bellows.HandBellowsBlock;
import io.github.soundgoodizerfan.feedback.machine.bellows.HandBellowsBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/** The hand bellows' top board, handle and leather pleats, swinging about the hinge by the nozzle as the bag empties and refills. */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class HandBellowsRenderer implements BlockEntityRenderer<HandBellowsBlockEntity> {

    private static final ModelResourceLocation TOP = MovingParts.part("hand_bellows_top"),
            WIDE = MovingParts.part("hand_bellows_pleat_wide"),
            NARROW = MovingParts.part("hand_bellows_pleat_narrow");

    /** The hinge, in sixteenths, of the model facing north. */
    private static final float HINGE_Y = 3f, HINGE_Z = 13f;

    /** Degrees between the boards, shut and open. */
    private static final float SHUT = 3f, OPEN = 26f;

    private static final int PLEATS = 5;

    public HandBellowsRenderer(BlockEntityRendererProvider.Context context) {
    }

    @SubscribeEvent
    public static void register(ModelEvent.RegisterAdditional event) {
        for (ModelResourceLocation id : new ModelResourceLocation[]{TOP, WIDE, NARROW})
            event.register(id);
    }

    @Override
    public void render(HandBellowsBlockEntity bellows, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float angle = SHUT + (OPEN - SHUT) * bellows.openness(partialTick);

        pose.pushPose();
        MovingParts.face(pose, bellows.getBlockState().getValue(HandBellowsBlock.FACING));
        for (int i = 1; i <= PLEATS; i++)
            swung(pose, buffers, i % 2 == 0 ? NARROW : WIDE, angle * i / PLEATS, light, overlay);
        swung(pose, buffers, TOP, angle, light, overlay);
        pose.popPose();
    }

    private static void swung(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation id, float degrees, int light, int overlay) {
        pose.pushPose();
        pose.translate(0f, HINGE_Y / 16f, HINGE_Z / 16f);
        pose.mulPose(Axis.XP.rotationDegrees(degrees));
        pose.translate(0f, -HINGE_Y / 16f, -HINGE_Z / 16f);
        MovingParts.draw(pose, buffers, id, light, overlay);
        pose.popPose();
    }
}

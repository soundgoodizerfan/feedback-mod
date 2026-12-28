// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.client.item.CurioRenderers;
import io.github.soundgoodizerfan.feedback.modular.part.PlacedPackBlock;
import io.github.soundgoodizerfan.feedback.modular.part.PlacedPackBlockEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** A pack on the ground: the worn pack's own cubes and colours, stood upright with the pocket to the front. */
public class PlacedPackRenderer implements BlockEntityRenderer<PlacedPackBlockEntity> {

    public PlacedPackRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(PlacedPackBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (be.pack().isEmpty())
            return;
        pose.pushPose();
        pose.translate(0.5f, 0f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(PlacedPackBlock.FACING).toYRot()));
        // Body models hang head down: turn them over, as an entity renderer does.
        pose.scale(-1f, -1f, 1f);
        CurioRenderers.packOnGround(be.pack(), pose, buffer, light);
        pose.popPose();
    }
}

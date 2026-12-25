// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlock;
import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws a placed dish: its item laid flat, smaller as helpings are eaten. */
public class FeastRenderer implements BlockEntityRenderer<FeastBlockEntity> {

    public FeastRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FeastBlockEntity feast, float partial, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (feast.dish().isEmpty() || feast.getLevel() == null)
            return;
        float size = 0.6f * feast.share() + 0.4f;
        pose.pushPose();
        pose.translate(0.5, 0.05, 0.5);
        // The top of the picture points away from the front, so whoever set it down sees it upright.
        pose.mulPose(com.mojang.math.Axis.YN.rotationDegrees(feast.getBlockState().getValue(FeastBlock.FACING).getOpposite().toYRot()));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
        pose.scale(size, size, size);
        Minecraft.getInstance().getItemRenderer().renderStatic(feast.dish(), ItemDisplayContext.FIXED, light, overlay, pose, buffer,
                feast.getLevel(), (int) feast.getBlockPos().asLong());
        pose.popPose();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.machine.feast.FeastBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws the dish lying on its plate, smaller as helpings are eaten (a stand-in: the dish item laid flat). */
public class FeastRenderer implements BlockEntityRenderer<FeastBlockEntity> {

    public FeastRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(FeastBlockEntity feast, float partial, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        if (feast.dish().isEmpty() || feast.getLevel() == null)
            return;
        float share = Math.max(0.25f, feast.left() / (float) FeastBlockEntity.BITES);
        pose.pushPose();
        pose.translate(0.5, 0.28, 0.5);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
        pose.scale(0.9f * share + 0.2f, 0.9f * share + 0.2f, 0.9f * share + 0.2f);
        Minecraft.getInstance().getItemRenderer().renderStatic(feast.dish(), ItemDisplayContext.FIXED, light, overlay, pose, buffer,
                feast.getLevel(), (int) feast.getBlockPos().asLong());
        pose.popPose();
    }
}

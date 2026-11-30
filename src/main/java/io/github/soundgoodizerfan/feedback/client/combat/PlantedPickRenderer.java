// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.combat.tether.PitonBlock;
import io.github.soundgoodizerfan.feedback.combat.tether.PlantedPickBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;

/** The planted tool itself, its head to the wall and haft standing out, and the line tied to it. */
public class PlantedPickRenderer extends LineRenderer<PlantedPickBlockEntity> {

    public PlantedPickRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PlantedPickBlockEntity host, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super.render(host, partial, pose, buffers, light, overlay);
        if (host.tool().isEmpty())
            return;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // Facing is out from the wall; the sprite's haft runs corner to corner, so it is turned to lie along it, head inward.
        pose.mulPose(Axis.YP.rotationDegrees(-host.getBlockState().getValue(PitonBlock.FACING).toYRot()));
        pose.mulPose(Axis.YP.rotationDegrees(90f));
        pose.mulPose(Axis.ZP.rotationDegrees(135f));
        Minecraft.getInstance().getItemRenderer().renderStatic(host.tool(), ItemDisplayContext.FIXED, light, overlay, pose, buffers,
                host.getLevel(), 0);
        pose.popPose();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** What the renderers of a still block with moving element models share: a part's model id, drawing it, and the blockstate's turn. */
final class MovingParts {

    private MovingParts() {
    }

    static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(Feedback.id("block/" + name));
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation id, int light, int overlay) {
        draw(pose, buffers, id, 0xFFFFFF, light, overlay);
    }

    /** As above, colouring the faces the model gives a tint index with {@code rgb}. */
    static void draw(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation id, int rgb, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(id);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(RenderTypeHelper.getEntityRenderType(RenderType.solid(), false)),
                null, model, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, light, overlay,
                ModelData.EMPTY, RenderType.solid());
    }

    /** Turns a model drawn facing north the way the blockstate turns it: {@code y} for the four sides, {@code x} 270 up and 90 down. */
    static void face(PoseStack pose, Direction facing) {
        pose.translate(0.5f, 0.5f, 0.5f);
        switch (facing) {
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(90));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(-90));
            default -> pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        }
        pose.translate(-0.5f, -0.5f, -0.5f);
    }
}

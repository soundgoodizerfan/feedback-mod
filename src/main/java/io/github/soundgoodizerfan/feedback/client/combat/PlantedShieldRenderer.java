// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.soundgoodizerfan.feedback.entity.PlantedShield;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** The planted shield: the item itself, stood upright at the size of its cover, facing the way it was planted. */
public class PlantedShieldRenderer extends EntityRenderer<PlantedShield> {

    public PlantedShieldRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PlantedShield entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, 0.7, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        pose.scale(1.4f, 1.4f, 1.4f);
        Minecraft.getInstance().getItemRenderer().renderStatic(entity.shield(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, entity.level(), 0);
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(PlantedShield entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}

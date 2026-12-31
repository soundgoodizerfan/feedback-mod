// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.combat.cast.Discus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** A shield in flight: the item itself, lying flat and spinning about its middle. */
public class DiscusRenderer extends EntityRenderer<Discus> {

    /** Degrees a tick. */
    private static final float SPIN = 40f;

    /** Ticks after the throw that its thrower does not see it. */
    private static final int UNSEEN = 3;

    public DiscusRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(Discus entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        // it leaves from the eye: not drawn while it would fill the thrower's view
        if (entity.tickCount < UNSEEN && entityRenderDispatcher.camera.getEntity() == entity.getOwner())
            return;
        pose.pushPose();
        pose.translate(0f, -0.1f, 0f);
        pose.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partial) * SPIN));
        pose.mulPose(Axis.XP.rotationDegrees(-90f)); // face up, the grip under it
        pose.translate(0.5f, 0.5f, 0.5f); // the item renderer draws from a corner
        Minecraft.getInstance().getItemRenderer().renderStatic(entity.stack(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(Discus entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}

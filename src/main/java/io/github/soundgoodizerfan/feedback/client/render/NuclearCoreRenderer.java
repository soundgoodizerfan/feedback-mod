// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.magic.NuclearCore;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/** A thrown fission orb or a planted core: a small spinning block of uranium glass, a core swelling as its fuse runs. Ground it taints is not drawn. */
public class NuclearCoreRenderer extends EntityRenderer<NuclearCore> {

    private static final ResourceLocation BLOCK = Feedback.id("uranium_glass_block");

    public NuclearCoreRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(NuclearCore core, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        NuclearCore.Kind kind = core.kind();
        if (kind != NuclearCore.Kind.ORB && kind != NuclearCore.Kind.CORE)
            return;
        float age = core.tickCount + partialTick;
        float size = kind == NuclearCore.Kind.ORB ? 0.35f : 0.35f + 0.6f * Math.min(1f, age / 60f);
        Block block = BuiltInRegistries.BLOCK.get(BLOCK);
        pose.pushPose();
        pose.translate(0, 0.2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(age * 12));
        pose.scale(size, size, size);
        pose.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(core, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(NuclearCore core) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}

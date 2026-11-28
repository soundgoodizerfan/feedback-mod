// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soundgoodizerfan.feedback.core.thermal.Incandescence;
import io.github.soundgoodizerfan.feedback.machine.smeltery.SmelteryControllerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/**
 * The melt in a smeltery's pit: one surface across the whole interior at the height the tank is filled to, in the fluid's own look,
 * warmed toward the glow band the server set. The box and the fill are read off the entity; the client decides nothing.
 */
public class SmelteryRenderer implements BlockEntityRenderer<SmelteryControllerBlockEntity> {

    public SmelteryRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AABB getRenderBoundingBox(SmelteryControllerBlockEntity smeltery) {
        if (!smeltery.isFormed())
            return new AABB(smeltery.getBlockPos());
        var lo = smeltery.boxMin();
        var hi = smeltery.boxMax();
        return new AABB(lo.getX(), lo.getY(), lo.getZ(), hi.getX() + 1, hi.getY() + 1, hi.getZ() + 1).minmax(new AABB(smeltery.getBlockPos()));
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(SmelteryControllerBlockEntity smeltery, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var fluid = smeltery.getTank().getFluid();
        if (!smeltery.isFormed() || fluid.isEmpty())
            return;
        var pos = smeltery.getBlockPos();
        var lo = smeltery.boxMin();
        var hi = smeltery.boxMax();
        float height = hi.getY() - lo.getY() + 1;
        float top = lo.getY() - pos.getY() + height * Mth.clamp(smeltery.fill(), 0.03f, 1f);
        var state = smeltery.getBlockState();
        float glow = state.hasProperty(Incandescence.GLOW) ? state.getValue(Incandescence.GLOW) : 0;
        IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid.getFluid());
        int rgb = ext.getTintColor(fluid) & 0xFFFFFF;
        if (glow >= 1.5f)
            rgb = SkilletRenderer.lerp(rgb, packed(GlowColours.rgb(GlowColours.along(glow))), 0.5f);
        var sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(ext.getStillTexture(fluid));
        SkilletRenderer.quad(buffers.getBuffer(RenderType.translucent()), pose.last().pose(), sprite,
                lo.getX() - pos.getX(), lo.getZ() - pos.getZ(), hi.getX() + 1 - pos.getX(), hi.getZ() + 1 - pos.getZ(), top, rgb, 0.95f,
                LightTexture.FULL_BRIGHT);
    }

    private static int packed(float[] rgb) {
        return (int) (rgb[0] * 255f) << 16 | (int) (rgb[1] * 255f) << 8 | (int) (rgb[2] * 255f);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.client.render.FittingRenderer;
import io.github.soundgoodizerfan.feedback.fitting.adapter.AdaptedBlockEntity;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws a machine's adapter fittings after its own renderer, in the same pose. Any machine on a shaft can carry one and each has its own
 * renderer, so the fittings are drawn at the one place every renderer is called from; a type with no renderer of its own is registered
 * with {@code FittingRenderer} so this is reached for it too.
 */
@Mixin(BlockEntityRenderDispatcher.class)
public class AdapterRenderMixin {

    @Inject(method = "setupAndRender", at = @At("TAIL"))
    private static <T extends BlockEntity> void feedback$adapters(BlockEntityRenderer<T> renderer, T holder, float partialTick, PoseStack pose,
            MultiBufferSource buffers, CallbackInfo info) {
        if (holder instanceof AdaptedBlockEntity host && !host.adapters().isEmpty() && host.getLevel() != null)
            FittingRenderer.drawAdapters(host, pose, buffers, LevelRenderer.getLightColor(host.getLevel(), host.getBlockPos().above()),
                    OverlayTexture.NO_OVERLAY);
    }
}

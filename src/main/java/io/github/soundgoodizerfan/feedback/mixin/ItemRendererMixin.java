// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;

import io.github.soundgoodizerfan.feedback.client.render.AttunedGlint;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunedTint;
import io.github.soundgoodizerfan.feedback.modular.item.HostLook;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Tints the glint of an attuned stack ({@link AttunedTint}). The foil buffers are static and never see the stack, so the stack's colour is
 * held in {@link AttunedGlint#tint} for the length of its {@code render}, restored after it (a custom renderer may draw another stack inside).
 */
@Mixin(ItemRenderer.class)
public class ItemRendererMixin {

    @WrapMethod(method = "render")
    private void feedback$tint(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay, BakedModel model, Operation<Void> original) {
        // A converted piece that keeps another mod's look is drawn as that mod's item, model and tint alike.
        ItemStack look = HostLook.of(stack);
        BakedModel drawn = look.isEmpty() ? model : ((ItemRenderer) (Object) this).getModel(look, null, null, 0);
        int before = AttunedGlint.tint;
        AttunedGlint.tint = stack.hasFoil() ? AttunedTint.of(stack) : 0;
        try {
            original.call(look.isEmpty() ? stack : look, context, leftHand, pose, buffers, light, overlay, drawn);
        } finally {
            AttunedGlint.tint = before;
        }
    }

    @ModifyExpressionValue(method = "getFoilBuffer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;glint()Lnet/minecraft/client/renderer/RenderType;"))
    private static RenderType feedback$glint(RenderType vanilla) {
        return AttunedGlint.of(vanilla, false);
    }

    @ModifyExpressionValue(method = "getFoilBuffer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;glintTranslucent()Lnet/minecraft/client/renderer/RenderType;"))
    private static RenderType feedback$glintTranslucent(RenderType vanilla) {
        return AttunedGlint.of(vanilla, true);
    }

    @ModifyExpressionValue(method = "getFoilBufferDirect", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;glint()Lnet/minecraft/client/renderer/RenderType;"))
    private static RenderType feedback$glintDirect(RenderType vanilla) {
        return AttunedGlint.of(vanilla, false);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.geckolib;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import io.github.soundgoodizerfan.feedback.modular.item.HostLook;

import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A mob GeckoLib draws (Iron's own wizards) wears its armour through this layer, which draws a piece bone by bone and never asks for the worn
 * model of {@code GearModels}. It is shown the piece a converted one keeps the look of ({@link HostLook}).
 *
 * <p>Taken from GeckoLib (MIT): the class and method names as an injection point.
 */
@Pseudo
@Mixin(targets = "software.bernie.geckolib.renderer.layer.ItemArmorGeoLayer", remap = false)
public abstract class MobArmorMixin {

    @ModifyExpressionValue(method = "preRender(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/LivingEntity;Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;FII)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack feedback$pieceItWas(ItemStack worn) {
        ItemStack look = HostLook.of(worn);
        return look.isEmpty() ? worn : look;
    }
}

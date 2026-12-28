// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.irons;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import io.github.soundgoodizerfan.feedback.modular.item.HostLook;

import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A converted pyromancer's or electromancer's robe that keeps its look ({@link HostLook}) keeps its cape: Iron's cape layer asks the worn chest
 * piece for one, and is shown the robe it was.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks: the class and method names as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.render.ArmorCapeLayer", remap = false)
public abstract class ArmorCapeMixin {

    @ModifyExpressionValue(method = {"shouldRender", "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"), require = 0)
    private ItemStack feedback$robeItWas(ItemStack worn) {
        ItemStack look = HostLook.of(worn);
        return look.isEmpty() ? worn : look;
    }
}

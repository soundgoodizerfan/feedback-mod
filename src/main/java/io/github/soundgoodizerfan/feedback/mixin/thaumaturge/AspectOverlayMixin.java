// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import io.github.soundgoodizerfan.feedback.compat.thaumaturge.ScanComposition;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The world aspect overlay looks up the same key a scan records ({@link ScanComposition}). The first call in the method is for an essentia reservoir, which has no stack. Client only.
 *
 * <p>Taken from Thaumaturge (source-available, publishing barred, dormancy converts it to MIT): the names of its world overlay method and the scan key call, as injection points. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.client.hud.ThaumometerAspectOverlay", remap = false)
public abstract class AspectOverlayMixin {

    @WrapOperation(method = "onRender", at = @At(value = "INVOKE",
            target = "Lcom/leclowndu93150/thaumaturge/api/research/scan/ScanKeys;item(Lnet/minecraft/world/item/Item;)Lnet/minecraft/resources/ResourceLocation;", ordinal = 1), require = 0)
    private static ResourceLocation feedback$keyByBuild(Item item, Operation<ResourceLocation> original, @Local ItemStack stack) {
        return ScanComposition.key(original.call(item), stack);
    }
}

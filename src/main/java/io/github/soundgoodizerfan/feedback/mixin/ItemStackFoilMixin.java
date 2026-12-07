// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import io.github.soundgoodizerfan.feedback.modular.attunement.AttunedTint;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An attuned stack glints, unless its glint override says otherwise; the colour is {@link AttunedTint}'s. */
@Mixin(ItemStack.class)
public abstract class ItemStackFoilMixin {

    @Inject(method = "hasFoil", at = @At("RETURN"), cancellable = true)
    private void feedback$attuned(CallbackInfoReturnable<Boolean> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (!cir.getReturnValue() && self.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) == null && AttunedTint.of(self) != 0)
            cir.setReturnValue(true);
    }
}

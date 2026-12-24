// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.jei;

import io.github.soundgoodizerfan.feedback.compat.Interop;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;

/**
 * JEI (mezz, MIT) takes an item's mod name from the mod id its stack helper answers, and prints an id no mod owns as it stands
 * (read in its 19.54 bytecode). So an item made for another mod answers with the name itself, inside JEI only: the tooltip line
 * and the {@code @} search both follow. Rejected: a {@code [[mods]]} entry per compat mod, and {@code getCreatorModId}, which
 * other mods read as a real id.
 */
@Pseudo
@Mixin(targets = "mezz.jei.library.plugins.vanilla.ingredients.ItemStackHelper", remap = false)
public abstract class ModNameMixin {

    @Inject(method = "getDisplayModId(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$compatName(ItemStack stack, CallbackInfoReturnable<String> cir) {
        String name = Interop.brand(stack.getItem());
        if (name != null)
            cir.setReturnValue(name);
    }
}

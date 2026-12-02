// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.ars;

import io.github.soundgoodizerfan.feedback.compat.ars.ApparatusBooks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;

/**
 * An apparatus recipe that keeps the reagent's components (mage armour upgrades, the enchanter's sword, shield and gauntlet, spell bows) copies a
 * modular reagent's whole patch onto an item that is not modular. The result is cleaned of Feedback's components and the modular item's own
 * durability and attribute overrides ({@link ApparatusBooks#clean}).
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the name of {@code EnchantingApparatusRecipe.assemble}
 * and that it applies the reagent's component patch, as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantingApparatusRecipe", remap = false)
public abstract class ApparatusResultMixin {

    @Inject(method = "assemble", at = @At("RETURN"), cancellable = true, require = 0)
    private void feedback$cleanResult(@Coerce Object input, @Coerce Object provider, CallbackInfoReturnable<ItemStack> cir) {
        cir.setReturnValue(ApparatusBooks.clean(input, cir.getReturnValue()));
    }
}

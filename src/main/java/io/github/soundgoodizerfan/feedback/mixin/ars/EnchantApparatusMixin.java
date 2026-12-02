// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.ars;

import io.github.soundgoodizerfan.feedback.compat.ars.ApparatusBooks;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Coerce;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Enchanting Apparatus writes an enchantment onto books and nothing else: Feedback has attunements on parts, not enchantments on tools, so
 * the one thing it can still make is a book, which becomes a rite. The recipe refuses any other catalyst.
 *
 * <p>Taken from Ars Nouveau (All Rights Reserved; reading allowed by its owner for compatibility): the name of {@code EnchantmentRecipe.doesReagentMatch}
 * and that its catalyst is an {@code ApparatusRecipeInput} record's first component, as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantmentRecipe", remap = false)
public abstract class EnchantApparatusMixin {

    @Inject(method = "doesReagentMatch", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$booksOnly(@Coerce Object input, Level level, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (ApparatusBooks.refuses(input))
            cir.setReturnValue(false);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.twilightforest;

import io.github.soundgoodizerfan.feedback.modular.trait.ModularTraits;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Twilight Forest keeps what is in its {@code kept_on_death} item tag through a death. A tag cannot see what a modular piece is made of, so
 * here a piece with the gravebound perk passes the same test.
 *
 * <p>Taken from Twilight Forest (4.8.3345): the method name and its tag test as an injection point.
 */
@Pseudo
@Mixin(targets = "twilightforest.events.CharmEvents", remap = false)
public abstract class CharmEventsMixin {
    @Redirect(method = "handleCharmOfKeeping", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"), require = 0)
    private static boolean feedback$gravebound(ItemStack stack, TagKey<Item> tag) {
        return stack.is(tag) || ModularTraits.has(stack, "gravebound");
    }
}

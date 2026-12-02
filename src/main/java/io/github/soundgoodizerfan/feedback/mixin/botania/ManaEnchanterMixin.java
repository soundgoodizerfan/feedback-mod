// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.botania;

import io.github.soundgoodizerfan.feedback.modular.attunement.Rites;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Botania's Mana Enchanter writes only books, and what it writes is a rite. The enchanter takes whatever enchantable item lies on it and
 * applies the enchantments of the enchanted books beside it; Feedback has no vanilla enchantments on gear, so it takes a plain book and
 * the book's result becomes a rite through the attunement that names the enchantment ({@link Rites#fromBook}).
 *
 * <ul>
 * <li>{@code onUsedByWand} refuses anything but a plain book;</li>
 * <li>{@code isEnchantmentValid} accepts an enchantment when an attunement names it, instead of asking whether the book can carry it;</li>
 * <li>{@code advanceStage} turns the book into the rite once the enchanting stage has written onto it.</li>
 * </ul>
 *
 * <p>Taken from Botania (Botania License; read at {@code 1.21.1-porting}, commit {@code 1c06e13}): the target class name and the names of
 * its two methods and its public {@code itemToEnchant} field, as injection points. Rejected: its code, its mana arithmetic (left as it is).
 */
@Pseudo
@Mixin(targets = "org.violetmoon.botania.common.block.entity.ManaEnchanterBlockEntity", remap = false)
public abstract class ManaEnchanterMixin {

    @Shadow
    public ItemStack itemToEnchant;

    @Inject(method = "onUsedByWand", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$booksOnly(CallbackInfoReturnable<Boolean> cir) {
        if (!itemToEnchant.is(Items.BOOK))
            cir.setReturnValue(false);
    }

    @Inject(method = "isEnchantmentValid", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$attunementNamed(Holder<Enchantment> enchantment, CallbackInfoReturnable<Boolean> cir) {
        if (itemToEnchant.is(Items.BOOK))
            cir.setReturnValue(enchantment != null && enchantment.unwrapKey().map(k -> Rites.named(k.location())).orElse(false));
        else
            cir.setReturnValue(false);
    }

    @Inject(method = "advanceStage", at = @At("TAIL"), require = 0)
    private void feedback$rite(CallbackInfo ci) {
        ItemEnchantments written = itemToEnchant.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!itemToEnchant.is(Items.BOOK) || written.isEmpty())
            return;
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, written);
        Rites.fromBook(book).ifPresent(rite -> itemToEnchant = rite);
    }
}

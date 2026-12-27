// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignTools;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The infusion altar asks the vanilla tool tags what an infusion enchantment may go on, and no modular tool is in them. Here a build that does
 * that tag's work counts too.
 *
 * <p>Taken from Thaumaturge (source-available, publishing barred): the class, {@code canApply} and its tag test as an injection point (1.1.0;
 * {@code require = 0} so a rename only loses the hook). Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.equipment.InfusionEnchantmentHelper", remap = false)
public abstract class InfusionToolMixin {

    @WrapOperation(method = "canApply",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"), require = 0)
    private static boolean feedback$byAbility(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original) {
        return original.call(stack, tag) || ForeignTools.tagged(stack, tag, "Thaumaturge infusion altar");
    }
}

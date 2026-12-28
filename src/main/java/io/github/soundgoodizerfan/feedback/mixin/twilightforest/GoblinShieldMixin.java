// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.twilightforest;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ItemAbilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * An upper goblin knight's shield is broken only by an axe, told by item class, and no modular axe is an {@code AxeItem}. Here whatever strips
 * a log as an axe does is taken for one.
 *
 * <p>Taken from Twilight Forest (4.8.3345): the class and method names and the item read as an injection point. Rejected: the class test.
 */
@Pseudo
@Mixin(targets = "twilightforest.entity.monster.UpperGoblinKnight", remap = false)
public abstract class GoblinShieldMixin {
    @Redirect(method = "takeHitOnShield", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;"), require = 0)
    private Item feedback$axe(ItemStack weapon) {
        return weapon.canPerformAction(ItemAbilities.AXE_STRIP) ? Items.IRON_AXE : weapon.getItem();
    }
}

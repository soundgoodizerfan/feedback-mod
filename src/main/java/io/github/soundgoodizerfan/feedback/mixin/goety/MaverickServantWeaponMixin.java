// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignTools;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;

/**
 * A Maverick servant takes a sword by item class, which no modular tool is. Here what the build does answers too.
 *
 * <p>Taken from Goety (MIT part): the class, {@code mobInteract} and {@code isMainWeapon} as injection points (3.2.4; {@code require = 0} so a rename only loses
 * the hook). Rejected: its item-class test.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.illager.cultist.MaverickServant", remap = false)
public abstract class MaverickServantWeaponMixin {

    @WrapOperation(method = "mobInteract", constant = @Constant(classValue = SwordItem.class), require = 0)
    private boolean feedback$weapon(Object item, Operation<Boolean> original, Player player, InteractionHand hand) {
        if (original.call(item))
            return true;
        ItemStack stack = player.getItemInHand(hand);
        return ForeignTools.sword(stack, "Goety Maverick servant");
    }

    @ModifyReturnValue(method = "isMainWeapon", at = @At("RETURN"), require = 0)
    private boolean feedback$mainWeapon(boolean original, ItemStack stack) {
        return original || ForeignTools.sword(stack, "Goety Maverick servant");
    }
}

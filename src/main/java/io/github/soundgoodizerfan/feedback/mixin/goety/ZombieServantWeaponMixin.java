// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.soundgoodizerfan.feedback.compat.ForeignTools;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;

/**
 * A zombie servant takes a sword or an axe by item class, which no modular tool is. Here what the build does answers too.
 *
 * <p>Taken from Goety (MIT part): the class and {@code mobInteract} as an injection point (3.2.4; {@code require = 0} so a rename only loses
 * the hook). Rejected: its item-class test.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieServant", remap = false)
public abstract class ZombieServantWeaponMixin {

    @WrapOperation(method = "mobInteract", constant = @Constant(classValue = SwordItem.class), require = 0)
    private boolean feedback$weapon(Object item, Operation<Boolean> original, Player player, InteractionHand hand) {
        if (original.call(item))
            return true;
        ItemStack stack = player.getItemInHand(hand);
        return ForeignTools.sword(stack, "Goety zombie servant") || ForeignTools.axe(stack, "Goety zombie servant");
    }
}

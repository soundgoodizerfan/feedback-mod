// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soundgoodizerfan.feedback.compat.ForeignTools;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A Vindicator servant takes an axe by item class or tag, which no modular tool is. Here a build that chops counts too.
 *
 * <p>Taken from Goety (MIT part): the class and {@code isMainWeapon} as an injection point (3.2.4; {@code require = 0} so a rename only loses
 * the hook). Rejected: its item tests.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.illager.VindicatorServant", remap = false)
public abstract class VindicatorServantWeaponMixin {

    @ModifyReturnValue(method = "isMainWeapon", at = @At("RETURN"), require = 0)
    private boolean feedback$mainWeapon(boolean original, ItemStack stack) {
        return original || ForeignTools.axe(stack, "Goety Vindicator servant");
    }
}

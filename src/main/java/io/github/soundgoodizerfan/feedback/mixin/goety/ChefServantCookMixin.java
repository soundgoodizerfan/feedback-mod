// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import io.github.soundgoodizerfan.feedback.compat.goety.ServantHeat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The servant's finished work: what its fire's temperature makes of the item, not what a recipe says.
 *
 * <p>Taken from Goety (MIT part): the goal class, {@code onSmelt}, its static {@code smelt} call and the {@code furnace} field.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.illager.VindicatorChefServant$CookingGoal", remap = false)
public abstract class ChefServantCookMixin {

    @Redirect(method = "onSmelt", at = @At(value = "INVOKE",
            target = "Lcom/Polarice3/Goety/common/entities/ally/illager/VindicatorChefServant$CookingGoal;smelt(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/item/ItemStack;"),
            require = 0)
    private ItemStack feedback$byFire(ItemStack stack, ServerLevel level) {
        return ServantHeat.work(this, level, stack);
    }
}

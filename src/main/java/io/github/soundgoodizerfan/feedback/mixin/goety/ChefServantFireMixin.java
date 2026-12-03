// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import io.github.soundgoodizerfan.feedback.compat.goety.ServantHeat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * This servant works only the vanilla furnaces, by recipe. Here it stands at a Feedback fire and asks the thermal rows.
 *
 * <p>Taken from Goety (MIT part): the class name, {@code isFurnace}, {@code canCook} and {@code setFurnaceLit}. Rejected: its recipe use.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.illager.VindicatorChefServant", remap = false)
public abstract class ChefServantFireMixin {

    @Inject(method = "isFurnace", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$fires(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(ServantHeat.fire(state));
    }

    @Inject(method = "canCook", at = @At("HEAD"), cancellable = true, require = 0)
    private static void feedback$rows(ItemStack stack, ServerLevel level, CallbackInfoReturnable<ItemStack> cir) {
        cir.setReturnValue(ServantHeat.could(level, stack));
    }

    /** Overrides the mod's default, which would light and douse whatever it stands at: a fire here is lit by whoever fuels it. */
    public void setFurnaceLit(boolean lit) {
    }
}

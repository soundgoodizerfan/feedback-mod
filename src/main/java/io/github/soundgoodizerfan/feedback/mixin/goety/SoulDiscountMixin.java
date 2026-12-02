// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import io.github.soundgoodizerfan.feedback.compat.goety.GoetyArmour;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Goety's soul-discount sum (1 minus each worn {@code ISoulDiscount} piece's percent): a worn Feedback piece of dark alloy or black
 * iron takes its percent off too ({@link GoetyArmour}). Goety's own pieces are untouched.
 *
 * <p>Taken from Goety (MIT): the method name and signature as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.utils.SEHelper", remap = false)
public abstract class SoulDiscountMixin {

    @Inject(method = "soulDiscount(Lnet/minecraft/world/entity/LivingEntity;)F", at = @At("RETURN"), cancellable = true, require = 0)
    private static void feedback$discount(LivingEntity living, CallbackInfoReturnable<Float> cir) {
        float saved = GoetyArmour.discount(living);
        if (saved > 0f)
            cir.setReturnValue(Math.max(0f, cir.getReturnValueF() - saved));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.irons;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * An empty cauldron asks every 40 ticks whether to cook the creature in it. Here it asks every 20, so {@link BloodCauldronHeatMixin} can let
 * a hot one cook up to twice as fast.
 *
 * <p>Taken from Iron's Spells 'n Spellbooks: the class and method names and the interval as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.player.ServerPlayerEvents", remap = false)
public abstract class CauldronBloodingMixin {

    @ModifyExpressionValue(method = "onLivingTick", at = @At(value = "CONSTANT", args = "intValue=40"), require = 0)
    private static int feedback$twiceAsOften(int ticks) {
        return ticks / 2;
    }
}

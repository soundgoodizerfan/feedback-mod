// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.twilightforest;

import io.github.soundgoodizerfan.feedback.compat.twilight.TwilightHeat;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An ice bomb only swapped blocks. Here each of its two bursts also draws heat from what it lands on ({@link TwilightHeat#chill}).
 *
 * <p>Taken from Twilight Forest (4.8.3345): the class and method names as an injection point. Its water, lava and snow are left as they are.
 */
@Pseudo
@Mixin(targets = "twilightforest.entity.projectile.IceBomb", remap = false)
public abstract class IceBombMixin {
    @Inject(method = "doTerrainEffects", at = @At("HEAD"), require = 0)
    private void feedback$chill(int range, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        TwilightHeat.chill(self.level(), self.blockPosition(), range);
    }
}

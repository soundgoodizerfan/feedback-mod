// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import io.github.soundgoodizerfan.feedback.compat.mca.GuardGuns;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MCA's {@code die} empties every equipment slot before anything drops, and drops only the inventory, so a gun in a guard's hand would
 * vanish. It drops here first, whole, with the rounds still in it.
 *
 * <p>Taken from MCA: {@code VillagerEntityMCA.die} ({@code require = 0}). Rejected: the rest of its death handling.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.VillagerEntityMCA", remap = false)
public abstract class GuardDeathMixin {

    @Inject(method = "die", at = @At("HEAD"), require = 0)
    private void feedback$dropGun(DamageSource cause, CallbackInfo ci) {
        GuardGuns.dropHand((LivingEntity) (Object) this);
    }
}

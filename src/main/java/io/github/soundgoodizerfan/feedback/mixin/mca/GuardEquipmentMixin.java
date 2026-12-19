// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import io.github.soundgoodizerfan.feedback.compat.mca.GuardGuns;
import io.github.soundgoodizerfan.feedback.compat.mca.McaCompat;
import io.github.soundgoodizerfan.feedback.weapon.GunSpec;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCA's {@code EquipmentTask} dresses a guard for duty, and overwrites the hand with its sword or bow; an archer's task also starts
 * again whenever the hand is not a bow or crossbow. Here a gun in hand is not "missing" the requested weapon, and while the task
 * dresses the guard the gun waits in the inventory and goes back into the hand of a guard on duty afterwards, so the gun is never lost.
 *
 * <p>Taken from MCA: {@code EquipmentTask.start} and the private static {@code isMissingRequestedItem} ({@code require = 0}). Rejected:
 * its equipment sets and best-weapon pick.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.brain.tasks.EquipmentTask", remap = false)
public abstract class GuardEquipmentMixin {

    @Inject(method = "isMissingRequestedItem", at = @At("HEAD"), cancellable = true, require = 0)
    private static void feedback$gunIsWeapon(ItemStack equipped, Item requested, CallbackInfoReturnable<Boolean> cir) {
        if (GunSpec.of(equipped).isPresent())
            cir.setReturnValue(false);
    }

    @Inject(method = "start(Lnet/minecraft/server/level/ServerLevel;Lnet/conczin/mca/entity/VillagerEntityMCA;J)V", at = @At("HEAD"), require = 0)
    private void feedback$stash(@Coerce Object level, @Coerce LivingEntity villager, long time, CallbackInfo ci) {
        GuardGuns.stash(villager);
    }

    @Inject(method = "start(Lnet/minecraft/server/level/ServerLevel;Lnet/conczin/mca/entity/VillagerEntityMCA;J)V", at = @At("RETURN"), require = 0)
    private void feedback$restore(@Coerce Object level, @Coerce LivingEntity villager, long time, CallbackInfo ci) {
        GuardGuns.restore(villager);
        McaCompat.applied("a dressed guard gets its gun back");
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import io.github.soundgoodizerfan.feedback.compat.mca.GuardGuns;
import io.github.soundgoodizerfan.feedback.compat.mca.McaCompat;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCA's walk-to-target and melee guard tasks run only while its {@code isHoldingRangedWeapon} is false, and it sees bows and crossbows
 * only. A guard whose gun is in use (it has rounds, or is walking for more) counts as holding a ranged weapon, so those tasks stand
 * aside and do not fight the gun behaviour for the legs and the target.
 *
 * <p>Taken from MCA: the private static {@code VillagerTasksMCA.isHoldingRangedWeapon} ({@code require = 0}). Rejected: its weapon helper.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.brain.VillagerTasksMCA", remap = false)
public abstract class RangedHoldMixin {

    @Inject(method = "isHoldingRangedWeapon", at = @At("HEAD"), cancellable = true, require = 0)
    private static void feedback$gun(@Coerce LivingEntity villager, CallbackInfoReturnable<Boolean> cir) {
        if (GuardGuns.holding(villager)) {
            McaCompat.applied("a guard with a gun in use counts as holding a ranged weapon");
            cir.setReturnValue(true);
        }
    }
}

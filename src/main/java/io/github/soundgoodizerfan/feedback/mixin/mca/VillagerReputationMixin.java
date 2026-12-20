// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import io.github.soundgoodizerfan.feedback.compat.mca.McaCompat;
import io.github.soundgoodizerfan.feedback.village.VillageStanding;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla's trade prices (an MCA villager's normal Trade screen, {@code updateSpecialPrices}) read {@code Villager#getPlayerReputation}. A villager
 * that keeps hearts for the player (MCA's) adds them ({@code VillageTuning.heartsStanding}: a full 100 hearts alone reach the top tier); any other villager is unchanged. {@code VillageStanding.of}
 * reads this method, so hearts are counted here only.
 */
@Mixin(Villager.class)
public abstract class VillagerReputationMixin {

    @Inject(method = "getPlayerReputation", at = @At("RETURN"), cancellable = true)
    private void feedback$hearts(Player player, CallbackInfoReturnable<Integer> cir) {
        int hearts = VillageStanding.hearts((Villager) (Object) this, player.getUUID());
        if (hearts != 0) {
            McaCompat.applied("hearts added to vanilla reputation (prices, standing)");
            cir.setReturnValue(cir.getReturnValue() + hearts);
        }
    }
}

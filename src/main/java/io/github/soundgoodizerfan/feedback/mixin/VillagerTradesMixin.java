// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import io.github.soundgoodizerfan.feedback.village.GoodOffers;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla (and {@code VillagerTradesEvent}) give a villager two random listings per level; our goods lines are all sold, so they are
 * appended after each roll. Every roll for a level goes through {@code updateTrades}, so a level-up adds that level's lines too.
 */
@Mixin(Villager.class)
public abstract class VillagerTradesMixin {

    @Inject(method = "updateTrades", at = @At("RETURN"))
    private void feedback$goods(CallbackInfo ci) {
        GoodOffers.addFor((Villager) (Object) this);
    }
}

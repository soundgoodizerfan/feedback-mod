// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.soundgoodizerfan.feedback.combat.cast.NotToday;
import io.github.soundgoodizerfan.feedback.modular.attunement.HungerKinds;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A full belly does not heal someone Famine has shut down, or someone Not Today holds up. */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isHurt()Z"))
    private boolean feedback$famished(boolean hurt, Player player) {
        return hurt && !HungerKinds.famished(player) && !NotToday.standing(player);
    }
}

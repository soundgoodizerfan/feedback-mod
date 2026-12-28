// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import io.github.soundgoodizerfan.feedback.modular.item.HostLook;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A converted robe that keeps a look its own mod hides the skin's outer layer under hides it too ({@link HostLook#hidesSkin}), so no sleeve pokes through. */
@Mixin(Player.class)
public abstract class SkinLayerMixin {

    @ModifyReturnValue(method = "isModelPartShown", at = @At("RETURN"))
    private boolean feedback$underRobe(boolean shown, PlayerModelPart part) {
        if (!shown)
            return false;
        return !switch (part) {
            case JACKET, LEFT_SLEEVE, RIGHT_SLEEVE -> feedback$hides(EquipmentSlot.CHEST);
            case LEFT_PANTS_LEG, RIGHT_PANTS_LEG -> feedback$hides(EquipmentSlot.LEGS) || feedback$hides(EquipmentSlot.FEET);
            default -> false;
        };
    }

    private boolean feedback$hides(EquipmentSlot slot) {
        var look = HostLook.of(((Player) (Object) this).getItemBySlot(slot));
        return !look.isEmpty() && HostLook.hidesSkin.test(look, slot);
    }
}

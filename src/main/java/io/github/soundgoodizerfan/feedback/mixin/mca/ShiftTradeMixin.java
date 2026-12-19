// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import io.github.soundgoodizerfan.feedback.compat.mca.McaCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A shift-click on an MCA villager starts vanilla trading inside its {@code interactAt}. The click then goes on to Feedback's own interact event, which
 * opens the counter; so MCA's shift branch is passed over and only one screen opens.
 *
 * <p>Taken from MCA: the class and {@code interactAt}. Rejected: its trade offers and the rest of that method (the plain click stays MCA's).
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.VillagerEntityMCA", remap = false)
public abstract class ShiftTradeMixin {

    @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$counterInstead(Player player, Vec3 pos, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()) {
            McaCompat.applied("shift-click trade goes to the Feedback counter");
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}

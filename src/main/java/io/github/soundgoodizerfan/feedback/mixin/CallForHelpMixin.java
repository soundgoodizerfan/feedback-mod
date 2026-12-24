// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import io.github.soundgoodizerfan.feedback.modular.attunement.RingKinds;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A creature struck by a hushed blow turns on whoever struck it but calls no others. */
@Mixin(HurtByTargetGoal.class)
public abstract class CallForHelpMixin extends TargetGoal {

    private CallForHelpMixin() {
        super(null, false);
    }

    @Inject(method = "alertOthers", at = @At("HEAD"), cancellable = true)
    private void feedback$muted(CallbackInfo ci) {
        if (RingKinds.muted(this.mob))
            ci.cancel();
    }
}

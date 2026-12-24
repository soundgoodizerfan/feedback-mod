// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin;

import io.github.soundgoodizerfan.feedback.modular.attunement.RingKinds;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zombified piglins call their own way, again and again while angry: a hushed one does not. */
@Mixin(ZombifiedPiglin.class)
public abstract class PiglinCallMixin {

    @Inject(method = "maybeAlertOthers", at = @At("HEAD"), cancellable = true)
    private void feedback$muted(CallbackInfo ci) {
        if (RingKinds.muted((ZombifiedPiglin) (Object) this))
            ci.cancel();
    }
}

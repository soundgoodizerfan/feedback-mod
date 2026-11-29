// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.thaumaturge;

import java.util.Map;

import io.github.soundgoodizerfan.feedback.compat.thaumaturge.AspectAdjust;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Thaumaturge's index build: what it resolves for an item is passed through {@link AspectAdjust} before anything is derived
 * from it, so a floor or a replacement's figures carry into what is crafted from the item. Its public API only adds
 * contributors behind its own, which cannot raise a derived value.
 *
 * <p>Taken from Thaumaturge (source-available, publishing barred, dormancy converts it to MIT): the name of its index builder's
 * recursive resolve method and its result map, as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.leclowndu93150.thaumaturge.content.aspect.AspectIndexBuilder$RecursiveIndex", remap = false)
public abstract class AspectResolveMixin {

    @Shadow
    @Final
    private Map<Item, Object> resolved;

    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true, require = 0)
    private void feedback$adjust(Item item, CallbackInfoReturnable<Object> cir) {
        AspectAdjust.Adjuster adjuster = AspectAdjust.adjuster;
        if (adjuster == null)
            return;
        Object current = cir.getReturnValue();
        Object adjusted = adjuster.adjust(item, current, this);
        if (adjusted != current) {
            resolved.put(item, adjusted);
            cir.setReturnValue(adjusted);
        }
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.goety;

import io.github.soundgoodizerfan.feedback.registry.FModular;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Goety keys its brew catalysts by vanilla item, and the vanilla anvil (the catalyst of the plunge brew) is uncraftable in a Feedback
 * world, so the Feedback anvil is asked as the vanilla one.
 *
 * <p>Taken from Goety (MIT): the method name {@code BrewEffects.getEffectFromCatalyst} as an injection point. Rejected: its code.
 */
@Pseudo
@Mixin(targets = "com.Polarice3.Goety.common.effects.brew.BrewEffects", remap = false)
public abstract class BrewCatalystMixin {

    @ModifyVariable(method = "getEffectFromCatalyst", at = @At("HEAD"), argsOnly = true, require = 0)
    private Item feedback$anvil(Item catalyst) {
        return catalyst == FModular.ANVIL.get().asItem() ? Items.ANVIL : catalyst;
    }
}

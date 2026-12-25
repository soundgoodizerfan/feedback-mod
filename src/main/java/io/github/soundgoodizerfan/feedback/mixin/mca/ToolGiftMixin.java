// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import java.util.Optional;

import io.github.soundgoodizerfan.feedback.compat.mca.ToolGifts;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MCA prices a gift no table lists by its item class, and a hafted tool (one item for every build) is neither a {@code SwordItem} nor a
 * {@code TieredItem}. Here the stack is priced by what it does ({@link ToolGifts}); anything that is not a hafted tool runs MCA's own code.
 *
 * <p>Taken from MCA: the class and {@code handleDynamicGift} (7.8.4; {@code require = 0} so a rename only loses the hook). Rejected: its item-class tests.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.BreedableRelationship", remap = false)
public abstract class ToolGiftMixin {

    @Inject(method = "handleDynamicGift", at = @At("HEAD"), cancellable = true, require = 0)
    private void feedback$tool(ItemStack stack, CallbackInfoReturnable<Optional<Object>> cir) {
        Optional<Object> gift = ToolGifts.gift(this, stack);
        if (gift != null)
            cir.setReturnValue(gift);
    }
}

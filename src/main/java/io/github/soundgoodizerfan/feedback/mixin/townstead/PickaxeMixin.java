// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.townstead;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soundgoodizerfan.feedback.compat.mca.ChoreTools;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Townstead's miner looks for a pickaxe by item class or tag, which no modular tool is. Here a stack whose tool abilities do the job counts too.
 *
 * <p>Taken from Townstead: the class and {@code isPickaxe} (0.8.2; {@code require = 0} so a rename only loses the hook). Rejected: its class test.
 */
@Pseudo
@Mixin(targets = "com.aetherianartificer.townstead.compat.mca.McaChoreTools", remap = false)
public abstract class PickaxeMixin {

    @ModifyReturnValue(method = "isPickaxe", at = @At("RETURN"), require = 0)
    private static boolean feedback$byAbility(boolean original, ItemStack stack) {
        return original || stack != null && ChoreTools.fits("PROSPECT", stack);
    }
}

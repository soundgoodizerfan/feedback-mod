// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soundgoodizerfan.feedback.compat.mca.ChoreTools;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * MCA's chores (chop, harvest, hunt, fish) ask one method whether a stack is their tool, and it answers by item class, so a Feedback tool (a
 * different class) would be "no tool". Here it also answers true for a stack whose tool abilities say so, never by id. Townstead asks the same method.
 *
 * <p>Taken from MCA: the enum, its constant names and {@code matchesTool} (7.8.4; {@code require = 0} so a rename only loses the hook).
 * Rejected: its item-class tests.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.Chore", remap = false)
public abstract class ChoreToolMixin {

    @ModifyReturnValue(method = "matchesTool", at = @At("RETURN"), require = 0)
    private boolean feedback$tool(boolean original, ItemStack stack) {
        return original || ChoreTools.fits(((Enum<?>) (Object) this).name(), stack);
    }
}

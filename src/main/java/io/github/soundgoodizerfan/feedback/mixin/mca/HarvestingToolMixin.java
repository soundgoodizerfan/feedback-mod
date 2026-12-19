// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.mixin.mca;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.soundgoodizerfan.feedback.compat.mca.ChoreTools;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * MCA's harvesting chore finds its tool with {@code stack.getItem() instanceof HoeItem} inside lambdas, so a Feedback tool (a different class) would
 * be "no tool". Here the test also answers true for a stack whose tool abilities say so, never by id.
 *
 * <p>Taken from MCA: the task class and its lambda names (pinned to the 1.21.1 branch, {@code require = 0} so a rename only loses the hook).
 * Rejected: its tool-type enum and exact-class inventory check.
 */
@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.brain.tasks.chore.HarvestingTask", remap = false)
public abstract class HarvestingToolMixin {

    @Definition(id = "HoeItem", type = HoeItem.class)
    @Expression("? instanceof HoeItem")
    @ModifyExpressionValue(method = {"lambda$start$0", "lambda$start$1"}, at = @At("MIXINEXTRAS:EXPRESSION"), require = 0)
    private static boolean feedback$tool(boolean original, @Local(argsOnly = true) ItemStack stack) {
        return original || ChoreTools.has(stack, "harvesting", ItemAbilities.HOE_DIG, ItemAbilities.HOE_TILL);
    }
}

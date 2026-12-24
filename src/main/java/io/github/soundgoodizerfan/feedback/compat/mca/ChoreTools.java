// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** What an MCA chore asks of a tool, answered from the stack's tool abilities (which a modular tool computes from its live faces). */
public final class ChoreTools {

    private ChoreTools() {
    }

    /** {@code chore} is the name of MCA's {@code Chore} constant; one that needs no tool, or an unknown one, is false. */
    public static boolean fits(String chore, ItemStack stack) {
        return switch (chore) {
            case "CHOP" -> has(stack, chore, ItemAbilities.AXE_DIG);
            case "HARVEST" -> has(stack, chore, ItemAbilities.HOE_DIG, ItemAbilities.HOE_TILL);
            case "HUNT" -> has(stack, chore, ItemAbilities.SWORD_SWEEP);
            case "FISH" -> has(stack, chore, ItemAbilities.FISHING_ROD_CAST);
            case "PROSPECT" -> has(stack, chore, ItemAbilities.PICKAXE_DIG);
            default -> false;
        };
    }

    private static boolean has(ItemStack stack, String chore, ItemAbility... abilities) {
        for (ItemAbility a : abilities)
            if (stack.canPerformAction(a)) {
                McaCompat.applied(chore + " chore accepts a tool by ability");
                return true;
            }
        return false;
    }
}

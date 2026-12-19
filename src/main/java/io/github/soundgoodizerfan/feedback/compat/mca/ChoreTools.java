// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.mca;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;

/** What an MCA chore asks of a tool, answered from the stack's tool abilities (which a modular tool computes from its live faces). */
public final class ChoreTools {

    private ChoreTools() {
    }

    public static boolean has(ItemStack stack, String chore, ItemAbility... abilities) {
        for (ItemAbility a : abilities)
            if (stack.canPerformAction(a)) {
                McaCompat.applied(chore + " chore accepts a tool by ability");
                return true;
            }
        return false;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** What the gear of {@code FightCasts} has to have. {@link Features} asks here for what it does not know itself. */
final class FightGear {

    private FightGear() {
    }

    /** {@link Features#has}, on either side. */
    static boolean has(LivingEntity who, String feature) {
        return switch (feature) {
            default -> false;
        };
    }

    /** {@link Features#carries}. */
    static boolean carries(ItemStack stack, String feature) {
        return switch (feature) {
            default -> false;
        };
    }
}

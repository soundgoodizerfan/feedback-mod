// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.List;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * How well the wearer is shut in. A frame carries a {@link Fig#SEAL} of its own (a sealed variant 1, open armour 0); a wearer is
 * <b>sealed</b> where the head and the chest both seal, which keeps gas, smoke and water off the lungs. The suit sheds its waste heat
 * more slowly by the mean seal of the four pieces, which is what a cooling plate and a coolant loop are fitted to offset. Pure reads of the
 * worn stacks.
 */
public final class Seal {

    private Seal() {
    }

    private static float of(ItemStack stack) {
        if (stack.isEmpty() || ModularStacks.broken(stack))
            return 0f;
        ModularFigures f = ModularStacks.figures(stack);
        return f == null ? 0f : f.get(Fig.SEAL);
    }

    /** The mean seal of the four worn pieces, 0 to 1. */
    public static float mean(LivingEntity who) {
        float sum = 0f;
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET))
            sum += of(who.getItemBySlot(slot));
        return sum / 4f;
    }

    /** Whether the head and the chest are both sealed frames. */
    public static boolean sealed(LivingEntity who) {
        return of(who.getItemBySlot(EquipmentSlot.HEAD)) >= SuitTuning.SEALED_MIN && of(who.getItemBySlot(EquipmentSlot.CHEST)) >= SuitTuning.SEALED_MIN;
    }
}

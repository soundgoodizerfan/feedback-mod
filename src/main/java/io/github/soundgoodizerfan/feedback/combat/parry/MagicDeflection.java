// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.parry;

import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.combat.gear.GearStats;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The deflector bracer's one question: how well does this shell turn a spell? A property, never an item id: the shell's attunement
 * capacity, summed over all fourteen sides of the seven elements ({@link AttunementField#capacity}), measures how much magic can form
 * in the material. A shell holding {@link ParryTuning#DEFLECT_CAPACITY_FULL} or less turns any {@code #feedback:magic} damage at the full window;
 * a shell that holds {@link ParryTuning#DEFLECT_CAPACITY_CEILING} or more lets the spell take hold and deflects nothing. Between, the
 * window falls off linearly. The strap is not read: it is the rune strap that carries the bracer.
 */
public final class MagicDeflection {

    private MagicDeflection() {
    }

    /** How much of the full window a shell of this material gives, 0 to 1: 1 at the full figure or under, 0 at the ceiling or over. */
    public static float quality(Material shell) {
        if (shell == null)
            return 0f;
        var materials = MaterialTable.get().materials();
        int total = 0;
        for (AttunementElement e : AttunementElement.values())
            total += AttunementField.capacity(shell, e, false, materials) + AttunementField.capacity(shell, e, true, materials);
        return Math.max(0f, Math.min(1f, (ParryTuning.DEFLECT_CAPACITY_CEILING - total)
                / (float) (ParryTuning.DEFLECT_CAPACITY_CEILING - ParryTuning.DEFLECT_CAPACITY_FULL)));
    }

    /** The shell quality of one deflector bracer stack, 0 when it has no baked shell. */
    public static float quality(ItemStack bracer) {
        GearStats g = bracer.get(FDataComponents.GEAR.get());
        return g == null ? 0f : quality(MaterialTable.get().materials().get(g.shell()));
    }

    /** The whole deflector {@code who} wears (it grants {@link ParryTuning#MAGIC_DEFLECT}, is not worn down to its last point) with a shell that deflects, or empty. */
    public static ItemStack worn(LivingEntity who) {
        ItemStack stack = CombatGear.granting(who, ParryTuning.MAGIC_DEFLECT);
        return stack.isEmpty() || quality(stack) <= 0f ? ItemStack.EMPTY : stack;
    }

    /** Window ticks the stack gives: the full window scaled by {@link #quality(ItemStack)}, at least one while it deflects at all. */
    public static int window(ItemStack bracer) {
        float q = quality(bracer);
        return q <= 0f ? 0 : Math.max(1, Math.round(ParryTuning.DEFLECT_WINDOW_MAX * q));
    }
}

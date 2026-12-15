// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.item.ModularArmor;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Glare brim (spec 9.6, exo helm addon): a peak over the brow shades the eyes. A marker trait: {@code CombatGear.of} takes the better of
 * the worn curios' glare cut and the helm's {@link #cut}, so the same figure that a dark spectacle lens gives (a shorter blinding or
 * darkening, a dimmed view) comes from the brim, at the brim's own, smaller share. Worn: counts once.
 */
public final class GlareBrim implements ModularTrait {

    /** The glare share {@code wearer}'s worn helm cuts: 0 without a brim. */
    public static float cut(LivingEntity wearer) {
        ItemStack helm = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (!(helm.getItem() instanceof ModularArmor))
            return 0f;
        for (ModularTraits.Active a : ModularTraits.actives(helm))
            if (a.trait() instanceof GlareBrim)
                return a.params().get("glare_cut", 0.3f);
        return 0f;
    }
}

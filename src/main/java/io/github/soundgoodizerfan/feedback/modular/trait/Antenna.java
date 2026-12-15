// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Antenna (spec 9.6, exo helm addon): a whip above the crown that lengthens the wearer's end of a radio link. A marker trait: it has
 * no tick; {@code RadioNet.link} asks {@link #reachMult} of each end and divides the distance by the geometric mean of the two, so
 * a helm antenna on one end stretches the link as a better-tuned set would. Worn: counts once.
 */
public final class Antenna implements ModularTrait {

    /** What {@code wearer}'s worn helm multiplies the reach of a radio link by at their end: 1 without an antenna. */
    public static float reachMult(LivingEntity wearer) {
        ItemStack helm = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (helm.isEmpty())
            return 1f;
        for (ModularTraits.Active a : ModularTraits.actives(helm))
            if (a.trait() instanceof Antenna)
                return a.params().get("reach_mult", 1.5f);
        return 1f;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Goety's armour ability for Feedback gear: Goety treats a worn piece as its own when it is made of a material that has the
 * {@code soul_discount} perk (dark alloy, black iron), by the figure the material states, not by item identity. The perk's level is the
 * percent of a spell's soul cost the piece saves, as Goety's {@code ISoulDiscount} gives per piece. Called by
 * {@code mixin/goety/SoulDiscountMixin}, which subtracts it from Goety's own sum.
 *
 * <p>Taken from Goety (MIT part): the meaning of the discount sum ({@code 1 - per-piece percent / 100}). Rejected: the interface itself on
 * a Feedback item, soul repair, persistence of broken gear.
 */
public final class GoetyArmour {

    private GoetyArmour() {
    }

    /** The share (0 to 1) of a spell's cost the worn Feedback pieces of {@code wearer} save. */
    public static float discount(LivingEntity wearer) {
        int percent = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
            ItemStack worn = wearer.getItemBySlot(slot);
            if (!worn.isEmpty())
                percent += MaterialPerks.of(worn).getOrDefault(Material.Perk.SOUL_DISCOUNT, 0);
        }
        return percent / 100f;
    }
}

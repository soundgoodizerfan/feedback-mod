// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.item.ModularArmor;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Camo netting (spec 9.6, an exo addon on any piece): a loose mesh that breaks up the body's heat. A marker trait: the suit's thermal
 * scan ({@code ThermalScan}) shows a living thing at its ambient plus {@link #signatureMult} of how far its body heat stands from ambient,
 * and drops it when that falls under the scan's threshold. Each piece's netting multiplies in. Worn: counts once per piece.
 */
public final class CamoNetting implements ModularTrait {

    /** What {@code wearer}'s worn netting multiplies their thermal signature by: 1 with none. */
    public static float signatureMult(LivingEntity wearer) {
        float mult = 1f;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack piece = wearer.getItemBySlot(slot);
            if (!(piece.getItem() instanceof ModularArmor))
                continue;
            for (ModularTraits.Active a : ModularTraits.actives(piece))
                if (a.trait() instanceof CamoNetting)
                    mult *= a.params().get("signature_mult", 0.5f);
        }
        return mult;
    }
}

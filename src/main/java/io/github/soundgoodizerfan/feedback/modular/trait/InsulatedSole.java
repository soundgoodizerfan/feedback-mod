// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Insulated sole (spec 9.6, exo boots addon): a thick slab between foot and floor. Damage from a hot floor
 * (standing on a magma block, vanilla's {@code hot_floor} type) is cut to {@code floor_mult} of itself. Worn: counts once.
 */
public final class InsulatedSole implements ModularTrait {

    @Override
    public void onWornHurt(LivingIncomingDamageEvent event, LivingEntity wearer, ItemStack piece, Params params) {
        if (event.getSource().is(DamageTypes.HOT_FLOOR))
            event.setAmount(event.getAmount() * params.get("floor_mult", 0.0f));
    }
}

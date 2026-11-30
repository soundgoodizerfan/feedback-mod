// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;


import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.combat.RangedDispatch;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/**
 * The tower shield (spec 5.4). It guards <b>every angle</b> once raised (anything but a blow that
 * bypasses shields), and its face holds {@code capacity_mult} of what a plain one could. <b>Cost</b>: raised, it slows the bearer by {@code slow}
 * and every blow it takes wears it {@code wear_mult} times as much.
 */
public final class Bulwark implements ModularTrait {

    @Override
    public void onShieldBlock(LivingShieldBlockEvent event, LivingEntity blocker, ItemStack shield, Params params) {
        if (!blocker.isBlocking() || ModularStacks.broken(shield))
            return;
        if (!event.getDamageSource().is(DamageTypeTags.BYPASSES_SHIELD))
            event.setBlocked(true);
        if (!event.getBlocked())
            return;
        event.setBlockedDamage(Math.min(event.getOriginalBlockedDamage(), RangedDispatch.capacity(blocker, shield) * params.get("capacity_mult", 1.5f)));
        event.setShieldDamage(event.getBlockedDamage() * params.get("wear_mult", 1.5f));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack shield, int remaining, Params params) {
        if (!level.isClientSide)
            Burden.apply(user, params.get("slow", 0.25f));
    }
}

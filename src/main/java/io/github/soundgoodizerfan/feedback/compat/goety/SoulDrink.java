// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import io.github.soundgoodizerfan.feedback.modular.trait.ModularTrait;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Soul drink, the perk of dark alloy: a kill with the part raises the soul energy Goety gives for it by {@link #BONUS_SHARE}. Goety's
 * own tier gives 1.5 times by item identity, which a modular item never has; this is the same idea through the part's material. Where
 * Goety is absent {@link GoetyLink#soulGiven} reads 0 and nothing happens.
 */
public final class SoulDrink implements ModularTrait {

    /** Extra share of the victim's soul yield, STAND-IN: Goety's dark tier gives half again. */
    public static final float BONUS_SHARE = 0.5f;

    /** A machine head's blow that kills banks a poor share of the victim's souls in the Cursed Cage directly below the machine. */
    @Override
    public void onMachineStrike(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos at, LivingEntity target, Params params) {
        if (target.getHealth() > 0f && !target.isDeadOrDying())
            return;
        GoetyLink.cageBank(level.getBlockEntity(at.below()), Math.round(GoetyLink.soulGiven(target) * MACHINE_SHARE));
    }

    /** What a machine banks of the yield a hand would get: poor on purpose (no player is there to drink). */
    public static final float MACHINE_SHARE = 0.25f;

    @Override
    public void onKill(LivingDeathEvent event, LivingEntity attacker, ItemStack weapon, Params params) {
        if (attacker instanceof Player player && !player.level().isClientSide)
            GoetyLink.giveSouls(player, Math.round(GoetyLink.soulGiven(event.getEntity()) * BONUS_SHARE));
    }
}

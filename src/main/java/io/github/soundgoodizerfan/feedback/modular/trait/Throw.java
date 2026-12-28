// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.trait;

import io.github.soundgoodizerfan.feedback.modular.combat.Throwing;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Throwing a held weapon (spec 5.4): under the throw style a use winds up, release throws (the hafted tool holds it). The flight is
 * {@link Throwing}'s and {@link io.github.soundgoodizerfan.feedback.modular.combat.ThrownWeapon}'s; this
 * trait only says that the item is held out and thrown on release, and what that costs. Params:
 * {@code min_charge_ticks}, {@code full_charge_ticks}, and {@code wear}
 * (the blow is the weapon's damage times the energy it arrives with, so it falls with distance), {@code wear} per throw, {@code tumble} (end over
 * end rather than point first), {@code return} (a loyalty-style return rate). A trident-shaped weapon
 * throws the same way through {@code ModularSpear}, whatever its own trait is.
 */
public final class Throw implements ModularTrait {

    /** Ticks a wind-up can be held. */
    public static final int WINDUP = 72000;

    @Override
    public void releaseUsing(ItemStack weapon, Level level, LivingEntity user, int remaining, Params params) {
        if (user instanceof Player player)
            Throwing.release(weapon, level, player, WINDUP - remaining, params, 2);
    }
}

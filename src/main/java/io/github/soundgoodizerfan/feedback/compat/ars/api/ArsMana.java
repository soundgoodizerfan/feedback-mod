// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars.api;

import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;

import net.minecraft.world.entity.player.Player;

/**
 * The share of a player's Ars Nouveau mana pool that is full, for the ward gauge when Ars 'n Spells runs in {@code ars_primary} mode (the pool
 * that is real is then Ars's). Reflected into by {@code compat/irons/IronsCompat}; never loaded without Ars.
 *
 * <p>Taken from Ars Nouveau: {@code CapabilityRegistry.getMana} and {@code IManaCap.getCurrentMana/getMaxMana}. Rejected: everything else.
 */
public final class ArsMana {

    private ArsMana() {
    }

    /** Whether the player's Ars pool holds {@code mana}; takes it too when {@code take}. */
    public static boolean spend(Player player, double mana, boolean take) {
        var pool = CapabilityRegistry.getMana(player);
        if (pool == null || pool.getCurrentMana() < mana)
            return false;
        if (take)
            pool.removeMana(mana);
        return true;
    }

    /** Puts {@code mana} into the pool (negative takes), never past empty or full; returns the change made. */
    public static float add(Player player, float mana) {
        var pool = CapabilityRegistry.getMana(player);
        if (pool == null)
            return 0f;
        double before = pool.getCurrentMana();
        pool.setMana(Math.max(0d, Math.min(pool.getMaxMana(), before + mana)));
        return (float) (pool.getCurrentMana() - before);
    }

    public static float fill(Player player) {
        var mana = CapabilityRegistry.getMana(player);
        return mana == null || mana.getMaxMana() <= 0 ? 0f : (float) Math.min(1d, mana.getCurrentMana() / mana.getMaxMana());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.compat.irons.IronsCompat;

import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * The mana pool a ring or bangle cast may be paid from (config {@code useMana}): the one Ars 'n Spells prefers by its
 * {@code mana_unification_mode} ({@code ars_primary} bills Ars Nouveau, every other mode Iron's), else whichever of Iron's Spells and Ars
 * Nouveau is installed. Both are reached by method handle into {@code compat/irons/api} and {@code compat/ars/api}, which are compile-only against
 * their jars, so nothing here links either mod. The mode is read the way {@link IronsCompat} reads it, from Ars 'n Spells's config as text.
 */
public final class JewelMana {

    private static final String IRONS = "irons_spellbooks", ARS = "ars_nouveau";

    private static boolean resolved;
    private static MethodHandle ironsSpend, arsSpend, ironsAdd, arsAdd;

    private JewelMana() {
    }

    private static void resolve() {
        if (resolved)
            return;
        resolved = true;
        try {
            if (ModList.get().isLoaded(IRONS)) {
                Class<?> api = Class.forName("io.github.soundgoodizerfan.feedback.compat.irons.api.IronsApi");
                ironsSpend = MethodHandles.publicLookup().findStatic(api, "spend", MethodType.methodType(boolean.class, Player.class, float.class, boolean.class));
                ironsAdd = MethodHandles.publicLookup().findStatic(api, "add", MethodType.methodType(float.class, Player.class, float.class));
            }
            if (ModList.get().isLoaded(ARS)) {
                Class<?> api = Class.forName("io.github.soundgoodizerfan.feedback.compat.ars.api.ArsMana");
                arsSpend = MethodHandles.publicLookup().findStatic(api, "spend", MethodType.methodType(boolean.class, Player.class, double.class, boolean.class));
                arsAdd = MethodHandles.publicLookup().findStatic(api, "add", MethodType.methodType(float.class, Player.class, float.class));
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            Feedback.LOGGER.warn("jewel mana: a mana pool could not be reached ({})", e.toString());
        }
    }

    /** Whether the Ars pool is the one billed: Ars 'n Spells says {@code ars_primary}, or Ars is the only mana mod there is. */
    private static boolean arsFirst() {
        if (ironsSpend == null)
            return arsSpend != null;
        return arsSpend != null && ModList.get().isLoaded(IronsCompat.ANS) && IronsCompat.readMode().equals("ars_primary");
    }

    /** Whether a mana mod is installed to pay from. */
    public static boolean available() {
        resolve();
        return ironsSpend != null || arsSpend != null;
    }

    /** Whether the preferred pool holds {@code mana}; takes it too when {@code take}. False, and nothing taken, with no pool or less in it. Server side. */
    public static boolean spend(Player player, float mana, boolean take) {
        resolve();
        if (ironsSpend == null && arsSpend == null)
            return false;
        try {
            return arsFirst() ? (boolean) arsSpend.invoke(player, (double) mana, take) : (boolean) ironsSpend.invoke(player, mana, take);
        } catch (Throwable t) {
            Feedback.LOGGER.warn("jewel mana: the pool could not be billed ({})", t.toString());
            return false;
        }
    }

    /** Puts {@code mana} into the preferred pool (negative takes), within what it holds; returns the change made. Server side. */
    public static float add(Player player, float mana) {
        resolve();
        return change(arsFirst() ? arsAdd : ironsAdd, player, mana);
    }

    /** Empties every pool the player has. */
    public static void drain(Player player) {
        resolve();
        change(ironsAdd, player, -Float.MAX_VALUE);
        change(arsAdd, player, -Float.MAX_VALUE);
    }

    /** Fills the preferred pool. */
    public static void fill(Player player) {
        add(player, Float.MAX_VALUE);
    }

    private static float change(MethodHandle handle, Player player, float mana) {
        if (handle == null)
            return 0f;
        try {
            return (float) handle.invoke(player, mana);
        } catch (Throwable t) {
            Feedback.LOGGER.warn("jewel mana: the pool could not be changed ({})", t.toString());
            return 0f;
        }
    }
}

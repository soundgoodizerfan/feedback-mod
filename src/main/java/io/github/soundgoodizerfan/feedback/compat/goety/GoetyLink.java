// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.goety;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

/**
 * Goety by method handle: no Goety type appears in a signature, so Feedback loads and runs without the mod and without a compile
 * dependency on it (Goety is MIT apart from Vivideru's additions, which are not read; the port ships no published API jar). Every
 * call answers 0 / false / nothing when the mod is absent or a signature differs (one warning, then off).
 *
 * <p>Taken from Goety (MIT): the names and signatures of {@code SEHelper.getSoulGiven} and {@code increaseSouls}, {@code
 * LichdomHelper.isLich}, {@code CursedCageBlockEntity.getSouls / getItem / decreaseSouls} and {@code ITotem.increaseSouls},
 * and the Cursed Cage contract (consumers look one block down). Rejected: soul discount, soul repair, every Goety class on a Feedback
 * item, and any asset.
 */
public final class GoetyLink {

    public static final String MOD = "goety";

    private static final String CAGE = "com.Polarice3.Goety.common.blocks.entities.CursedCageBlockEntity";

    private static boolean tried;
    private static MethodHandle soulGiven, increaseSouls, isLich, cageSouls, cageItem, cageDecrease, totemIncrease, totemCurrent, totemMax;
    private static Class<?> cageClass;

    private GoetyLink() {
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD);
    }

    private static synchronized void bind() {
        if (tried)
            return;
        tried = true;
        if (!loaded())
            return;
        try {
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            Class<?> se = Class.forName("com.Polarice3.Goety.utils.SEHelper");
            soulGiven = l.findStatic(se, "getSoulGiven", MethodType.methodType(int.class, LivingEntity.class));
            increaseSouls = l.findStatic(se, "increaseSouls", MethodType.methodType(void.class, Player.class, int.class));
            isLich = l.findStatic(Class.forName("com.Polarice3.Goety.utils.LichdomHelper"), "isLich", MethodType.methodType(boolean.class, Player.class));
            cageClass = Class.forName(CAGE);
            cageSouls = l.findVirtual(cageClass, "getSouls", MethodType.methodType(int.class));
            cageItem = l.findVirtual(cageClass, "getItem", MethodType.methodType(ItemStack.class));
            cageDecrease = l.findVirtual(cageClass, "decreaseSouls", MethodType.methodType(void.class, int.class));
            Class<?> totem = Class.forName("com.Polarice3.Goety.api.items.magic.ITotem");
            totemIncrease = l.findStatic(totem, "increaseSouls", MethodType.methodType(void.class, ItemStack.class, int.class));
            totemCurrent = l.findStatic(totem, "currentSouls", MethodType.methodType(int.class, ItemStack.class));
            totemMax = l.findStatic(totem, "maximumSouls", MethodType.methodType(int.class, ItemStack.class));
        } catch (ReflectiveOperationException | LinkageError e) {
            Feedback.LOGGER.warn("Goety is present but its soul interface could not be bound: {}", e.toString());
            soulGiven = increaseSouls = isLich = cageSouls = cageItem = cageDecrease = totemIncrease = totemCurrent = totemMax = null;
        }
    }

    /** Whether {@code be} is a Cursed Cage. */
    public static boolean isCage(BlockEntity be) {
        bind();
        return be != null && cageClass != null && cageClass.isInstance(be);
    }

    /** Souls a Cursed Cage offers (its totem, or its linked Arca's owner): 0 when {@code be} is no cage. */
    public static int cageSouls(BlockEntity be) {
        if (!isCage(be) || cageSouls == null)
            return 0;
        try {
            return (int) cageSouls.invoke(be);
        } catch (Throwable t) {
            return 0;
        }
    }

    /** The most the totem in a Cursed Cage holds, 0 when it holds none (a cage linked to an Arca has no ceiling). */
    public static int cageMax(BlockEntity be) {
        if (!isCage(be) || cageItem == null || totemMax == null)
            return 0;
        try {
            return (int) totemMax.invoke((ItemStack) cageItem.invoke(be));
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Draws {@code souls} from a Cursed Cage without the robes' discount (the Cursed Cage's own method). */
    public static void cageDraw(BlockEntity be, int souls) {
        if (!isCage(be) || cageDecrease == null)
            return;
        try {
            cageDecrease.invoke(be, souls);
        } catch (Throwable t) {
            // a cage that cannot be drawn from gives nothing
        }
    }

    /** Puts {@code souls} into the totem a Cursed Cage holds (a linked Arca is the owner's and is never filled from here). */
    public static boolean cageBank(BlockEntity be, int souls) {
        if (!isCage(be) || cageItem == null || totemIncrease == null)
            return false;
        try {
            ItemStack held = (ItemStack) cageItem.invoke(be);
            if (held.isEmpty())
                return false;
            int before = (int) totemCurrent.invoke(held);
            totemIncrease.invoke(held, souls);
            if ((int) totemCurrent.invoke(held) == before)
                return false;
            be.setChanged();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** The souls Goety would give for killing {@code victim}. */
    public static int soulGiven(LivingEntity victim) {
        bind();
        if (soulGiven == null)
            return 0;
        try {
            return (int) soulGiven.invoke(victim);
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Gives {@code souls} to the player's soul energy, or to the totem they carry (Goety's own call, which posts its gain event). */
    public static void giveSouls(Player player, int souls) {
        bind();
        if (increaseSouls == null || souls <= 0)
            return;
        try {
            increaseSouls.invoke(player, souls);
        } catch (Throwable t) {
            // no souls given
        }
    }

    public static boolean isLich(Player player) {
        bind();
        if (isLich == null)
            return false;
        try {
            return (boolean) isLich.invoke(player);
        } catch (Throwable t) {
            return false;
        }
    }
}

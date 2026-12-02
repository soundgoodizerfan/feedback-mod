// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.ars;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The test behind {@code EnchantApparatusMixin}: whether the Enchanting Apparatus must refuse the catalyst it was given. It takes books, plain
 * or enchanted, and nothing else (a book is what a rite is made from; a tool carries attunements on its parts, never an enchantment). The
 * catalyst is read off Ars's recipe input record by a method handle, so no Ars type appears here.
 */
public final class ApparatusBooks {

    private static boolean ready;
    private static MethodHandle catalyst;

    private ApparatusBooks() {
    }

    /** Whether the apparatus's catalyst in {@code input} is not a book. An input that cannot be read is let through. */
    public static boolean refuses(Object input) {
        ItemStack stack = catalystOf(input);
        if (stack == null || stack.isEmpty() || stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK))
            return false;
        return true;
    }

    private static synchronized ItemStack catalystOf(Object input) {
        try {
            if (!ready) {
                ready = true;
                catalyst = MethodHandles.publicLookup().findVirtual(input.getClass(), "catalyst", MethodType.methodType(ItemStack.class))
                        .asType(MethodType.methodType(ItemStack.class, Object.class));
            }
            return catalyst == null ? null : (ItemStack) catalyst.invoke(input);
        } catch (Throwable t) {
            Feedback.LOGGER.warn("ars: the Enchanting Apparatus input could not be read ({}); its enchanting is left as Ars made it", t.toString());
            catalyst = null;
            return null;
        }
    }
}

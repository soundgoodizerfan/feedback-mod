// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * What the viewer tells a card while it draws: the slots it already made (a card's {@code draw} must not rebuild them every frame) and,
 * when the viewer cycles the slots on its own clock (JEI does), which stack each slot shows now, so text that follows a slot's stack
 * follows the one the player sees. Render thread only; the viewer sets it around one {@code draw} call.
 */
public final class CardDisplay {

    private static List<CardSlot> slots;
    private static List<ItemStack> shown;

    private CardDisplay() {
    }

    /** Runs {@code draw} with the viewer's slots and (optional) displayed stacks in place. */
    public static void with(List<CardSlot> viewerSlots, List<ItemStack> displayed, Runnable draw) {
        slots = viewerSlots;
        shown = displayed;
        try {
            draw.run();
        } finally {
            slots = null;
            shown = null;
        }
    }

    private static List<ItemStack> forced;

    /** The web wiki export shows each slot's stack for a cycle step it chooses; null goes back to what the viewer's slots show. */
    public static void force(List<ItemStack> stacks) {
        forced = stacks;
    }

    /** The stacks the export forces, or null. */
    public static List<ItemStack> forced() {
        return forced;
    }

    /** The slots of {@code card}: the viewer's, or freshly made when it set none. */
    public static List<CardSlot> slots(CardView card) {
        return slots != null ? slots : card.slots();
    }

    /** The stack slot {@code index} of {@code of} shows now. */
    public static ItemStack shown(List<CardSlot> of, int index) {
        if (shown != null && index < shown.size())
            return shown.get(index);
        return index < of.size() ? of.get(index).shownItem() : ItemStack.EMPTY;
    }
}

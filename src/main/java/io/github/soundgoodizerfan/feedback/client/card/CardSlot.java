// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * One slot of a card: where it sits (card pixels), what it cycles through (items, then fluids), and any extra tooltip lines. JEI draws
 * {@code fluidCapacity} is the amount (mB) a fluid here is drawn against, 0 for the viewer's default; JEI draws a small amount as a sliver without it.
 * {@code lookup} holds stacks the slot takes but does not show: a recipe lookup on one still finds the card.
 * JEI draws it as a recipe slot and the in-game guide as a cycling stack; neither is in this class.
 */
public record CardSlot(int x, int y, Role role, List<ItemStack> items, List<FluidStack> fluids, List<Component> tooltip, int fluidCapacity,
                       List<ItemStack> lookup) {

    public enum Role {
        INPUT, OUTPUT, CATALYST
    }

    public CardSlot(int x, int y, Role role, List<ItemStack> items) {
        this(x, y, role, items, List.of(), List.of(), 0, List.of());
    }

    public CardSlot(int x, int y, Role role, List<ItemStack> items, List<FluidStack> fluids, List<Component> tooltip) {
        this(x, y, role, items, fluids, tooltip, 0, List.of());
    }

    /** The stack on show now: slots holding several cycle through them every two seconds. */
    public ItemStack shownItem() {
        return items.isEmpty() ? ItemStack.EMPTY : items.get(items.size() <= 1 ? 0 : (int) (System.currentTimeMillis() / 2000 % items.size()));
    }

    public boolean isEmpty() {
        return items.isEmpty() && fluids.isEmpty();
    }
}

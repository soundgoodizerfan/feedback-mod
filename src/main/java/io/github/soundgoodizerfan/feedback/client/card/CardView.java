// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A recipe or reference card as the player reads it, with no recipe browser in it: its size, the slots it holds and everything drawn
 * around them. One implementation per card kind serves JEI ({@code compat/jei/ViewCategory}) and the in-game guide
 * ({@code client/guide}), so the wording and the instrument-rule text cannot drift between them. Slots are asked for when the card is
 * shown, never at construction, because materials arrive after the recipe browser starts.
 */
public interface CardView {

    int width();

    int height();

    /** The bottom of a slot's frame under its y, plus a pixel of margin. */
    int SLOT_END = 18;

    /**
     * The y where this card's drawing really ends (slots, chips, rows, a reserved reach block), from the same layout math as
     * {@link #draw}. A JEI category is as tall as its tallest card's content; {@link #height()} stays the fixed guess the guide may use.
     */
    default int contentHeight() {
        return height();
    }

    /** Slots, in card pixels. */
    List<CardSlot> slots();

    /** Everything but the slots and their frames, in card pixels with the origin at the card's top left. */
    void draw(GuiGraphics graphics, int mouseX, int mouseY);

    /** Tooltip lines for a point of the card that is not a slot (card pixels), or none. */
    default List<Component> tooltipAt(int mouseX, int mouseY) {
        return List.of();
    }

    /** The area (x, y, width, height in card pixels) the wheel scrolls, or null when the card has nothing to scroll. */
    default int[] scrollArea() {
        return null;
    }

    /** Moves the scrolled area by {@code direction} lines (positive is down); true when it did. */
    default boolean scrolled(int direction) {
        return false;
    }

    /** The card's own name, for a heading above it (the category title). */
    Component heading();

    /** True when an output slot of this card holds {@code item}. */
    default boolean makes(Item item) {
        for (CardSlot slot : slots())
            if (slot.role() == CardSlot.Role.OUTPUT && holds(slot, item))
                return true;
        return false;
    }

    /** True when any slot of this card holds {@code item}. */
    default boolean involves(Item item) {
        for (CardSlot slot : slots())
            if (holds(slot, item))
                return true;
        return false;
    }

    private static boolean holds(CardSlot slot, Item item) {
        for (ItemStack stack : slot.items())
            if (stack.is(item))
                return true;
        return false;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;

/** Chips laid left to right from a start point, wrapping at the card's width: a card's row of figures without a coordinate per chip. */
public final class CardFlow {

    public static final int LINE = 10, GAP = 8;

    private final List<CardChip> out = new ArrayList<>();
    private final int width, left;
    private int x, y;

    public CardFlow(int left, int y, int width) {
        this.left = left;
        this.x = left;
        this.y = y;
        this.width = width;
    }

    /** Leaves {@code pixels} of room (for something the card draws itself) before the next chip. */
    public CardFlow skip(int pixels) {
        x += pixels;
        return this;
    }

    /** A glyph, a value and its unit; {@code unitKey} is the lang key of the unit's hover, or null. */
    public CardFlow add(CardChip.Glyph glyph, String text, String unit, List<Component> hover, String unitKey) {
        List<Component> unitHover = unitKey == null ? List.of() : List.of(Component.translatable(unitKey));
        CardChip chip = CardChip.prefix(glyph, x, y, text, unit, hover, unitHover);
        if (x > left && x + chip.width() > width) {
            x = left;
            y += LINE;
            chip = CardChip.prefix(glyph, x, y, text, unit, hover, unitHover);
        }
        out.add(chip);
        x += chip.width() + GAP;
        return this;
    }

    public CardFlow add(CardChip.Glyph glyph, String text, String unit, Component hover, String unitKey) {
        return add(glyph, text, unit, List.of(hover), unitKey);
    }

    /** A lone glyph. */
    public CardFlow icon(CardChip.Glyph glyph, Component hover) {
        return add(glyph, "", "", List.of(hover), null);
    }

    public List<CardChip> chips() {
        return out;
    }

    /** The y of the line the next chip would go on. */
    public int y() {
        return y;
    }

    /** The first y under everything placed. */
    public int end() {
        return out.isEmpty() && x == left ? y : y + LINE;
    }
}

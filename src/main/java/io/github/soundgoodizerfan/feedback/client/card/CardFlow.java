// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;

/**
 * Chips stacked top to bottom from a start point, one to a line; a column holds {@link #rows} chips and the next chip starts the next
 * column to its right: a card's figures without a coordinate per chip.
 */
public final class CardFlow {

    public static final int LINE = 10, GAP = 8;

    private final List<CardChip> out = new ArrayList<>();
    private int rows = 3, top, colX, colWidth, row, used;
    private int x;

    public CardFlow(int left, int y, int width) {
        this.colX = left;
        this.x = left;
        this.top = y;
    }

    /** Chips to a column before the next column starts. */
    public CardFlow rows(int rows) {
        this.rows = Math.max(1, rows);
        return this;
    }

    /** Leaves {@code pixels} of room (for something the card draws itself) before the first chip. */
    public CardFlow skip(int pixels) {
        colX += pixels;
        x = colX;
        return this;
    }

    /** Moves the start down to {@code y}, when nothing is placed yet. */
    public CardFlow moveTo(int y) {
        if (out.isEmpty())
            top = y;
        return this;
    }

    /** A glyph, a value and its unit; {@code unitKey} is the lang key of the unit's hover, or null. */
    public CardFlow add(CardChip.Glyph glyph, String text, String unit, List<Component> hover, String unitKey) {
        return addWith(glyph, text, unit, hover, unitKey == null ? List.of() : List.of(Component.translatable(unitKey)));
    }

    /** As {@link #add} with the unit's hover given whole (a unit whose words carry figures). */
    public CardFlow addWith(CardChip.Glyph glyph, String text, String unit, List<Component> hover, List<Component> unitHover) {
        if (row >= rows) {
            colX += colWidth + GAP;
            x = colX;
            colWidth = 0;
            row = 0;
        }
        CardChip chip = CardChip.prefix(glyph, x, top + row * LINE, text, unit, hover, unitHover);
        out.add(chip);
        colWidth = Math.max(colWidth, chip.width());
        row++;
        used = Math.max(used, row);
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

    /** The first y under everything placed. */
    public int end() {
        return top + used * LINE;
    }
}

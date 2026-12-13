// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.Font;

/**
 * A character grid: everything a terminal program draws is a character in a cell, as in a real TUI or CLI, never a sprite, an icon or a
 * rectangle that is not text. A cell is {@link #CW} by {@link #CH} pixels; a character is centred in its cell so columns line up in the
 * game's proportional font. Inverse video (a status bar, the cursor) is a cell filled with the ink and its character in the glass colour.
 * Window-local like {@link Ui}; the Terminal and the editor draw through it.
 */
final class TermGrid {

    static final int CW = 6, CH = 9;

    private TermGrid() {
    }

    static int cols(Ui ui) {
        return Math.max(1, ui.w() / CW);
    }

    static int rows(Ui ui) {
        return Math.max(1, ui.h() / CH);
    }

    /** Draws {@code s} along a row from {@code col}, one cell per character. */
    static void put(Ui ui, int col, int row, String s, int colour) {
        Font font = ui.font();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ')
                continue;
            String t = String.valueOf(c);
            ui.text((col + i) * CW + (CW - font.width(t)) / 2, row * CH + 1, t, colour);
        }
    }

    /** Inverse video: {@code s} in the glass colour on a field of ink. */
    static void inverse(Ui ui, int col, int row, String s, int ink, int glass) {
        ui.fill(col * CW, row * CH, s.length() * CW, CH, ink);
        put(ui, col, row, s, glass);
    }

    /** The cursor: a block of ink over cell ({@code col}, {@code row}), with the character under it in the glass colour. */
    static void cursor(Ui ui, int col, int row, char under, int ink, int glass) {
        inverse(ui, col, row, String.valueOf(under), ink, glass);
    }

    /** {@code text} cut into rows of at most {@code cols} characters; an empty text is one empty row. */
    static List<String> wrap(String text, int cols) {
        List<String> out = new ArrayList<>();
        for (String line : text.split("\n", -1)) {
            if (line.isEmpty())
                out.add("");
            for (int i = 0; i < line.length(); i += cols)
                out.add(line.substring(i, Math.min(line.length(), i + cols)));
        }
        return out;
    }
}

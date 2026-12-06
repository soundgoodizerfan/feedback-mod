// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Text a JEI card shares: a label and its value on one row, whatever the words are. */
public final class CardText {

    private static final int GAP = 6;

    private CardText() {
    }

    /** The height of one wrapped line. */
    public static final int LINE = 10;

    /** A right-pointing arrow {@code length} pixels long whose shaft is on row {@code y}. */
    public static void arrow(GuiGraphics graphics, int x, int y, int length) {
        graphics.fill(x, y, x + length, y + 1, 0xFF262626);
        graphics.fill(x + length - 3, y - 2, x + length - 2, y + 3, 0xFF262626);
        graphics.fill(x + length - 2, y - 1, x + length - 1, y + 2, 0xFF262626);
        graphics.fill(x + length - 1, y, x + length, y + 1, 0xFF262626);
    }

    /** A left-pointing arrow {@code length} pixels long whose shaft is on row {@code y}. */
    public static void arrowLeft(GuiGraphics graphics, int x, int y, int length) {
        graphics.fill(x, y, x + length, y + 1, 0xFF262626);
        graphics.fill(x + 1, y - 2, x + 2, y + 3, 0xFF262626);
        graphics.fill(x + 2, y - 1, x + 3, y + 2, 0xFF262626);
    }

    /** A card's heading on one line, drawn smaller when its words are wider than {@code width}. */
    public static void title(GuiGraphics graphics, Font font, String text, int x, int y, int width, int colour) {
        float scale = Math.min(1f, width / (float) Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + (1f - scale) * 4f, 0f);
        graphics.pose().scale(scale, scale, 1f);
        graphics.drawString(font, text, 0, 0, colour, false);
        graphics.pose().popPose();
    }

    /** Words wrapped to {@code width} from {@code y} down; the y the next line goes at. */
    public static int wrap(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int colour) {
        // a null graphics only measures
        for (var line : font.split(text, width)) {
            if (graphics != null)
                graphics.drawString(font, line, x, y, colour, false);
            y += LINE;
        }
        return y;
    }

    /**
     * A label at {@code labelX} and its value right-aligned to the card's edge ({@code width}), so neither runs into the other however long the
     * label is. If both cannot fit side by side the value goes on a second line under the label. Returns the lines used (1 or 2); a card whose
     * rows are stacked adds that many row heights.
     */
    public static int row(GuiGraphics graphics, Font font, int width, int labelX, int y, Component label, String value, int labelColour, int valueColour) {
        return row(graphics, font, width, labelX, y, label, value, labelColour, valueColour, true);
    }

    /**
     * As above; with {@code wrap} false the row stays one line whatever the words are: the value is cut with an ellipsis to the room the label leaves
     * (for a card whose rows sit at fixed heights beside slots, where a slot's tooltip carries the full name).
     */
    public static int row(GuiGraphics graphics, Font font, int width, int labelX, int y, Component label, String value, int labelColour, int valueColour, boolean wrap) {
        if (!wrap) {
            graphics.drawString(font, label.getString(), labelX, y, labelColour, false);
            int room = width - 1 - labelX - font.width(label.getString()) - GAP;
            String shown = font.width(value) <= room ? value : font.plainSubstrByWidth(value, Math.max(0, room - font.width("..."))) + "...";
            graphics.drawString(font, shown, width - 1 - font.width(shown), y, valueColour, false);
            return 1;
        }
        int valueWidth = font.width(value), labelWidth = font.width(label.getString());
        boolean sideBySide = labelX + labelWidth + GAP + valueWidth <= width - 1;
        String text = label.getString();
        int room = width - 1 - labelX;
        if (labelWidth > room)
            text = font.plainSubstrByWidth(text, Math.max(0, room - font.width("..."))) + "...";
        graphics.drawString(font, text, labelX, y, labelColour, false);
        String shown = value;
        if (valueWidth > width - 1 - labelX)
            shown = font.plainSubstrByWidth(value, width - 1 - labelX - font.width("...")) + "...";
        graphics.drawString(font, shown, width - 1 - font.width(shown), sideBySide ? y : y + 9, valueColour, false);
        return sideBySide ? 1 : 2;
    }
}

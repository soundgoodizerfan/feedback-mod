// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * A 4x4 glyph with a hover: the card's gold-standard label. Two forms. A prefix chip stands before a value or short word
 * ({@link #prefix}); a corner badge sits on a slot ({@link #badge}). The glyph is drawn at twice its size (8 card pixels, a line of text).
 * Hovering the glyph or its text says what it means; the unit after a number has a hover of its own, so "St" or "Tu" can say what it
 * measures. A card holds its chips as plain data and asks them to draw and to answer {@code tooltipAt}.
 */
public record CardChip(Glyph glyph, int x, int y, String text, String unit, List<Component> hover, List<Component> unitHover) {

    /** The glyph set; the order is the order of the cells in {@code textures/gui/card_chips.png} (8 to a row). */
    public enum Glyph {
        THERMOMETER, CLOCK, HAMMER, AXE, SAW, FILE, DRILL, BOOK, BLUEPRINT, FLAME, SNOWFLAKE, ANVIL, WRENCH, SOLDERING_IRON, GAUGE, WEIGHT,
        COIN, STAR, LOCK, CELL, OPTIONAL, TABLE, MAGNET, BULLET, XP, CHEST, SKULL, DROP, LEAF, FLASK, SPARK, EYE, GLOBE
    }

    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath("feedback", "textures/gui/card_chips.png");
    private static final int SIZE = 8, COLUMNS = 8, SHEET_W = 32, SHEET_H = 20, TEXT_COLOUR = 0xFF262626;

    /** A glyph then a value (and its unit): {@code prefix(Glyph.THERMOMETER, 1, 20, "217-280", "Tu", hover, unitHover)}. */
    public static CardChip prefix(Glyph glyph, int x, int y, String text, String unit, List<Component> hover, List<Component> unitHover) {
        return new CardChip(glyph, x, y, text, unit, hover, unitHover);
    }

    /** A glyph with no text, for a slot corner or a lone symbol. */
    public static CardChip icon(Glyph glyph, int x, int y, List<Component> hover) {
        return new CardChip(glyph, x, y, "", "", hover, List.of());
    }

    /**
     * A badge beside the 16 by 16 slot whose top left is {@code slotX, slotY}: just right of its frame, so the slot's own hover (which wins
     * over the card's) never covers it. A card leaves the 9 pixels free.
     */
    public static CardChip badge(Glyph glyph, int slotX, int slotY, List<Component> hover) {
        return icon(glyph, slotX + 18, slotY + 4, hover);
    }

    private int textX() {
        return x + SIZE + 2;
    }

    private int unitX(Font font) {
        return textX() + font.width(text) + (text.isEmpty() ? 0 : 2);
    }

    /** Draws the glyph (above any slot item: a badge sits over the stack) and its text and unit. */
    public void draw(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        graphics.pose().pushPose();
        graphics.pose().translate(0f, 0f, 300f);
        graphics.blit(ATLAS, x, y, SIZE, SIZE, glyph.ordinal() % COLUMNS * 4, glyph.ordinal() / COLUMNS * 4, 4, 4, SHEET_W, SHEET_H);
        graphics.pose().popPose();
        if (!text.isEmpty())
            graphics.drawString(font, text, textX(), y, TEXT_COLOUR, false);
        if (!unit.isEmpty())
            graphics.drawString(font, unit, unitX(font), y, 0xFF7A7A7A, false);
    }

    /** The first y under every chip (a chip is a line of text, 9 high); 0 for none. */
    public static int bottom(List<CardChip> chips) {
        int bottom = 0;
        for (CardChip chip : chips)
            bottom = Math.max(bottom, chip.y + SIZE + 1);
        return bottom;
    }

    /** The width the chip takes, glyph and words. */
    public int width() {
        Font font = Minecraft.getInstance().font;
        if (text.isEmpty() && unit.isEmpty())
            return SIZE;
        return unitX(font) - x + (unit.isEmpty() ? 0 : font.width(unit));
    }

    /** The hover for a point, or empty when it is not over the chip; the unit's own words win over the unit's share of the chip. */
    public List<Component> hoverAt(int mouseX, int mouseY) {
        if (mouseY < y - 1 || mouseY > y + SIZE || mouseX < x - 1 || mouseX > x + width())
            return List.of();
        if (!unit.isEmpty() && !unitHover.isEmpty() && mouseX >= unitX(Minecraft.getInstance().font))
            return unitHover;
        return hover;
    }

    /** The first chip's hover under the pointer. */
    public static List<Component> hover(List<CardChip> chips, int mouseX, int mouseY) {
        for (CardChip chip : chips) {
            List<Component> h = chip.hoverAt(mouseX, mouseY);
            if (!h.isEmpty())
                return h;
        }
        return List.of();
    }

    public static void drawAll(GuiGraphics graphics, List<CardChip> chips) {
        for (CardChip chip : chips)
            chip.draw(graphics);
    }
}

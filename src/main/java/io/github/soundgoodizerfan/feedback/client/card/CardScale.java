// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A horizontal strip a figure sits on: vanilla anchor ticks (wood, stone, iron, diamond; campfire, lava), a value mark or a band (the
 * good-joint window), red limit marks, and the number printed beside the strip. The strip is logarithmic when the loaded values span more
 * than 10 to 1 ({@link #auto}) and linear otherwise; its ends come from the loaded materials, so a new mod's material widens the bar.
 * Hovering the strip gives the number and anchor words; hovering a tick or mark gives its own.
 */
public record CardScale(int x, int y, int width, float min, float max, boolean log, List<Mark> ticks, List<Mark> limits,
        float bandLow, float bandHigh, float value, String number, String unit, List<Component> hover, List<Component> unitHover) {

    /** A named point on the strip: a vanilla anchor or a limit. */
    public record Mark(float at, Component name) {
    }

    public static final int HEIGHT = 6, NUMBER_GAP = 3;
    private static final int TRACK = 0xFF8B8B8B, TICK = 0xFF373737, BAND = 0xFF3CA850, LIMIT = 0xFFC83A2C, VALUE = 0xFF1A1A1A;

    /** The ruling's rule: log when the loaded values span more than 10 to 1. */
    public static boolean spansTenFold(float min, float max) {
        return min > 0f && max / min > 10f;
    }

    /** A scale over {@code min}..{@code max} that picks log or linear by the ten-to-one rule; ends are widened to hold the anchors and the value. */
    public static CardScale auto(int x, int y, int width, float min, float max, List<Mark> ticks, float value, String number, String unit,
            List<Component> hover, List<Component> unitHover) {
        float lo = Float.isNaN(value) ? min : Math.min(min, value), hi = Float.isNaN(value) ? max : Math.max(max, value);
        for (Mark t : ticks) {
            lo = Math.min(lo, t.at());
            hi = Math.max(hi, t.at());
        }
        if (hi <= lo)
            hi = lo + 1f;
        return new CardScale(x, y, width, lo, hi, spansTenFold(lo, hi), ticks, List.of(), Float.NaN, Float.NaN, value, number, unit, hover, unitHover);
    }

    /** The same scale with a good window and limit marks (a temperature strip for a solder); the ends widen to hold them. */
    public CardScale withBand(float low, float high, List<Mark> marks) {
        float lo = Math.min(min, Math.min(low, marks.stream().map(Mark::at).min(Float::compare).orElse(low)));
        float hi = Math.max(max, Math.max(high, marks.stream().map(Mark::at).max(Float::compare).orElse(high)));
        return new CardScale(x, y, width, lo, hi, spansTenFold(lo, hi), ticks, marks, low, high, value, number, unit, hover, unitHover);
    }

    /** The same strip on a linear axis, for a figure that is already a log scale or a share (pH, a 0 to 1 resistance). */
    public CardScale linear() {
        return new CardScale(x, y, width, min, max, false, ticks, limits, bandLow, bandHigh, value, number, unit, hover, unitHover);
    }

    private int px(float v) {
        float t = log ? (float) (Math.log(Math.max(v, min)) - Math.log(min)) / (float) (Math.log(max) - Math.log(min)) : (v - min) / (max - min);
        return x + Math.round(Math.max(0f, Math.min(1f, t)) * (width - 1));
    }

    public void draw(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        graphics.fill(x, y + 2, x + width, y + 4, TRACK);
        if (!Float.isNaN(bandLow))
            graphics.fill(px(bandLow), y + 1, px(bandHigh) + 1, y + 5, BAND);
        for (Mark t : ticks)
            graphics.fill(px(t.at()), y, px(t.at()) + 1, y + HEIGHT, TICK);
        for (Mark m : limits)
            graphics.fill(px(m.at()), y - 1, px(m.at()) + 1, y + HEIGHT + 1, LIMIT);
        if (!Float.isNaN(value) && Float.isNaN(bandLow))
            graphics.fill(px(value) - 1, y - 1, px(value) + 1, y + HEIGHT + 1, VALUE);
        graphics.drawString(font, number, x + width + NUMBER_GAP, y - 1, 0xFF262626, false);
        if (!unit.isEmpty())
            graphics.drawString(font, unit, x + width + NUMBER_GAP + font.width(number) + 2, y - 1, 0xFF7A7A7A, false);
    }

    /** The hover for a point (card pixels), or empty. */
    public List<Component> hoverAt(int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        if (mouseY < y - 2 || mouseY > y + HEIGHT + 2)
            return List.of();
        int numberX = x + width + NUMBER_GAP, unitX = numberX + font.width(number) + 2;
        if (!unit.isEmpty() && !unitHover.isEmpty() && mouseX >= unitX && mouseX <= unitX + font.width(unit))
            return unitHover;
        if (mouseX < x - 1 || mouseX > unitX + (unit.isEmpty() ? 0 : font.width(unit)))
            return List.of();
        for (Mark m : limits)
            if (Math.abs(mouseX - px(m.at())) <= 1)
                return List.of(m.name());
        for (Mark t : ticks)
            if (Math.abs(mouseX - px(t.at())) <= 1)
                return List.of(t.name());
        return hover;
    }

    public static List<Component> hover(List<CardScale> scales, int mouseX, int mouseY) {
        for (CardScale s : scales) {
            List<Component> h = s.hoverAt(mouseX, mouseY);
            if (!h.isEmpty())
                return h;
        }
        return List.of();
    }
}

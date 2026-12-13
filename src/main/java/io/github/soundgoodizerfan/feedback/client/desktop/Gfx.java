// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The shapes a themed Desktop is made of that {@code GuiGraphics} does not draw: rounded rectangles (the corners are stepped pixels,
 * which is the right look at this scale: 2 to 4 px stands for the 8 to 16 px radii of a real desktop), discs, gradients inside a rounded
 * shape and a soft shadow made of stacked translucent shapes. All colours are ARGB.
 */
final class Gfx {

    private Gfx() {
    }

    // --- two-tone: a screen without the Colour Screen draws the same shapes with every colour mapped onto its plate-to-ink ramp ---------

    private static boolean mono;
    private static int plateRgb, inkRgb;
    private static float inkLum = 1f;

    /** Sets how everything drawn through {@code Gfx} is coloured this frame: as it is on a colour skin, or mapped to {@code skin}'s two tones. */
    static void tone(GuiSkin skin) {
        mono = !skin.colour();
        plateRgb = skin.plate();
        inkRgb = skin.ink();
        inkLum = Math.max(0.2f, lum(skin.ink()));
    }

    private static float lum(int c) {
        return ((c >> 16 & 0xFF) * 299 + (c >> 8 & 0xFF) * 587 + (c & 0xFF) * 114) / 255000f;
    }

    /** {@code c} as drawn now: unchanged on a colour screen, else the point on the plate-to-ink ramp as bright as {@code c} is. */
    static int map(int c) {
        if (!mono)
            return c;
        float t = Math.min(1f, lum(c) / inkLum);
        return (c & 0xFF000000) | (lerp(plateRgb, inkRgb, t) & 0x00FFFFFF);
    }

    static void fill(GuiGraphics g, int x0, int y0, int x1, int y1, int colour) {
        g.fill(x0, y0, x1, y1, map(colour));
    }

    static void gradient(GuiGraphics g, int x0, int y0, int x1, int y1, int from, int to) {
        g.fillGradient(x0, y0, x1, y1, map(from), map(to));
    }

    static void outline(GuiGraphics g, int x, int y, int w, int h, int colour) {
        g.renderOutline(x, y, w, h, map(colour));
    }

    static int text(GuiGraphics g, Font font, String text, int x, int y, int colour, boolean shadow) {
        return g.drawString(font, text, x, y, map(colour), shadow);
    }

    static int text(GuiGraphics g, Font font, Component text, int x, int y, int colour, boolean shadow) {
        return g.drawString(font, text, x, y, map(colour), shadow);
    }

    static void glyph(GuiGraphics g, Glyph glyph, int x, int y, int colour) {
        glyph.draw(g, x, y, map(colour));
    }

    /** {@code a} toward {@code b} by {@code t} (0 to 1), per channel including alpha. */
    static int lerp(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8)
            out |= Math.round(((a >>> shift) & 0xFF) * (1 - t) + ((b >>> shift) & 0xFF) * t) << shift;
        return out;
    }

    /** True when {@code colour} is nearer black than white (by perceived brightness). */
    static boolean dark(int colour) {
        return ((colour >> 16 & 0xFF) * 299 + (colour >> 8 & 0xFF) * 587 + (colour & 0xFF) * 114) / 1000 < 128;
    }

    static int alpha(int colour, int a) {
        return (colour & 0x00FFFFFF) | (a << 24);
    }

    /** How far in from the edge a rounded rectangle of radius {@code r} starts on its {@code i}th row from a top or bottom edge. */
    private static int inset(int r, int i) {
        if (i >= r)
            return 0;
        double dy = r - i - 0.5;
        return r - (int) Math.round(Math.sqrt(r * r - dy * dy));
    }

    /** A filled rectangle with rounded corners. */
    static void roundRect(GuiGraphics g, int x, int y, int w, int h, int r, int colour) {
        roundGradient(g, x, y, w, h, r, colour, colour);
    }

    /** A rounded rectangle shaded from {@code top} at its first row to {@code bottom} at its last. */
    static void roundGradient(GuiGraphics g, int x, int y, int w, int h, int r, int top, int bottom) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int edge = i < r ? inset(r, i) : h - 1 - i < r ? inset(r, h - 1 - i) : 0;
            int colour = top == bottom ? top : lerp(top, bottom, h <= 1 ? 0 : i / (float) (h - 1));
            fill(g, x + edge, y + i, x + w - edge, y + i + 1, colour);
        }
    }

    /** The one-pixel outline of a rounded rectangle. */
    static void roundOutline(GuiGraphics g, int x, int y, int w, int h, int r, int colour) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        fill(g, x + r, y, x + w - r, y + 1, colour);
        fill(g, x + r, y + h - 1, x + w - r, y + h, colour);
        fill(g, x, y + r, x + 1, y + h - r, colour);
        fill(g, x + w - 1, y + r, x + w, y + h - r, colour);
        for (int i = 0; i < r; i++) {
            int a = inset(r, i), b = i == 0 ? r : inset(r, i - 1);
            int run = Math.max(b, a + 1);
            fill(g, x + a, y + i, x + run, y + i + 1, colour);
            fill(g, x + w - run, y + i, x + w - a, y + i + 1, colour);
            fill(g, x + a, y + h - 1 - i, x + run, y + h - i, colour);
            fill(g, x + w - run, y + h - 1 - i, x + w - a, y + h - i, colour);
        }
    }

    /** A disc of radius {@code r} centred on (cx, cy). */
    static void disc(GuiGraphics g, int cx, int cy, int r, int colour) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.floor(Math.sqrt((r + 0.5) * (r + 0.5) - dy * dy));
            fill(g, cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, colour);
        }
    }

    /**
     * A soft shadow under a rounded rectangle: {@code spread} translucent rings, each a little bigger and fainter than the last, nudged
     * down by one pixel. Draw it before the shape.
     */
    static void shadow(GuiGraphics g, int x, int y, int w, int h, int r, int spread, int strength) {
        for (int k = spread; k >= 1; k--)
            roundRect(g, x - k, y - k + 1, w + 2 * k, h + 2 * k, r + k, alpha(0x000000, Math.max(1, strength * (spread - k + 1) / spread)));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The four boot-splash logos, each the structure of the product it imitates with its subject swapped for ours (never the real mark, letter
 * or colours): a kobold's three-clawed print for GNOME's footprint, KDE's blue rounded gear with a plaster where the K is, a red-and-gold
 * apple glazed with honey in place of Apple's bite, and a brass ship's porthole with four coloured panes for Windows' flag. All are plain
 * fills about 36 px square, centred on the point given; {@code a} is the alpha (0 to 255) a fading splash draws them at.
 */
final class Logos {

    private Logos() {
    }

    private static void fill(GuiGraphics g, int cx, int cy, int x0, int y0, int x1, int y1, int colour) {
        Gfx.fill(g, cx + x0, cy + y0, cx + x1, cy + y1, colour);
    }

    /** A three-clawed print: a rounded heel pad and three narrow toes with a claw tip each, in {@code ink} on a ground of {@code bg}. */
    static void kobold(GuiGraphics g, int cx, int cy, int a, int ink, int bg) {
        int c = Gfx.alpha(ink, a);
        Gfx.disc(g, cx - 5, cy + 9, 6, c);
        Gfx.disc(g, cx + 5, cy + 9, 6, c);
        fill(g, cx, cy, -5, 3, 5, 15, c);
        Gfx.disc(g, cx, cy + 8, 8, c);
        fill(g, cx, cy, -10, 3, 10, 5, Gfx.alpha(bg, a));
        int[][] toes = {{-10, -4}, {0, -9}, {10, -4}};
        for (int[] t : toes) {
            Gfx.roundRect(g, cx + t[0] - 2, cy + t[1], 5, 9, 2, c);
            fill(g, cx, cy, t[0] - 1, t[1] - 3, t[0] + 2, t[1], c);
            fill(g, cx, cy, t[0], t[1] - 5, t[0] + 1, t[1] - 3, c);
        }
    }

    /** A blue rounded square with a white gear ring and a plaster across it where a letter would be. */
    static void plaster(GuiGraphics g, int cx, int cy, int a, int blue) {
        int white = Gfx.alpha(0xFFFFFFFF, a);
        Gfx.roundRect(g, cx - 18, cy - 18, 36, 36, 8, Gfx.alpha(blue, a));
        Gfx.disc(g, cx, cy, 12, white);
        Gfx.disc(g, cx, cy, 8, Gfx.alpha(blue, a));
        for (int k = 0; k < 8; k++)
            Gfx.disc(g, cx + (int) Math.round(Math.cos(k * Math.PI / 4) * 12.5), cy + (int) Math.round(Math.sin(k * Math.PI / 4) * 12.5), 2, white);
        int tan = Gfx.alpha(0xFFF2D9B0, a), dark = Gfx.alpha(0xFFE6BF8A, a), dot = Gfx.alpha(0xFFC9A06C, a);
        for (int t = -14; t <= 14; t++)
            Gfx.disc(g, cx + t, cy - t, 3, tan);
        for (int t = -4; t <= 4; t++)
            Gfx.disc(g, cx + t, cy - t, 3, dark);
        for (int t : new int[] {-10, -8, 8, 10})
            fill(g, cx, cy, t, -t, t + 1, -t + 1, dot);
    }

    private static boolean inApple(int x, int y) {
        int[][] lobes = {{-5, -3, 8}, {5, -3, 8}, {-3, 3, 9}, {3, 3, 9}};
        for (int[] l : lobes)
            if ((x - l[0]) * (x - l[0]) + (y - l[1]) * (y - l[1]) <= (l[2] + 0.5) * (l[2] + 0.5))
                return true;
        return false;
    }

    /** A red apple glazed gold down its left side with a wavy edge and one drip, with a stem and a leaf. */
    static void apple(GuiGraphics g, int cx, int cy, int a) {
        int red = Gfx.alpha(0xFFE04532, a), gold = Gfx.alpha(0xFFF2B01E, a);
        Gfx.disc(g, cx - 5, cy - 3, 8, red);
        Gfx.disc(g, cx + 5, cy - 3, 8, red);
        Gfx.disc(g, cx - 3, cy + 3, 9, red);
        Gfx.disc(g, cx + 3, cy + 3, 9, red);
        fill(g, cx, cy, -1, -11, 1, -8, Gfx.alpha(0xFF000000, a));
        for (int y = -10; y < 9; y++) {
            int edge = -1 + (int) Math.round(2 * Math.sin(y * 0.6));
            for (int x = -12; x < edge; x++)
                if (inApple(x, y))
                    fill(g, cx, cy, x, y, x + 1, y + 1, gold);
        }
        fill(g, cx, cy, -4, 8, -1, 12, gold);
        Gfx.disc(g, cx - 3, cy + 12, 2, gold);
        fill(g, cx, cy, -8, -6, -6, -1, Gfx.alpha(0xFFFFFFFF, a));
        fill(g, cx, cy, 0, -19, 1, -11, Gfx.alpha(0xFF6B4A2B, a));
        Gfx.roundRect(g, cx + 1, cy - 19, 8, 4, 2, Gfx.alpha(0xFF5FB04A, a));
    }

    /** A brass porthole with rivets and a cross-shaped frame over four coloured panes. */
    static void porthole(GuiGraphics g, int cx, int cy, int a) {
        Gfx.disc(g, cx, cy, 17, Gfx.alpha(0xFF8A6422, a));
        Gfx.disc(g, cx, cy, 16, Gfx.alpha(0xFFC8963C, a));
        Gfx.disc(g, cx, cy, 12, Gfx.alpha(0xFF6B4A18, a));
        int[] pane = {0xFFE8502A, 0xFF58B03A, 0xFF2A82E0, 0xFFF0C020};
        for (int dy = -11; dy <= 11; dy++)
            for (int dx = -11; dx <= 11; dx++)
                if (dx * dx + dy * dy <= 11.5 * 11.5)
                    fill(g, cx, cy, dx, dy, dx + 1, dy + 1, Gfx.alpha(pane[(dx >= 0 ? 1 : 0) + (dy >= 0 ? 2 : 0)], a));
        int frame = Gfx.alpha(0xFF6B4A18, a);
        fill(g, cx, cy, -12, -1, 12, 1, frame);
        fill(g, cx, cy, -1, -12, 1, 12, frame);
        for (int k = 0; k < 8; k++) {
            int x = (int) Math.round(Math.cos(k * Math.PI / 4 + 0.39) * 14.5), y = (int) Math.round(Math.sin(k * Math.PI / 4 + 0.39) * 14.5);
            fill(g, cx, cy, x, y, x + 1, y + 1, Gfx.alpha(0xFFF0D890, a));
        }
        fill(g, cx, cy, -8, -8, -5, -7, Gfx.alpha(0xFFFFFFFF, a));
        fill(g, cx, cy, -8, -8, -7, -5, Gfx.alpha(0xFFFFFFFF, a));
    }

    /** The base Desktop's mark: a ring around a dot. */
    static void ring(GuiGraphics g, int cx, int cy, int a, int hue, int bg) {
        Gfx.disc(g, cx, cy, 14, Gfx.alpha(hue, a));
        Gfx.disc(g, cx, cy, 9, Gfx.alpha(bg, a));
        Gfx.disc(g, cx, cy, 4, Gfx.alpha(hue, a));
    }
}

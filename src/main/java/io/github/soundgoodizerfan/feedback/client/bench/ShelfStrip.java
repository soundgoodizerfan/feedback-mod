// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ShelfBlueprints;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/**
 * The blueprints on the shelves beside a table, drawn as a block of item sockets in {@code cols} columns; clicking one picks it for the table
 * ({@link ShelfBlueprints#BTN_PICK}), clicking the picked one lets it go. Only the listed blueprints get a socket.
 */
final class ShelfStrip {
    private final ShelfBlueprints shelf;
    private final int cols;
    private int x, y;

    ShelfStrip(ShelfBlueprints shelf, int cols) {
        this.shelf = shelf;
        this.cols = cols;
    }

    void draw(GuiGraphics g, GuiSkin skin, int x, int y, int mx, int my) {
        this.x = x;
        this.y = y;
        for (int i = 0; i < ShelfBlueprints.MAX; i++) {
            ItemStack s = shelf.get(i);
            if (s.isEmpty())
                break;
            int sx = x + i % cols * 18, sy = y + i / cols * 18;
            skin.row(g, sx - 1, sy - 1, 20, 20, i == shelf.picked(), at(mx, my) == i);
            skin.slot(g, sx, sy);
            g.renderItem(s, sx + 1, sy + 1);
        }
    }

    /** The listed blueprint under the pointer, or -1. */
    int at(double mx, double my) {
        int cx = (int) Math.floor((mx - x) / 18), cy = (int) Math.floor((my - y) / 18);
        if (mx < x || my < y || cx >= cols)
            return -1;
        int i = cy * cols + cx;
        return i < ShelfBlueprints.MAX && !shelf.get(i).isEmpty() ? i : -1;
    }

    ItemStack stack(int i) {
        return shelf.get(i);
    }
}

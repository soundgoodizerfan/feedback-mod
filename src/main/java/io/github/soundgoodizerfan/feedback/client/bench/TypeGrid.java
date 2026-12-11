// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The Blueprint Table's type picker: a grid of every type the player may draw, under its category headings, over the whole board.
 * A fresh sheet opens on it; the Types button brings it back. Search narrows it by name. Tiles pop in one after another and glow
 * under the pointer; a click picks the type (a cue plays) and the grid closes.
 */
final class TypeGrid {

    /** One type: its index in the board's list, icon, name and category heading. */
    record Tile(int index, ItemStack icon, Component label, String group) {
    }

    private static final int TILE_W = 54, TILE_H = 42, PAD = 8, HEAD_H = 14, TOP = 24;

    private final GuiSkin skin;
    private final GuiStyle.Scroll scroll = new GuiStyle.Scroll();
    private List<Tile> all = List.of();
    /** The rows to draw now: a heading (tile null) or a run of tiles. */
    private List<Tile> shown = List.of();
    private EditBox search;
    private IntConsumer onPick = i -> {
    };
    private boolean open;
    private int current;
    private float openedAt;
    /** Where the grid was last drawn, which input is tested against. */
    private int gx, gy, gw, gh, hover = -1;
    /** The tiles as last drawn: {column, y, tile index}, with the top and left they were drawn from. */
    private List<int[]> cellsLast = List.of();
    private int leftLast, topLast, viewTop, viewBottom;

    TypeGrid(GuiSkin skin) {
        this.skin = skin;
    }

    boolean active() {
        return open;
    }

    void open(List<Tile> tiles, int current, IntConsumer onPick) {
        all = tiles;
        shown = tiles;
        this.current = current;
        this.onPick = onPick;
        Font font = Minecraft.getInstance().font;
        search = new EditBox(font, 0, 0, 100, 9, Component.translatable("gui.feedback.popup.search"));
        search.setBordered(false);
        search.setTextColor(skin.ink());
        search.setHint(Component.translatable("gui.feedback.popup.search").withColor(skin.dim()));
        search.setResponder(q -> {
            String needle = q.trim().toLowerCase(Locale.ROOT);
            shown = needle.isEmpty() ? all : all.stream().filter(t -> t.label().getString().toLowerCase(Locale.ROOT).contains(needle)).toList();
            scroll.snap(0);
        });
        search.setFocused(true);
        scroll.snap(0);
        open = true;
        openedAt = GuiStyle.time();
        skin.cue(GuiSkin.Cue.STAGE);
    }

    void close() {
        if (open)
            skin.cue(GuiSkin.Cue.ABORT);
        open = false;
    }

    private int cols() {
        return Math.max(1, (gw - 2 * PAD) / TILE_W);
    }

    /** The y of each tile and heading, relative to the scrolled content's top; also the content's height. */
    private int layout(List<int[]> out) {
        int cols = cols(), y = 0, col = 0;
        String group = null;
        for (int i = 0; i < shown.size(); i++) {
            Tile t = shown.get(i);
            if (!t.group().equals(group)) {
                if (col != 0)
                    y += TILE_H;
                col = 0;
                group = t.group();
                if (i > 0)
                    y += 4;
                if (out != null)
                    out.add(new int[]{-1, y, i});
                y += HEAD_H;
            }
            if (out != null)
                out.add(new int[]{col, y, i});
            if (++col == cols) {
                col = 0;
                y += TILE_H;
            }
        }
        if (col != 0)
            y += TILE_H;
        return y;
    }

    void render(GuiGraphics g, Font font, int x, int y, int w, int h, int mx, int my) {
        if (!open)
            return;
        gx = x;
        gy = y;
        gw = w;
        gh = h;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        skin.panel(g, x, y, w, h);
        g.drawString(font, Component.translatable("gui.feedback.blueprint_table.pick_type"), x + PAD, y + 7, skin.ink(), false);
        int sw = 110;
        skin.inset(g, x + w - PAD - sw, y + 4, sw, 14);
        search.setPosition(x + w - PAD - sw + 4, y + 8);
        search.setWidth(sw - 8);
        search.render(g, mx, my, 0);
        int vy = y + TOP, vh = h - TOP - 6;
        skin.inset(g, x + PAD / 2, vy, w - PAD, vh);
        List<int[]> cells = new ArrayList<>();
        int content = layout(cells);
        scroll.setMax(Math.max(0, content + 4 - (vh - 4)));
        scroll.update();
        int px = scroll.px(), cols = cols();
        int left = x + (w - cols * TILE_W) / 2;
        float age = GuiStyle.time() - openedAt;
        hover = -1;
        cellsLast = cells;
        leftLast = left;
        topLast = vy + 3 - px;
        viewTop = vy;
        viewBottom = vy + vh;
        g.enableScissor(x + PAD / 2 + 1, vy + 1, x + w - PAD / 2 - 1, vy + vh - 1);
        for (int[] c : cells) {
            int ty = vy + 3 + c[1] - px;
            if (ty > vy + vh || ty + TILE_H < vy)
                continue;
            if (c[0] < 0) {
                g.drawString(font, shown.get(c[2]).group(), left + 2, ty + 2, skin.dim(), false);
                g.fill(left + 2, ty + 11, left + cols * TILE_W - 2, ty + 12, skin.dim() & 0x00FFFFFF | 0x50000000);
                continue;
            }
            Tile t = shown.get(c[2]);
            int tx = left + c[0] * TILE_W;
            boolean on = tileAt(mx, my) == c[2];
            if (on)
                hover = c[2];
            skin.row(g, tx, ty, TILE_W - 2, TILE_H - 2, t.index() == current, on);
            // pop in one after another (still under reduce motion)
            float k = io.github.soundgoodizerfan.feedback.client.ClientSettings.reduceMotion() ? 1f : GuiStyle.easeOut(Mth.clamp((age - c[2] * 0.5f) / 6f, 0f, 1f));
            float s = (on ? 1.5f : 1.35f) * (0.5f + 0.5f * k);
            g.pose().pushPose();
            g.pose().translate(tx + (TILE_W - 2) / 2f, ty + 13, 0);
            g.pose().scale(s, s, 1f);
            g.renderItem(t.icon(), -8, -8);
            g.pose().popPose();
            // the name at three-quarter size so a long one still fits its tile
            String name = font.plainSubstrByWidth(t.label().getString(), Math.round((TILE_W - 4) / 0.75f));
            g.pose().pushPose();
            g.pose().translate(tx + (TILE_W - 2) / 2f, ty + TILE_H - 11, 0);
            g.pose().scale(0.75f, 0.75f, 1f);
            g.drawString(font, name, -font.width(name) / 2, 0, t.index() == current ? skin.accent() : on ? skin.ink() : skin.dim(), false);
            g.pose().popPose();
        }
        g.disableScissor();
        if (scroll.max() > 0)
            skin.scrollbar(g, x + w - PAD / 2 - 5, vy + 1, vh - 2, Math.round(scroll.max()) + vh, vh, px);
        if (hover >= 0)
            g.renderTooltip(font, shown.get(hover).label(), mx, my);
        g.pose().popPose();
    }

    /** The index in the shown list of the tile under a point, or -1. */
    private int tileAt(double mx, double my) {
        if (my < viewTop || my >= viewBottom)
            return -1;
        for (int[] c : cellsLast) {
            if (c[0] < 0)
                continue;
            int tx = leftLast + c[0] * TILE_W, ty = topLast + c[1];
            if (mx >= tx && mx < tx + TILE_W - 2 && my >= ty && my < ty + TILE_H - 2)
                return c[2];
        }
        return -1;
    }

    boolean mouseClicked(double mx, double my, int button) {
        if (!open)
            return false;
        if (search != null)
            search.setFocused(search.isMouseOver(mx, my));
        int hit = tileAt(mx, my);
        if (button == 0 && hit >= 0 && hit < shown.size()) {
            GuiSkin.play(skin.click(), 1f);
            int index = shown.get(hit).index();
            open = false;
            onPick.accept(index);
        }
        return true;
    }

    boolean mouseScrolled(double scrollY) {
        if (!open)
            return false;
        scroll.by((float) -Math.signum(scrollY) * TILE_H);
        return true;
    }

    boolean keyPressed(int key, int scan, int modifiers) {
        if (!open)
            return false;
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        if (search != null)
            search.keyPressed(key, scan, modifiers);
        return true;
    }

    boolean charTyped(char c, int modifiers) {
        return open && search != null && search.charTyped(c, modifiers) || open;
    }
}

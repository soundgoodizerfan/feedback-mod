// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * The compositor of a Computer's desktop: it owns the windows and everything between them, the way a display server and window manager
 * do. It keeps the stacking order and the focus, draws each window's frame (title bar, minimise, maximise, game-window fullscreen, close) and clips its
 * content, moves a window by its title bar and resizes it by its right and bottom edges, keeps every window inside the work area, hands
 * each input event to the right window in window-local coordinates, and runs the panel along the bottom: launcher menu, one task button
 * per open window, a tray the shell paints, and a show-desktop sliver.
 *
 * <p>Apps are {@link DesktopApp}s registered once; their windows are made when the desktop is built and live as long as it does, shown
 * and hidden by {@link #open} / {@link #close}. The shell (the screen) supplies the geometry ({@link #area}, {@link #bar}) and paints
 * what is behind and beside the windows (wallpaper, widgets, icons, tray); it forwards input and calls {@link #render}.
 *
 * <p>Everything a window or the panel shows is drawn through the {@link GuiSkin} the desktop is given, and every control is a
 * {@link GuiStyle} widget. After a skin change call {@link #rebuild}: widgets are made again, window state is kept.
 */
public final class Desktop {

    /** What the shell paints in the panel, right of the tasks: lamps, a clock. */
    public interface Tray {
        int width();

        void paint(GuiGraphics g, int x, int y, int w, int h);
    }

    private record Chrome(Button min, Button max, Button full, Button close, Button task) {
    }

    /** A notice in the corner of the work area: shown for {@link #TOAST_LIFE} ticks, fading over the last {@link #TOAST_FADE}. */
    private record Toast(Component text, long born) {
    }

    private static final int BAR_PAD = 4, LAUNCHER_W = 46, TASK_W = 58, SNAP = 6, MENU_W = 88, ENTRY_H = 14;
    private static final int TOAST_LIFE = 120, TOAST_FADE = 20, TOAST_W = 112, TOAST_MAX = 4;
    /** How near the work area's edge the pointer must be, dragging a title bar, for the window to snap there. */
    private static final int SNAP_EDGE = 3;
    /** The room a dock takes along the bottom of the work area, and one dock icon's cell. */
    static final int DOCK_H = 22;
    private static final int SEARCH_H = 16;
    private static final int DOCK_CELL = 20;
    private static final long DOUBLE_CLICK_MS = 350;
    private static final int SNAP_NONE = 0, SNAP_LEFT = 1, SNAP_RIGHT = 2, SNAP_TOP = 3;

    private final ContextMenu contextMenu = new ContextMenu();
    private final List<Toast> toasts = new ArrayList<>();
    private long clock;
    private int spawnX;
    private int snapPreview, pointerX, pointerY;
    private DesktopWindow lastTitleWindow;
    private long lastTitleClick;
    private final Map<String, DesktopApp> apps = new LinkedHashMap<>();
    private final Map<String, DesktopWindow> byId = new LinkedHashMap<>();
    private final List<DesktopWindow> stack = new ArrayList<>();
    private final Map<DesktopWindow, Chrome> chrome = new IdentityHashMap<>();
    private final Map<String, Button> menuEntries = new LinkedHashMap<>();
    private final Ui ui = new Ui(Minecraft.getInstance().font);
    private GuiSkin skin;
    private Tray tray;
    private Button launcher, showDesktop;
    private DesktopTheme theme = DesktopTheme.DEFAULT;
    private boolean menuOpen;
    private String menuQuery = "";
    private int workX, workY, workW, workH, barX, barY, barW, barH;

    private DesktopWindow dragging, resizing, pressed;
    private double grabX, grabY;
    private int resizeW, resizeH;
    private boolean resizeX, resizeY;

    public Desktop(GuiSkin skin) {
        this.skin = skin;
    }

    // --- set-up -----------------------------------------------------------------------------

    /** The rectangle windows live in, in screen coordinates. */
    public void area(int x, int y, int w, int h) {
        workX = x;
        workY = y;
        workW = w;
        workH = h;
        for (DesktopWindow win : stack)
            if (win.fullscreen) {
                fitFullscreen(win);
            } else if (win.maximised) {
                win.x = x;
                win.y = y;
                win.w = w;
                win.h = h;
                win.layout(win.contentW(), win.contentH());
            } else if (win.snap != SNAP_NONE) {
                fitSnap(win);
            } else if (win.placed) {
                clamp(win);
            }
    }

    /** The rectangle (x, y, w, h) a snap target fills in the work area. */
    private int[] snapRect(int mode) {
        return switch (mode) {
            case SNAP_LEFT -> new int[] {workX, workY, workW / 2, workH};
            case SNAP_RIGHT -> new int[] {workX + workW / 2, workY, workW - workW / 2, workH};
            default -> new int[] {workX, workY, workW, workH};
        };
    }

    /** The whole game window in GUI-scaled pixels: x, y, w, h. */
    private static int[] gameRect() {
        var window = Minecraft.getInstance().getWindow();
        return new int[] {0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight()};
    }

    private void fitFullscreen(DesktopWindow win) {
        int[] r = gameRect();
        win.x = r[0];
        win.y = r[1];
        win.w = r[2];
        win.h = r[3];
        win.layout(win.contentW(), win.contentH());
    }

    private void fitSnap(DesktopWindow win) {
        int[] r = snapRect(win.snap);
        win.x = r[0];
        win.y = r[1];
        win.w = r[2];
        win.h = r[3];
        win.layout(win.contentW(), win.contentH());
    }

    /**
     * Puts a window in the left half, the right half or the whole of the work area, remembering the size it had so that dragging it away,
     * or maximise again, gives it back. A window that cannot be resized does not snap.
     */
    public void snap(DesktopWindow win, int mode) {
        if (win.fullscreen)
            exitFullscreen(win);
        if (!win.resizable || !win.placed)
            return;
        if (mode == SNAP_TOP) {
            if (!win.maximised)
                toggleMaximise(win);
            return;
        }
        if (!win.maximised && win.snap == SNAP_NONE) {
            win.restoreX = win.x;
            win.restoreY = win.y;
            win.restoreW = win.w;
            win.restoreH = win.h;
        }
        win.maximised = false;
        win.snap = mode;
        fitSnap(win);
    }

    public void snapLeft(DesktopWindow win) {
        snap(win, SNAP_LEFT);
    }

    public void snapRight(DesktopWindow win) {
        snap(win, SNAP_RIGHT);
    }

    // --- notices and menus ------------------------------------------------------------------

    /** Shows a short notice in the corner of the work area for a few seconds; at most four at once, the oldest dropping off. */
    public void toast(Component text) {
        toasts.removeIf(t -> t.text().getString().equals(text.getString()));
        toasts.add(new Toast(text, clock));
        while (toasts.size() > TOAST_MAX)
            toasts.remove(0);
    }

    /** Opens a right-click menu at ({@code mx}, {@code my}); nothing happens for an empty list. */
    public void openMenu(int mx, int my, List<ContextMenu.Item> items) {
        int top = Math.min(barY, workY), bottom = Math.max(barY + barH, workY + workH);
        contextMenu.open(skin, ui.font(), mx, my, items, barX, top, barW, bottom - top);
    }

    /** Opens a menu at the pointer, for a follow-up question or a menu opened by a release. */
    public void openMenuAtPointer(List<ContextMenu.Item> items) {
        openMenu(pointerX, pointerY, items);
    }

    private List<ContextMenu.Item> windowMenu(DesktopWindow win) {
        List<ContextMenu.Item> items = new ArrayList<>();
        if (win.minimised)
            items.add(new ContextMenu.Item(Component.translatable("gui.feedback.desktop.restore"), () -> show(win)));
        else
            items.add(new ContextMenu.Item(Component.translatable("gui.feedback.desktop.minimise"), () -> win.minimised = true));
        if (win.resizable) {
            boolean big = win.maximised || win.snap != SNAP_NONE || win.fullscreen;
            items.add(new ContextMenu.Item(Component.translatable(big ? "gui.feedback.desktop.restore" : "gui.feedback.desktop.maximise"),
                    () -> toggleMaximise(win)));
            items.add(new ContextMenu.Item(Component.translatable(win.fullscreen ? "gui.feedback.desktop.leave_fullscreen" : "gui.feedback.desktop.fullscreen"),
                    () -> toggleFullscreen(win)));
            items.add(new ContextMenu.Item(Component.translatable("gui.feedback.desktop.snap_left"), () -> snapLeft(win)));
            items.add(new ContextMenu.Item(Component.translatable("gui.feedback.desktop.snap_right"), () -> snapRight(win)));
        }
        items.add(new ContextMenu.Item(Component.translatable("gui.feedback.desktop.close"), () -> close(win)));
        return items;
    }

    /** The layout the Desktop disk in use brings. */
    void theme(DesktopTheme theme) {
        this.theme = theme;
    }

    /** The panel's rectangle, in screen coordinates. */
    public void bar(int x, int y, int w, int h) {
        barX = x;
        barY = y;
        barW = w;
        barH = h;
    }

    /** Moves where a window opens the first time, right by {@code dx}: past the shell's icons, which a window may still be dragged over. */
    public void spawn(int dx) {
        spawnX = dx;
    }

    public void tray(Tray tray) {
        this.tray = tray;
    }

    public void register(DesktopApp app) {
        apps.put(app.id(), app);
        DesktopWindow win = app.factory().get();
        win.desktop = this;
        byId.put(app.id(), win);
        stack.add(win);
    }

    /** Makes every control again in {@code skin}; window positions, sizes and open state are kept. */
    public void rebuild(GuiSkin skin) {
        this.skin = skin;
        chrome.clear();
        menuEntries.clear();
        contextMenu.close();
        for (DesktopWindow win : stack) {
            win.clearWidgets();
            win.build(skin);
            Button min = GuiStyle.button(skin, Component.literal("_"), b -> win.minimised = true, 0, 0, 12, 11);
            Button max = GuiStyle.button(skin, Component.literal("o"), b -> toggleMaximise(win), 0, 0, 12, 11);
            Button full = GuiStyle.button(skin, Component.literal("[]"), b -> toggleFullscreen(win), 0, 0, 12, 11);
            Button close = GuiStyle.button(skin, Component.literal("x"), b -> close(win), 0, 0, 12, 11);
            Button task = GuiStyle.button(skin, Component.empty(), b -> clickTask(win), 0, 0, TASK_W - 2, 14);
            chrome.put(win, new Chrome(min, max, full, close, task));
            if (win.placed)
                win.layout(win.contentW(), win.contentH());
        }
        launcher = GuiStyle.primary(skin, Component.translatable("gui.feedback.desktop.menu"), b -> menuOpen = !menuOpen,
                0, 0, LAUNCHER_W, 14, null);
        showDesktop = GuiStyle.button(skin, Component.empty(), b -> minimiseAll(), 0, 0, SNAP, 14);
        for (DesktopApp app : apps.values())
            if (app.inMenu())
                menuEntries.put(app.id(), GuiStyle.button(skin, app.name(), b -> {
                    menuOpen = false;
                    open(app.id());
                }, 0, 0, MENU_W - 24, 12));
    }

    // --- windows ----------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    public <T extends DesktopWindow> T window(String id) {
        return (T) byId.get(id);
    }

    /** Shows the app's window, restored if minimised and raised to the front, placing it the first time. */
    public void open(String id) {
        DesktopWindow win = byId.get(id);
        if (win != null && apps.get(id).available().getAsBoolean())
            show(win);
    }

    public void close(String id) {
        DesktopWindow win = byId.get(id);
        if (win != null)
            close(win);
    }

    private void show(DesktopWindow win) {
        boolean fresh = !win.open;
        win.open = true;
        win.minimised = false;
        if (!win.placed) {
            win.placed = true;
            win.x = workX + spawnX + win.startX;
            win.y = workY + win.startY;
            clamp(win);
            win.layout(win.contentW(), win.contentH());
        }
        raise(win);
        if (fresh)
            win.opened();
    }

    private void close(DesktopWindow win) {
        if (!win.open)
            return;
        win.open = false;
        win.focusOn(null);
        win.closed();
    }

    public void minimiseAll() {
        menuOpen = false;
        for (DesktopWindow win : stack)
            win.minimised = true;
    }

    private void raise(DesktopWindow win) {
        stack.remove(win);
        stack.add(win);
    }

    /** Whether a window on screen fills the whole game window (the overlays other mods draw, like JEI's lists, would sit over it). */
    public boolean anyFullscreen() {
        for (DesktopWindow win : stack)
            if (win.fullscreen && shown(win))
                return true;
        return false;
    }

    /** Whether the front window has a text field or text pane taking keys. */
    public boolean typing() {
        DesktopWindow win = focused();
        return win != null && win.typing();
    }

    /** The topmost window that is on screen, or null. */
    public DesktopWindow focused() {
        for (int i = stack.size() - 1; i >= 0; i--)
            if (shown(stack.get(i)))
                return stack.get(i);
        return null;
    }

    private static boolean shown(DesktopWindow win) {
        return win.open && !win.minimised;
    }

    private DesktopWindow windowAt(double mx, double my) {
        for (int i = stack.size() - 1; i >= 0; i--) {
            DesktopWindow win = stack.get(i);
            if (shown(win) && mx >= win.x && mx < win.x + win.w && my >= win.y && my < win.y + win.h)
                return win;
        }
        return null;
    }

    private void clickTask(DesktopWindow win) {
        if (win.minimised)
            show(win);
        else if (win == focused())
            win.minimised = true;
        else
            raise(win);
    }

    /**
     * Fills the whole game window (not only the desktop's work area), over the panel and the shell, with the window's own title bar kept.
     * Whatever the window was (free, snapped, maximised) is remembered and comes back when it is toggled off.
     */
    private void toggleFullscreen(DesktopWindow win) {
        if (!win.resizable)
            return;
        if (win.fullscreen) {
            exitFullscreen(win);
        } else {
            win.fsX = win.x;
            win.fsY = win.y;
            win.fsW = win.w;
            win.fsH = win.h;
            win.fullscreen = true;
            fitFullscreen(win);
        }
    }

    private void exitFullscreen(DesktopWindow win) {
        win.fullscreen = false;
        win.x = win.fsX;
        win.y = win.fsY;
        win.w = win.fsW;
        win.h = win.fsH;
        win.layout(win.contentW(), win.contentH());
    }

    private void toggleMaximise(DesktopWindow win) {
        if (!win.resizable)
            return;
        if (win.fullscreen) {
            exitFullscreen(win);
            return;
        }
        if (win.maximised || win.snap != SNAP_NONE) {
            unsnap(win);
            clamp(win);
        } else {
            win.restoreX = win.x;
            win.restoreY = win.y;
            win.restoreW = win.w;
            win.restoreH = win.h;
            win.x = workX;
            win.y = workY;
            win.w = workW;
            win.h = workH;
            win.maximised = true;
        }
        win.layout(win.contentW(), win.contentH());
    }

    /** Gives a maximised or snapped window the place and size it had before. */
    private void unsnap(DesktopWindow win) {
        win.x = win.restoreX;
        win.y = win.restoreY;
        win.w = win.restoreW;
        win.h = win.restoreH;
        win.maximised = false;
        win.snap = SNAP_NONE;
    }

    /** Keeps a window's size within its limits and the work area, and the whole of it inside the work area. */
    private void clamp(DesktopWindow win) {
        win.w = Math.max(Math.min(win.minW, workW), Math.min(win.w, workW));
        win.h = Math.max(Math.min(win.minH, workH), Math.min(win.h, workH));
        win.x = Math.max(workX, Math.min(win.x, workX + workW - win.w));
        win.y = Math.max(workY, Math.min(win.y, workY + workH - win.h));
    }

    private static int contentX(DesktopWindow win) {
        return win.x + DesktopWindow.FRAME;
    }

    private static int contentY(DesktopWindow win) {
        return win.y + DesktopWindow.TITLE + 3;
    }

    public void tick() {
        clock++;
        toasts.removeIf(t -> clock - t.born() > TOAST_LIFE);
        for (DesktopApp app : apps.values()) {
            DesktopWindow win = byId.get(app.id());
            if (win.open && !app.available().getAsBoolean())
                close(win);
        }
        for (DesktopWindow win : stack)
            if (win.open) {
                win.age++;
                win.tick();
            }
    }

    /** The apps the menu lists now: those that ask for a place there and are available. */
    private List<String> menuIds() {
        List<String> ids = new ArrayList<>();
        for (String id : allMenuIds())
            if (menuQuery.isEmpty() || apps.get(id).name().getString().toLowerCase(java.util.Locale.ROOT).contains(menuQuery.toLowerCase(java.util.Locale.ROOT)))
                ids.add(id);
        return ids;
    }

    /** Every app the menu could list now, whatever the search line says. */
    private List<String> allMenuIds() {
        List<String> ids = new ArrayList<>();
        for (String id : menuEntries.keySet())
            if (apps.get(id).available().getAsBoolean())
                ids.add(id);
        return ids;
    }

    // --- drawing ----------------------------------------------------------------------------

    /** Draws the windows and the panel. Call it after the wallpaper, widgets and icons, before anything meant to sit on top. */
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Gfx.tone(skin);
        pointerX = mx;
        pointerY = my;
        if (!menuOpen)
            menuQuery = "";
        boolean menuHit = menuOpen && onMenu(mx, my) || contextMenu.covers(mx, my) || toastAt(mx, my) >= 0;
        DesktopWindow under = menuHit ? null : windowAt(mx, my);
        DesktopWindow focus = focused();
        int z = 0;
        for (DesktopWindow win : stack) {
            if (!shown(win))
                continue;
            g.pose().pushPose();
            g.pose().translate(0, 0, z += 40);
            drawWindow(g, win, win == under ? mx : -1000, win == under ? my : -1000, partial, win == focus);
            g.pose().popPose();
        }
        if (snapPreview != SNAP_NONE && dragging != null) {
            int[] r = snapRect(snapPreview);
            g.pose().pushPose();
            g.pose().translate(0, 0, z + 20);
            g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], (skin.accent() & 0x00FFFFFF) | 0x28000000);
            g.renderOutline(r[0], r[1], r[2], r[3], (skin.accent() & 0x00FFFFFF) | 0xC0000000);
            g.pose().popPose();
        }
        drawBar(g, mx, my, partial, focus);
        if (theme.dock()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 390);
            drawDock(g, mx, my);
            g.pose().popPose();
        }
        if (menuOpen) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            drawMenu(g, mx, my, partial);
            g.pose().popPose();
        }
        g.pose().pushPose();
        g.pose().translate(0, 0, 430);
        drawToasts(g);
        g.pose().popPose();
        if (contextMenu.isOpen()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 460);
            contextMenu.render(g, skin, mx, my, partial);
            g.pose().popPose();
        }
    }

    /** The toasts, newest at the bottom of the stack, down from the work area's top-right corner. */
    private void drawToasts(GuiGraphics g) {
        var font = ui.font();
        int y = workY + 3;
        for (Toast t : toasts) {
            long age = clock - t.born();
            int alpha = age > TOAST_LIFE - TOAST_FADE ? (int) (0xFF * (TOAST_LIFE - age) / (float) TOAST_FADE) : 0xFF;
            if (alpha < 8)
                continue;
            var lines = font.split(t.text(), TOAST_W - 10);
            int h = 6 + Math.min(2, lines.size()) * 10;
            int x = workX + workW - TOAST_W - 3;
            skin.plaque(g, x, y, TOAST_W, h);
            g.fill(x + 2, y + 2, x + 4, y + h - 2, (skin.accent() & 0x00FFFFFF) | (alpha << 24));
            for (int i = 0; i < Math.min(2, lines.size()); i++)
                g.drawString(font, lines.get(i), x + 7, y + 4 + i * 10, (skin.ink() & 0x00FFFFFF) | (alpha << 24), false);
            y += h + 2;
        }
    }

    /** Index of the toast under the pointer, or -1. Mirrors {@link #drawToasts}. */
    private int toastAt(double mx, double my) {
        var font = ui.font();
        int y = workY + 3;
        for (int i = 0; i < toasts.size(); i++) {
            Toast t = toasts.get(i);
            if (clock - t.born() > TOAST_LIFE - TOAST_FADE / 2)
                continue;
            int h = 6 + Math.min(2, font.split(t.text(), TOAST_W - 10).size()) * 10;
            int x = workX + workW - TOAST_W - 3;
            if (mx >= x && mx < x + TOAST_W && my >= y && my < y + h)
                return i;
            y += h + 2;
        }
        return -1;
    }

    /** {@code a} toward {@code b} by {@code t}, per channel. */
    private static int mix(int a, int b, float t) {
        int out = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8)
            out |= Math.round(((a >> shift) & 0xFF) * (1 - t) + ((b >> shift) & 0xFF) * t) << shift;
        return out;
    }

    /** The Desktop is drawn as the product it imitates: its theme asks for it and a colour screen can show it. */
    private boolean real() {
        return theme.real();
    }

    /** A rounded window with a shadow, a plain title strip and the four lights at the top left (red closes, yellow tucks away, green fills, blue takes the whole game window). */
    private void drawRealWindow(GuiGraphics g, DesktopWindow win, int mx, int my, float partial, boolean focus) {
        if (theme.id().equals("kobald")) {
            drawAdwaitaWindow(g, win, focus);
            drawRealContent(g, win, mx, my, partial);
            return;
        }
        if (theme.id().equals("ked")) {
            drawPlasmaWindow(g, win, focus);
            drawRealContent(g, win, mx, my, partial);
            return;
        }
        if (theme.id().equals("portholez")) {
            drawLunaWindow(g, win, focus);
            drawRealContent(g, win, mx, my, partial);
            return;
        }
        Gfx.shadow(g, win.x, win.y, win.w, win.h, 4, focus ? 8 : 5, focus ? 30 : 18);
        Gfx.roundRect(g, win.x, win.y, win.w, win.h, 4, skin.plate());
        boolean night = Gfx.dark(skin.plate());
        Gfx.roundGradient(g, win.x, win.y, win.w, DesktopWindow.TITLE + 1, 4, Gfx.lerp(skin.plate(), 0xFFFFFFFF, night ? 0.10f : 0.55f), skin.plate());
        Gfx.fill(g, win.x, win.y + DesktopWindow.TITLE + 1, win.x + win.w, win.y + DesktopWindow.TITLE + 2, Gfx.alpha(skin.trim(), 0xA0));
        Gfx.roundOutline(g, win.x, win.y, win.w, win.h, 4, Gfx.alpha(skin.trim(), focus ? 0xFF : 0xA0));
        var font = ui.font();
        Chrome c = chrome.get(win);
        int off = night ? 0xFF595961 : 0xFFD0D0D5;
        int[] lights = {focus ? 0xFFFF5F57 : off, focus ? 0xFFFEBC2E : off, focus ? 0xFF28C840 : off, focus ? 0xFF3B8BEB : off};
        Button[] ring = {c.close, c.min, win.resizable ? c.max : null, win.resizable ? c.full : null};
        for (int i = 0; i < 4; i++) {
            if (ring[i] == null)
                continue;
            int lx = win.x + 6 + i * 10;
            ring[i].setWidth(9);
            ring[i].setHeight(9);
            ring[i].setPosition(lx - 1, win.y + 3);
            Gfx.disc(g, lx + 3, win.y + 7, 3, Gfx.lerp(lights[i], 0xFF000000, 0.12f));
            Gfx.disc(g, lx + 3, win.y + 7, 2, lights[i]);
            if (i == 3 && ring[i].isHovered())
                Gfx.outline(g, lx + 1, win.y + 5, 5, 4, 0xFFFFFFFF);
        }
        if (!win.resizable)
            c.full.setPosition(-1000, -1000);
        String title = font.plainSubstrByWidth(win.title().getString(), win.w - 100);
        Gfx.text(g, font, title, win.x + (win.w - font.width(title)) / 2, win.y + 5, focus ? skin.ink() : skin.dim(), false);
        drawRealContent(g, win, mx, my, partial);
    }

    private void drawRealContent(GuiGraphics g, DesktopWindow win, int mx, int my, float partial) {
        int cx = contentX(win), cy = contentY(win), cw = win.contentW(), ch = win.contentH();
        g.enableScissor(cx, cy, cx + cw, cy + ch);
        ui.begin(g, skin, cx, cy, cw, ch);
        ui.now(win.age + partial);
        win.render(ui, mx - cx, my - cy);
        win.positionWidgets(cx, cy);
        win.renderWidgets(g, mx, my, partial);
        g.disableScissor();
    }

    /** A big-cornered flat window with a header bar the colour of its body, a centred title and round grey buttons at the right. */
    private void drawAdwaitaWindow(GuiGraphics g, DesktopWindow win, boolean focus) {
        boolean night = Gfx.dark(skin.plate());
        Gfx.shadow(g, win.x, win.y, win.w, win.h, 5, focus ? 9 : 5, focus ? 36 : 20);
        Gfx.roundRect(g, win.x, win.y, win.w, win.h, 5, skin.plate());
        int head = Gfx.lerp(skin.plate(), night ? 0xFFFFFFFF : 0xFFFFFFFF, night ? 0.06f : 0.5f);
        Gfx.roundGradient(g, win.x, win.y, win.w, DesktopWindow.TITLE + 1, 5, focus ? head : skin.plate(), focus ? head : skin.plate());
        Gfx.fill(g, win.x, win.y + DesktopWindow.TITLE, win.x + win.w, win.y + DesktopWindow.TITLE + 1, Gfx.alpha(skin.trim(), 0x90));
        Gfx.roundOutline(g, win.x, win.y, win.w, win.h, 5, Gfx.alpha(skin.trim(), focus ? 0xC0 : 0x70));
        var font = ui.font();
        Chrome c = chrome.get(win);
        Button[] ring = win.resizable ? new Button[] {c.min, c.full, c.max, c.close} : new Button[] {c.min, c.close};
        int ink = focus ? skin.ink() : skin.dim();
        int bx = win.x + win.w - 4 - ring.length * 13;
        for (int i = 0; i < ring.length; i++) {
            int x = bx + i * 13, y = win.y + 1;
            ring[i].setWidth(12);
            ring[i].setHeight(12);
            ring[i].setPosition(x, y);
            boolean hover = ring[i].isHovered();
            Gfx.disc(g, x + 6, y + 6, 5, Gfx.alpha(night ? 0xFFFFFFFF : 0xFF000000, hover ? 0x30 : 0x18));
            if (ring[i] == c.min)
                Gfx.fill(g, x + 3, y + 7, x + 9, y + 8, ink);
            else if (ring[i] == c.max)
                Gfx.outline(g, x + 3, y + 3, 6, 6, ink);
            else if (ring[i] == c.full) {
                Gfx.outline(g, x + 2, y + 2, 8, 8, ink);
                Gfx.fill(g, x + 5, y + 5, x + 7, y + 7, ink);
            } else
                GuiGraphicsLine.cross(g, x + 3, y + 3, 6, ink);
        }
        if (!win.resizable)
            c.full.setPosition(-1000, -1000);
        String title = font.plainSubstrByWidth(win.title().getString(), win.w - 2 * (ring.length * 13 + 8));
        Gfx.text(g, font, title, win.x + (win.w - font.width(title)) / 2, win.y + 5, ink, false);
    }

    /** A flat window with a quiet title bar, a centred title and three bare glyph buttons at the right; the close one goes red under the pointer. */
    private void drawPlasmaWindow(GuiGraphics g, DesktopWindow win, boolean focus) {
        boolean night = Gfx.dark(skin.plate());
        Gfx.shadow(g, win.x, win.y, win.w, win.h, 3, focus ? 7 : 4, focus ? 30 : 16);
        Gfx.roundRect(g, win.x, win.y, win.w, win.h, 3, skin.plate());
        int bar = Gfx.lerp(skin.plate(), night ? 0xFF000000 : 0xFFFFFFFF, night ? 0.25f : 0.35f);
        Gfx.roundGradient(g, win.x, win.y, win.w, DesktopWindow.TITLE + 1, 3, bar, bar);
        Gfx.fill(g, win.x, win.y + DesktopWindow.TITLE, win.x + win.w, win.y + DesktopWindow.TITLE + 1, focus ? skin.accent() : Gfx.alpha(skin.trim(), 0xA0));
        Gfx.roundOutline(g, win.x, win.y, win.w, win.h, 3, Gfx.alpha(skin.trim(), focus ? 0xE0 : 0x90));
        var font = ui.font();
        Chrome c = chrome.get(win);
        Button[] ring = win.resizable ? new Button[] {c.min, c.full, c.max, c.close} : new Button[] {c.min, c.close};
        int ink = focus ? skin.ink() : skin.dim();
        int bx = win.x + win.w - 3 - ring.length * 12;
        for (int i = 0; i < ring.length; i++) {
            int x = bx + i * 12, y = win.y + 2;
            ring[i].setWidth(11);
            ring[i].setHeight(11);
            ring[i].setPosition(x, y);
            boolean close = ring[i] == c.close, hover = ring[i].isHovered();
            if (hover)
                Gfx.disc(g, x + 5, y + 5, 5, close ? 0xFFDA4453 : Gfx.alpha(skin.accent(), 0x60));
            int mark = hover && close ? 0xFFFFFFFF : ink;
            if (ring[i] == c.min)
                Gfx.fill(g, x + 3, y + 6, x + 8, y + 7, mark);
            else if (ring[i] == c.max)
                Gfx.outline(g, x + 3, y + 3, 5, 5, mark);
            else if (ring[i] == c.full) {
                Gfx.outline(g, x + 2, y + 2, 7, 7, mark);
                Gfx.fill(g, x + 5, y + 5, x + 6, y + 6, mark);
            } else
                GuiGraphicsLine.cross(g, x + 3, y + 3, 5, mark);
        }
        if (!win.resizable)
            c.full.setPosition(-1000, -1000);
        Gfx.glyph(g, win.glyph(), win.x + 4, win.y + 3, focus ? skin.hue(win.glyph().ordinal()) : skin.dim());
        String title = font.plainSubstrByWidth(win.title().getString(), win.w - 2 * (ring.length * 12 + 8));
        Gfx.text(g, font, title, win.x + (win.w - font.width(title)) / 2, win.y + 5, ink, false);
    }

    /** A blue rounded title bar with the window's icon, white title and three square buttons at the right, in a blue frame around a beige body. */
    private void drawLunaWindow(GuiGraphics g, DesktopWindow win, boolean focus) {
        int frame = focus ? 0xFF0831D9 : 0xFF6B84C8, from = focus ? 0xFF3F8CF3 : 0xFF8EA8E0, to = focus ? 0xFF0A4FD6 : 0xFF6F8AD0;
        Gfx.shadow(g, win.x, win.y, win.w, win.h, 4, focus ? 5 : 3, focus ? 34 : 20);
        Gfx.roundRect(g, win.x, win.y, win.w, win.h, 4, frame);
        Gfx.roundGradient(g, win.x, win.y, win.w, DesktopWindow.TITLE + 1, 4, from, to);
        Gfx.fill(g, win.x + 3, win.y + DesktopWindow.TITLE, win.x + win.w - 3, win.y + win.h - 3, skin.plate());
        var font = ui.font();
        Chrome c = chrome.get(win);
        Button[] ring = win.resizable ? new Button[] {c.min, c.full, c.max, c.close} : new Button[] {c.min, c.close};
        int bx = win.x + win.w - 4 - ring.length * 13 + 2;
        String[] marks = win.resizable ? new String[] {"min", "full", "max", "x"} : new String[] {"min", "x"};
        for (int i = 0; i < ring.length; i++) {
            int x = bx + i * 13, y = win.y + 2;
            ring[i].setWidth(11);
            ring[i].setHeight(11);
            ring[i].setPosition(x, y);
            boolean close = marks[i].equals("x");
            int top = close ? 0xFFE98A68 : 0xFF6C9CF5, bottom = close ? 0xFFC23A1A : 0xFF1F58D8;
            Gfx.roundGradient(g, x, y, 11, 11, 2, focus ? top : Gfx.lerp(top, 0xFF9AA8C8, 0.5f), focus ? bottom : Gfx.lerp(bottom, 0xFF9AA8C8, 0.5f));
            Gfx.roundOutline(g, x, y, 11, 11, 2, 0xE0FFFFFF);
            switch (marks[i]) {
                case "min" -> Gfx.fill(g, x + 3, y + 7, x + 8, y + 9, 0xFFFFFFFF);
                case "max" -> {
                    Gfx.outline(g, x + 3, y + 3, 5, 5, 0xFFFFFFFF);
                    Gfx.fill(g, x + 3, y + 3, x + 8, y + 5, 0xFFFFFFFF);
                }
                case "full" -> {
                    Gfx.outline(g, x + 2, y + 2, 7, 7, 0xFFFFFFFF);
                    Gfx.fill(g, x + 5, y + 5, x + 6, y + 6, 0xFFFFFFFF);
                }
                default -> {
                    GuiGraphicsLine.cross(g, x + 3, y + 3, 5, 0xFFFFFFFF);
                }
            }
        }
        if (!win.resizable)
            c.full.setPosition(-1000, -1000);
        Gfx.glyph(g, win.glyph(), win.x + 5, win.y + 3, 0xFFFFFFFF);
        String title = font.plainSubstrByWidth(win.title().getString(), win.w - 24 - ring.length * 13 - 6);
        Gfx.text(g, font, title, win.x + 17, win.y + 5, 0xFF0A1E6E, false);
        Gfx.text(g, font, title, win.x + 16, win.y + 4, 0xFFFFFFFF, false);
    }

    private static final class GuiGraphicsLine {
        static void cross(GuiGraphics g, int x, int y, int n, int colour) {
            for (int i = 0; i < n; i++) {
                g.fill(x + i, y + i, x + i + 1, y + i + 1, colour);
                g.fill(x + n - 1 - i, y + i, x + n - i, y + i + 1, colour);
            }
        }
    }

    private void drawWindow(GuiGraphics g, DesktopWindow win, int mx, int my, float partial, boolean focus) {
        if (real()) {
            drawRealWindow(g, win, mx, my, partial, focus);
            return;
        }
        Chrome plain = chrome.get(win);
        for (Button b : new Button[]{plain.min, plain.max, plain.full, plain.close}) {
            b.setWidth(12);
            b.setHeight(11);
        }
        skin.panel(g, win.x, win.y, win.w, win.h);
        skin.plaque(g, win.x + 3, win.y + 3, win.w - 6, DesktopWindow.TITLE - 3);
        boolean blue = skin.colour() && theme.titleFrom() != 0;
        if (blue)
            g.fillGradient(win.x + 4, win.y + 4, win.x + win.w - 4, win.y + DesktopWindow.TITLE, focus ? theme.titleFrom() : mix(theme.titleFrom(), skin.dim(), 0.55f),
                    focus ? theme.titleTo() : mix(theme.titleTo(), skin.dim(), 0.55f));
        if (focus)
            g.fill(win.x + 4, win.y + DesktopWindow.TITLE, win.x + win.w - 4, win.y + DesktopWindow.TITLE + 1, skin.accent());
        var font = ui.font();
        boolean left = theme.buttonsLeft();
        int count = win.resizable ? 4 : 2;
        int buttons = count * 13 + 4;
        int glyphX = left ? win.x + win.w - 14 : win.x + 6;
        win.glyph().draw(g, glyphX, win.y + 4, skin.colour() ? mix(skin.hue(win.glyph().ordinal()), skin.dim(), focus ? 0f : 0.55f) : focus ? skin.accent() : skin.dim());
        String title = font.plainSubstrByWidth(win.title().getString(), win.w - 20 - buttons - (left ? 8 : 0));
        int from = left ? win.x + 5 + buttons : win.x + 17;
        int titleX = theme.centredTitle() ? win.x + (win.w - font.width(title)) / 2 : from;
        int titleInk = blue ? (focus ? 0xFFFFFFFF : 0xFFD6DEEE) : focus ? skin.ink() : skin.dim();
        g.drawString(font, title, Math.max(from, titleX), win.y + 5, titleInk, false);
        Chrome c = chrome.get(win);
        if (left) {
            c.close.setPosition(win.x + 5, win.y + 3);
            c.min.setPosition(win.x + 18, win.y + 3);
            if (win.resizable) {
                c.max.setPosition(win.x + 31, win.y + 3);
                c.full.setPosition(win.x + 44, win.y + 3);
            }
        } else {
            c.close.setPosition(win.x + win.w - 16, win.y + 3);
            if (win.resizable) {
                c.max.setPosition(win.x + win.w - 29, win.y + 3);
                c.min.setPosition(win.x + win.w - 42, win.y + 3);
                c.full.setPosition(win.x + win.w - 55, win.y + 3);
            } else {
                c.min.setPosition(win.x + win.w - 29, win.y + 3);
            }
        }
        c.close.render(g, mx, my, partial);
        if (win.resizable) {
            c.max.render(g, mx, my, partial);
            c.full.render(g, mx, my, partial);
        }
        c.min.render(g, mx, my, partial);

        int cx = contentX(win), cy = contentY(win), cw = win.contentW(), ch = win.contentH();
        g.enableScissor(cx, cy, cx + cw, cy + ch);
        ui.begin(g, skin, cx, cy, cw, ch);
        ui.now(win.age + partial);
        win.render(ui, mx - cx, my - cy);
        win.positionWidgets(cx, cy);
        win.renderWidgets(g, mx, my, partial);
        g.disableScissor();
        if (win.resizable && !win.maximised && !win.fullscreen) {
            int gx = win.x + win.w - 8, gy = win.y + win.h - 8;
            for (int i = 0; i < 3; i++)
                g.fill(gx + 5 - i * 2, gy + 5, gx + 6 - i * 2, gy + 6, focus ? skin.ink() : skin.dim());
            g.fill(gx + 5, gy + 3, gx + 6, gy + 4, focus ? skin.ink() : skin.dim());
            g.fill(gx + 3, gy + 5, gx + 4, gy + 6, focus ? skin.ink() : skin.dim());
            g.fill(gx + 5, gy + 1, gx + 6, gy + 2, focus ? skin.ink() : skin.dim());
        }
    }

    private void drawBar(GuiGraphics g, int mx, int my, float partial, DesktopWindow focus) {
        if (real() && theme.dock()) {
            Gfx.fill(g, barX, barY, barX + barW, barY + barH, Gfx.alpha(Gfx.lerp(skin.plate(), 0xFFFFFFFF, Gfx.dark(skin.plate()) ? 0.04f : 0.5f), 0xD8));
            Gfx.fill(g, barX, barY + barH - 1, barX + barW, barY + barH, Gfx.alpha(skin.trim(), 0xC0));
            launcher.setPosition(barX + BAR_PAD, barY + 3);
            boolean hot = menuOpen || launcher.isMouseOver(mx, my);
            if (hot)
                Gfx.roundRect(g, barX + BAR_PAD, barY + 3, LAUNCHER_W, 14, 3, Gfx.alpha(skin.accent(), 0x40));
            String label = Component.translatable("gui.feedback.desktop.menu").getString();
            Gfx.text(g, ui.font(), label, barX + BAR_PAD + (LAUNCHER_W - ui.font().width(label)) / 2, barY + 6, skin.ink(), false);
            int w = tray == null ? 0 : tray.width();
            int edge = barX + barW - BAR_PAD - SNAP - 4;
            if (tray != null)
                tray.paint(g, edge - w, barY, w, barH);
            showDesktop.setPosition(barX + barW - BAR_PAD - SNAP, barY + 3);
            return;
        }
        if (theme.translucent()) {
            Gfx.fill(g, barX, barY, barX + barW, barY + barH, (skin.trim() & 0x00FFFFFF) | 0xB0000000);
            Gfx.fill(g, barX, theme.barTop() ? barY + barH - 1 : barY, barX + barW, theme.barTop() ? barY + barH : barY + 1, skin.accent());
        } else if (real() && theme.id().equals("kobald")) {
            boolean night = Gfx.dark(skin.plate());
            Gfx.fill(g, barX, barY, barX + barW, barY + barH, Gfx.alpha(Gfx.lerp(skin.plate(), 0xFF000000, night ? 0.55f : 0.04f), 0xF2));
            Gfx.fill(g, barX, barY + barH - 1, barX + barW, barY + barH, Gfx.alpha(skin.trim(), 0x80));
            if (menuOpen || launcher.isMouseOver(mx, my))
                Gfx.roundRect(g, barX + BAR_PAD, barY + 3, LAUNCHER_W, 14, 7, Gfx.alpha(skin.accent(), 0x55));
        } else if (real() && theme.id().equals("ked")) {
            Gfx.shadow(g, barX + 2, barY + 1, barW - 4, barH - 2, 4, 4, 26);
            Gfx.roundRect(g, barX + 2, barY + 1, barW - 4, barH - 2, 4, Gfx.alpha(skin.plate(), 0xE4));
            Gfx.roundOutline(g, barX + 2, barY + 1, barW - 4, barH - 2, 4, Gfx.alpha(skin.trim(), 0xB0));
        } else if (real()) {
            Gfx.gradient(g, barX, barY, barX + barW, barY + barH, 0xFF3168D5, 0xFF1C48B0);
            Gfx.fill(g, barX, barY, barX + barW, barY + 1, 0xFF6C9CF5);
        } else
            skin.plaque(g, barX, barY, barW, barH);
        launcher.setPosition(barX + BAR_PAD, barY + 3);
        if (theme.launcher() != 0) {
            int lx = barX + BAR_PAD, ly = barY + 3;
            boolean hot = menuOpen || launcher.isMouseOver(mx, my);
            var f = ui.font();
            Component label = Component.translatable("gui.feedback.desktop.start");
            if (real() && theme.id().equals("portholez")) {
                int top = hot ? 0xFF74CC66 : 0xFF52B545, bottom = hot ? 0xFF3FA030 : 0xFF2F8A24;
                Gfx.roundGradient(g, lx, ly, LAUNCHER_W, 14, 5, top, bottom);
                Component styled = label.copy().withStyle(net.minecraft.ChatFormatting.ITALIC, net.minecraft.ChatFormatting.BOLD);
                Gfx.text(g, f, styled, lx + (LAUNCHER_W - f.width(styled)) / 2, ly + 3, 0xFFFFFFFF, true);
            } else {
                Gfx.fill(g, lx, ly, lx + LAUNCHER_W, ly + 14, hot ? mix(theme.launcher(), 0xFFFFFFFF, 0.2f) : theme.launcher());
                Gfx.text(g, f, label.getString(), lx + (LAUNCHER_W - f.width(label)) / 2, ly + 3, 0xFFFFFFFF, false);
            }
        } else if (real() && theme.id().equals("kobald")) {
            String label = Component.translatable("gui.feedback.desktop.menu").getString();
            Gfx.text(g, ui.font(), label, barX + BAR_PAD + (LAUNCHER_W - ui.font().width(label)) / 2, barY + 6, skin.ink(), false);
        } else
            launcher.render(g, mx, my, partial);
        int trayW = tray == null ? 0 : tray.width();
        int right = barX + barW - BAR_PAD - SNAP - 4;
        if (tray != null) {
            if (real() && theme.id().equals("portholez"))
                Gfx.roundRect(g, right - trayW - 3, barY + 2, trayW + 6, barH - 4, 2, Gfx.alpha(skin.plate(), 0xE8));
            tray.paint(g, right - trayW, barY, trayW, barH);
        }
        showDesktop.setPosition(barX + barW - BAR_PAD - SNAP, barY + 3);
        showDesktop.render(g, mx, my, partial);

        int open = 0;
        for (DesktopWindow win : stack)
            if (win.open)
                open++;
        int from = barX + BAR_PAD + LAUNCHER_W + 6, room = right - trayW - 6 - from;
        int each = open == 0 ? TASK_W : Math.min(TASK_W, room / open);
        int x = from;
        for (DesktopWindow win : stack) {
            if (!win.open || theme.dock())
                continue;
            Chrome c = chrome.get(win);
            c.task.setPosition(x, barY + 3);
            c.task.setWidth(each - 2);
            c.task.setMessage(Component.literal(ui.font().plainSubstrByWidth(win.title().getString(), each - 10)));
            c.task.render(g, mx, my, partial);
            int lamp = win == focus ? skin.accent() : win.minimised ? 0 : skin.dim();
            if (lamp != 0)
                Gfx.fill(g, x + 3, barY + 17, x + each - 5, barY + 18, lamp);
            x += each;
        }
    }

    // --- dock ---------------------------------------------------------------------------------

    private int dockW() {
        return allMenuIds().size() * DOCK_CELL + 8;
    }

    private int dockX() {
        return workX + (workW - dockW()) / 2;
    }

    private int dockY() {
        return workY + workH + 3;
    }

    private boolean onDock(double mx, double my) {
        return theme.dock() && mx >= dockX() && mx < dockX() + dockW() && my >= dockY() && my < dockY() + 18;
    }

    /** A dock icon: opens the app, raises it, or tucks it away when it is already in front. */
    private void clickDock(String id) {
        DesktopWindow win = byId.get(id);
        if (win == null)
            return;
        if (win.open && !win.minimised && win == focused())
            win.minimised = true;
        else
            open(id);
    }

    /**
     * An app's icon in a {@code size} px square at (x, y): a colour screen dresses the glyph the way the theme's product does ({@link DesktopTheme.Icons}),
     * anything else draws the bare glyph centred.
     */
    private void appIcon(GuiGraphics g, Glyph glyph, int x, int y, int size, boolean hover) {
        DesktopTheme.Icons style = theme.icons();
        int hue = skin.hue(glyph.ordinal());
        float k = size * 0.7f / 8f;
        int white = 0xFFFFFFFF;
        int r = Math.max(2, size / 4);
        switch (style) {
            case PLAIN -> {
                Gfx.glyph(g, glyph, x + (size - 8) / 2, y + (size - 8) / 2, skin.colour() ? hue : skin.ink());
                return;
            }
            case FLAT -> Gfx.roundRect(g, x, y, size, size, size / 3, Gfx.lerp(hue, white, hover ? 0.2f : 0f));
            case LINE -> {
                Gfx.roundOutline(g, x, y, size, size, size / 2, Gfx.alpha(hue, hover ? 0xFF : 0xA0));
                if (hover)
                    Gfx.roundRect(g, x + 1, y + 1, size - 2, size - 2, size / 2 - 1, Gfx.alpha(hue, 0x28));
            }
            case GLOSS -> Gfx.roundGradient(g, x, y, size, size, r, Gfx.lerp(hue, white, hover ? 0.4f : 0.25f), Gfx.lerp(hue, 0xFF000000, 0.18f));
            case BEVEL -> {
                Gfx.roundGradient(g, x, y, size, size, 2, Gfx.lerp(hue, white, 0.5f), Gfx.lerp(hue, 0xFF000000, 0.25f));
                Gfx.roundOutline(g, x, y, size, size, 2, Gfx.alpha(white, 0xD0));
            }
        }
        int gx = x + Math.round((size - 8 * k) / 2f), gy = y + Math.round((size - 8 * k) / 2f);
        if (style == DesktopTheme.Icons.BEVEL)
            scaledGlyph(g, glyph, gx + 1, gy + 1, k, Gfx.alpha(0xFF000000, 0x70));
        scaledGlyph(g, glyph, gx, gy, k, style == DesktopTheme.Icons.LINE ? hue : white);
    }

    private void scaledGlyph(GuiGraphics g, Glyph glyph, int x, int y, float k, int colour) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1);
        Gfx.glyph(g, glyph, 0, 0, colour);
        g.pose().popPose();
    }

    /** A floating translucent shelf of rounded app tiles, each a hue gradient with its glyph in white, and a dot under the ones that are open. */
    private void drawRealDock(GuiGraphics g, int mx, int my, int x, int y) {
        Gfx.shadow(g, x, y, dockW(), 18, 5, 4, 24);
        boolean night = Gfx.dark(skin.plate());
        Gfx.roundRect(g, x, y, dockW(), 18, 5, night ? Gfx.alpha(skin.plate(), 0xD0) : Gfx.alpha(0xFFFFFFFF, 0xB8));
        Gfx.roundOutline(g, x, y, dockW(), 18, 5, night ? Gfx.alpha(0xFFFFFFFF, 0x30) : Gfx.alpha(0xFFFFFFFF, 0xE0));
        int i = 0;
        for (String id : allMenuIds()) {
            int cx = x + 4 + i * DOCK_CELL;
            boolean hover = mx >= cx && mx < cx + DOCK_CELL && my >= y && my < y + 18;
            Glyph glyph = apps.get(id).glyph();
            int lift = hover ? 1 : 0;
            appIcon(g, glyph, cx + 3, y + 1 - lift, 14, hover);
            DesktopWindow win = byId.get(id);
            if (win != null && win.open)
                Gfx.fill(g, cx + 9, y + 16, cx + 11, y + 17, win.minimised ? skin.dim() : skin.ink());
            i++;
        }
    }

    private void drawDock(GuiGraphics g, int mx, int my) {
        int x = dockX(), y = dockY();
        if (real() && theme.dock()) {
            drawRealDock(g, mx, my, x, y);
            return;
        }
        if (skin.colour())
            g.fill(x, y, x + dockW(), y + 18, (skin.trim() & 0x00FFFFFF) | 0xC8000000);
        else
            skin.plaque(g, x, y, dockW(), 18);
        int i = 0;
        for (String id : allMenuIds()) {
            int cx = x + 4 + i * DOCK_CELL;
            boolean hover = mx >= cx && mx < cx + DOCK_CELL && my >= y && my < y + 18;
            if (hover)
                g.fill(cx + 1, y + 1, cx + DOCK_CELL - 1, y + 17, (skin.accent() & 0x00FFFFFF) | 0x30000000);
            Glyph glyph = apps.get(id).glyph();
            glyph.draw(g, cx + 6, y + 3, skin.colour() ? skin.hue(glyph.ordinal()) : skin.ink());
            DesktopWindow win = byId.get(id);
            if (win != null && win.open)
                g.fill(cx + 7, y + 14, cx + DOCK_CELL - 7, y + 15, win.minimised ? skin.dim() : skin.accent());
            i++;
        }
    }

    /** One column up to six apps, then two or three. */
    private int menuColumns() {
        int n = allMenuIds().size();
        return theme.searchMenu() ? 1 : theme.gridMenu() ? n > 12 ? 4 : 3 : n > 12 ? 3 : n > 6 ? 2 : 1;
    }

    private int menuWidth() {
        return menuColumns() * MENU_W;
    }

    private int menuHeight() {
        return 8 + (theme.searchMenu() ? SEARCH_H : 0) + (menuIds().size() + menuColumns() - 1) / menuColumns() * ENTRY_H;
    }

    private int menuY() {
        return theme.barTop() ? barY + barH + 2 : barY - menuHeight() - 2;
    }

    /** The Menu is a full-area grid of app tiles over the wallpaper, with a search pill: the real look of a theme with a dock. */
    private boolean launchpad() {
        return real() && theme.dock();
    }

    /** The Menu has a search line: a theme asks for one, or it is the launchpad. */
    private boolean searchMenu() {
        return theme.searchMenu() || launchpad();
    }

    private int padColumns(int n) {
        return n > 21 ? 8 : 7;
    }

    private int padTop() {
        return barY + barH;
    }

    private int padBottom() {
        return dockY() + 22;
    }

    /** The top left of tile {@code i} of {@code n} in the launchpad. */
    private int[] padCell(int i, int n) {
        int cols = padColumns(n), cellW = 34, cellH = 30;
        int rows = (n + cols - 1) / cols;
        int gridW = Math.min(n, cols) * cellW;
        int top = padTop() + 24 + Math.max(0, (padBottom() - padTop() - 24 - rows * cellH - 6) / 2);
        return new int[] {workX + (workW - gridW) / 2 + i % cols * cellW, top + i / cols * cellH};
    }

    private void drawLaunchpad(GuiGraphics g, int mx, int my) {
        Gfx.fill(g, barX, padTop(), barX + barW, padBottom(), Gfx.alpha(0xFF14141C, 0x9C));
        int pw = 96, px = workX + (workW - pw) / 2, py = padTop() + 6;
        Gfx.roundRect(g, px, py, pw, 12, 6, Gfx.alpha(0xFFFFFFFF, 0x30));
        Gfx.roundOutline(g, px, py, pw, 12, 6, Gfx.alpha(0xFFFFFFFF, 0x50));
        boolean blink = System.currentTimeMillis() / 500 % 2 == 0;
        String shown = menuQuery.isEmpty() ? Component.translatable("gui.feedback.desktop.search").getString() : menuQuery + (blink ? "_" : "");
        Gfx.text(g, ui.font(), ui.font().plainSubstrByWidth(shown, pw - 14), px + 7, py + 2, menuQuery.isEmpty() ? 0xFFC8C8D0 : 0xFFFFFFFF, false);
        List<String> ids = menuIds();
        for (int i = 0; i < ids.size(); i++) {
            int[] c = padCell(i, ids.size());
            Glyph glyph = apps.get(ids.get(i)).glyph();
            boolean hover = mx >= c[0] && mx < c[0] + 34 && my >= c[1] && my < c[1] + 30;
            Gfx.shadow(g, c[0] + 7, c[1] + 1, 20, 20, 5, 3, 36);
            appIcon(g, glyph, c[0] + 7, c[1] + 1, 20, hover);
            String label = ui.font().plainSubstrByWidth(apps.get(ids.get(i)).name().getString(), 33);
            Gfx.text(g, ui.font(), label, c[0] + (34 - ui.font().width(label)) / 2, c[1] + 22, 0xFFFFFFFF, true);
        }
    }

    private boolean clickLaunchpad(double mx, double my) {
        List<String> ids = menuIds();
        for (int i = 0; i < ids.size(); i++) {
            int[] c = padCell(i, ids.size());
            if (mx >= c[0] && mx < c[0] + 34 && my >= c[1] && my < c[1] + 30) {
                menuOpen = false;
                open(ids.get(i));
                return true;
            }
        }
        if (my >= padTop() + 6 && my < padTop() + 18)
            return true;
        menuOpen = false;
        return true;
    }

    private boolean onMenu(double mx, double my) {
        if (launchpad())
            return menuOpen && mx >= barX && mx < barX + barW && my >= padTop() && my < padBottom();
        return menuOpen && mx >= barX + BAR_PAD && mx < barX + BAR_PAD + menuWidth() && my >= menuY() && my < menuY() + menuHeight();
    }

    private void drawMenu(GuiGraphics g, int mx, int my, float partial) {
        if (launchpad()) {
            drawLaunchpad(g, mx, my);
            return;
        }
        int x = barX + BAR_PAD, y = menuY();
        skin.panel(g, x, y, menuWidth(), menuHeight());
        List<String> ids = menuIds();
        int rows = Math.max(1, (ids.size() + menuColumns() - 1) / menuColumns()), i = 0;
        if (theme.searchMenu()) {
            skin.inset(g, x + 4, y + 4, menuWidth() - 8, 12);
            boolean blink = System.currentTimeMillis() / 500 % 2 == 0;
            g.drawString(ui.font(), menuQuery.isEmpty() ? Component.translatable("gui.feedback.desktop.search").getString() : menuQuery + (blink ? "_" : ""),
                    x + 7, y + 6, menuQuery.isEmpty() ? skin.dim() : skin.ink(), false);
            y += SEARCH_H;
        }
        for (String id : ids) {
            int cx = x + i / rows * MENU_W, row = y + 5 + i % rows * ENTRY_H;
            if (theme.icons() != DesktopTheme.Icons.PLAIN)
                appIcon(g, apps.get(id).glyph(), cx + 5, row, 12, mx >= cx && mx < cx + MENU_W && my >= row && my < row + ENTRY_H);
            else
                apps.get(id).glyph().draw(g, cx + 8, row + 2, skin.colour() ? skin.hue(apps.get(id).glyph().ordinal()) : skin.ink());
            menuEntries.get(id).setPosition(cx + 20, row);
            menuEntries.get(id).render(g, mx, my, partial);
            i++;
        }
    }

    // --- input ------------------------------------------------------------------------------

    public boolean mouseClicked(double mx, double my, int button) {
        if (contextMenu.isOpen()) {
            if (contextMenu.mouseClicked(mx, my, button))
                return true;
            contextMenu.close();
        }
        int toast = toastAt(mx, my);
        if (toast >= 0) {
            toasts.remove(toast);
            return true;
        }
        if (menuOpen) {
            if (launchpad() && onMenu(mx, my))
                return clickLaunchpad(mx, my);
            if (onMenu(mx, my)) {
                for (String id : menuIds())
                    if (menuEntries.get(id).mouseClicked(mx, my, button))
                        return true;
                return true;
            }
            if (!launcher.isMouseOver(mx, my))
                menuOpen = false;
        }
        if (my >= barY && my < barY + barH && mx >= barX && mx < barX + barW) {
            if (button == 1) {
                for (DesktopWindow win : stack)
                    if (win.open && chrome.get(win).task.isMouseOver(mx, my)) {
                        openMenu((int) mx, (int) my - 4, windowMenu(win));
                        return true;
                    }
                return true;
            }
            if (launcher.mouseClicked(mx, my, button) || showDesktop.mouseClicked(mx, my, button))
                return true;
            for (DesktopWindow win : stack)
                if (win.open && !theme.dock() && chrome.get(win).task.mouseClicked(mx, my, button))
                    return true;
            return true;
        }
        if (theme.dock() && onDock(mx, my)) {
            if (button == 0) {
                int i = (int) ((mx - dockX()) - 4) / DOCK_CELL;
                List<String> ids = allMenuIds();
                if (i >= 0 && i < ids.size())
                    clickDock(ids.get(i));
            }
            return true;
        }
        DesktopWindow win = windowAt(mx, my);
        if (win == null)
            return false;
        if (win != focused())
            raise(win);
        for (DesktopWindow other : stack)
            if (other != win)
                other.focusOn(null);
        Chrome c = chrome.get(win);
        if (c.close.mouseClicked(mx, my, button) || (win.resizable && (c.max.mouseClicked(mx, my, button) || c.full.mouseClicked(mx, my, button))) || c.min.mouseClicked(mx, my, button))
            return true;
        if (button == 1) {
            List<ContextMenu.Item> items = my < win.y + DesktopWindow.TITLE ? windowMenu(win)
                    : win.contextItems(mx - contentX(win), my - contentY(win));
            // a window with no menu of its own gets the click (the Editor's node and canvas menus are its own)
            if (!items.isEmpty()) {
                openMenu((int) mx, (int) my, items);
                return true;
            }
        }
        if (button != 0 && my < win.y + DesktopWindow.TITLE)
            return true;
        if (button == 0 && win.resizable && !win.maximised && !win.fullscreen && win.snap == SNAP_NONE && (mx >= win.x + win.w - 5 || my >= win.y + win.h - 5)) {
            resizing = win;
            resizeX = mx >= win.x + win.w - 5;
            resizeY = my >= win.y + win.h - 5;
            grabX = mx - win.w;
            grabY = my - win.h;
            return true;
        }
        if (my < win.y + DesktopWindow.TITLE) {
            long now = System.currentTimeMillis();
            if (win.resizable && win == lastTitleWindow && now - lastTitleClick < DOUBLE_CLICK_MS) {
                lastTitleWindow = null;
                toggleMaximise(win);
                return true;
            }
            lastTitleWindow = win;
            lastTitleClick = now;
            dragging = win;
            grabX = mx - win.x;
            grabY = my - win.y;
            return true;
        }
        pressed = win;
        if (win.clickWidgets(mx, my, button))
            return true;
        win.mouseClicked(mx - contentX(win), my - contentY(win), button);
        return true;
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null) {
            if (dragging.fullscreen) {
                // pulled out of the game-window fill: back to what it was, under the pointer
                grabX = grabX / Math.max(1, dragging.w) * dragging.fsW;
                grabY = Math.min(grabY, DesktopWindow.TITLE - 2);
                exitFullscreen(dragging);
            }
            if (dragging.maximised || dragging.snap != SNAP_NONE) {
                // pulled out of a maximised or snapped place: the window shrinks to its old size under the pointer
                grabX = grabX / Math.max(1, dragging.w) * dragging.restoreW;
                grabY = Math.min(grabY, DesktopWindow.TITLE - 2);
                unsnap(dragging);
                dragging.layout(dragging.contentW(), dragging.contentH());
            }
            dragging.x = (int) mx - (int) grabX;
            dragging.y = (int) my - (int) grabY;
            clamp(dragging);
            snapPreview = !dragging.resizable ? SNAP_NONE : mx < workX + SNAP_EDGE ? SNAP_LEFT
                    : mx >= workX + workW - SNAP_EDGE ? SNAP_RIGHT : my < workY + SNAP_EDGE ? SNAP_TOP : SNAP_NONE;
            return true;
        }
        if (resizing != null) {
            if (resizeX)
                resizing.w = (int) (mx - grabX);
            if (resizeY)
                resizing.h = (int) (my - grabY);
            clamp(resizing);
            resizing.layout(resizing.contentW(), resizing.contentH());
            return true;
        }
        if (pressed != null && shown(pressed))
            return pressed.mouseDragged(mx - contentX(pressed), my - contentY(pressed), button, dx, dy);
        return false;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        boolean taken = dragging != null || resizing != null;
        if (dragging != null && snapPreview != SNAP_NONE)
            snap(dragging, snapPreview);
        snapPreview = SNAP_NONE;
        dragging = null;
        resizing = null;
        DesktopWindow was = pressed;
        pressed = null;
        if (was != null && shown(was)) {
            was.releaseWidgets(mx, my, button);
            return was.mouseReleased(mx - contentX(was), my - contentY(was), button) || taken;
        }
        return taken;
    }

    public boolean mouseScrolled(double mx, double my, double wheel) {
        if (onMenu(mx, my))
            return true;
        DesktopWindow win = windowAt(mx, my);
        return win != null && win.mouseScrolled(mx - contentX(win), my - contentY(win), wheel);
    }

    /** The pointer moved; windows that track it (the editor's hover) read it from {@link #render}, so there is nothing to forward. */
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (contextMenu.isOpen() && key == 256) {
            contextMenu.close();
            return true;
        }
        if (menuOpen && key == 256) {
            menuOpen = false;
            return true;
        }
        if (menuOpen && searchMenu()) {
            if (key == 259 && !menuQuery.isEmpty()) {
                menuQuery = menuQuery.substring(0, menuQuery.length() - 1);
                return true;
            }
            if (key == 257 || key == 335) {
                List<String> hits = menuIds();
                if (!hits.isEmpty()) {
                    menuOpen = false;
                    open(hits.get(0));
                }
                return true;
            }
        }
        DesktopWindow win = focused();
        boolean alt = (modifiers & 4) != 0, ctrl = (modifiers & 2) != 0, shift = (modifiers & 1) != 0;
        if (alt && key == 258)
            return cycle(shift);
        if (win != null && alt) {
            switch (key) {
                case 263 -> snapLeft(win);
                case 262 -> snapRight(win);
                case 265 -> {
                    if (!win.maximised)
                        toggleMaximise(win);
                }
                case 264 -> {
                    if (win.maximised || win.snap != SNAP_NONE)
                        toggleMaximise(win);
                    else
                        win.minimised = true;
                }
                default -> {
                    return win.keyPressed(key, scan, modifiers);
                }
            }
            return true;
        }
        if (win != null && ctrl && key == 87 && !win.typing()) {
            close(win);
            return true;
        }
        return win != null && win.keyPressed(key, scan, modifiers);
    }

    /** Alt+Tab: the window at the back of those on screen comes to the front; with Shift the front one goes to the back. */
    private boolean cycle(boolean backwards) {
        List<DesktopWindow> on = new ArrayList<>();
        for (DesktopWindow win : stack)
            if (shown(win))
                on.add(win);
        if (on.size() < 2)
            return true;
        if (backwards) {
            DesktopWindow top = on.get(on.size() - 1);
            stack.remove(top);
            stack.add(stack.indexOf(on.get(0)), top);
        } else {
            raise(on.get(0));
        }
        return true;
    }

    public boolean charTyped(char c, int modifiers) {
        if (menuOpen && searchMenu() && c >= 32 && c != 127 && menuQuery.length() < 20) {
            menuQuery += c;
            return true;
        }
        DesktopWindow win = focused();
        return win != null && win.charTyped(c, modifiers);
    }

    /**
     * Whether anything the desktop draws over the work area (a shown window, the launcher menu, a context menu, a toast) overlaps the
     * rectangle. The shell uses it to switch off the real slots and buttons a window covers, which the screen would draw on top of it.
     */
    public boolean overlaps(int rx, int ry, int rw, int rh) {
        for (DesktopWindow win : stack)
            if (shown(win) && rx < win.x + win.w && rx + rw > win.x && ry < win.y + win.h && ry + rh > win.y)
                return true;
        if (menuOpen) {
            int mx = barX + BAR_PAD;
            if (rx < mx + menuWidth() && rx + rw > mx && ry < menuY() + menuHeight() && ry + rh > menuY())
                return true;
        }
        if (theme.dock() && rx < dockX() + dockW() && rx + rw > dockX() && ry < dockY() + 18 && ry + rh > dockY())
            return true;
        if (contextMenu.overlaps(rx, ry, rw, rh))
            return true;
        var font = ui.font();
        int y = workY + 3;
        for (Toast t : toasts) {
            int h = 6 + Math.min(2, font.split(t.text(), TOAST_W - 10).size()) * 10;
            int x = workX + workW - TOAST_W - 3;
            if (rx < x + TOAST_W && rx + rw > x && ry < y + h && ry + rh > y)
                return true;
            y += h + 2;
        }
        return false;
    }

    /** Whether (mx, my) is over a window, the panel or the open menu: a click there is the desktop's, never a slot's. */
    public boolean covers(double mx, double my) {
        return windowAt(mx, my) != null || onMenu(mx, my) || onDock(mx, my) || contextMenu.covers(mx, my) || toastAt(mx, my) >= 0 || (my >= barY && my < barY + barH && mx >= barX && mx < barX + barW);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Layout;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerDirPayload;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload;
import io.github.soundgoodizerfan.feedback.control.computer.stash.StashFs;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Desktop's one file manager: the stash filesystem as the Terminal shows it, from {@code /}, with the bays under {@code /mnt} and linked
 * devices under {@code /dev}. Click picks a row, double-click opens a folder (a program runs, a text opens in the editor). The buttons send
 * the same stash lines the Terminal would ({@code run}, {@code edit}, {@code rm -r}), so what it may do is what the shell may do. The folder
 * is asked of the server again whenever it may have changed.
 */
final class FilesWindow extends DesktopWindow implements FileBrowser {

    private static final int ROW = 12, REFRESH_TICKS = 20;
    private static final long DOUBLE_CLICK_MS = 350;
    private static String pendingPath;
    private static List<String> pendingRows;

    private final ComputerContext ctx;
    private Button up, open, run, edit, delete;
    private String path = "/";
    private List<String> rows = List.of();
    private int selected = -1, scroll, ticks, lastRow = -1;
    private long lastClick;
    private boolean shown, dragging;
    private int pressedRow = -1;
    private double pressX, pressY;
    /** The row armed by Copy or Move (a full path), and whether Paste moves it. */
    private String clip;
    private boolean clipMoves;

    FilesWindow(ComputerContext ctx) {
        super(14, 8, 220, 130, 180, 100, true);
        this.ctx = ctx;
    }

    /** The server's answer ({@link ComputerDirPayload.Listing}). */
    static void listed(String path, List<String> rows) {
        pendingPath = path;
        pendingRows = rows;
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.files");
    }

    @Override
    public Glyph glyph() {
        return Glyph.FILES;
    }

    @Override
    protected void build(GuiSkin skin) {
        up = add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.files.up"), b -> go(StashFs.parent(path)), 0, 0, 30, 14), 0, 0);
        open = add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.open"), b -> openSelected(), 0, 0, 40, 14), 0, 0);
        run = add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.run"), b -> line("run " + quoted(selectedPath())), 0, 0, 40, 14), 0, 0);
        edit = add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.edit"), b -> editSelected(), 0, 0, 40, 14), 0, 0);
        delete = add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.delete"), b -> askDelete(), 0, 0, 40, 14), 0, 0);
    }

    @Override
    protected void layout(int cw, int ch) {
        Button[] bar = {up, open, run, edit, delete};
        List<Layout.Rect> cells = new Layout.Rect(0, 0, cw, ch).bottom(14).columns(bar.length, 3);
        for (int i = 0; i < bar.length; i++) {
            bar[i].setWidth(cells.get(i).w());
            place(bar[i], cells.get(i).x(), cells.get(i).y());
        }
    }

    @Override
    protected void opened() {
        shown = true;
        ask();
    }

    @Override
    protected void closed() {
        shown = false;
    }

    private void ask() {
        PacketDistributor.sendToServer(new ComputerDirPayload(ctx.menu().getPos(), path));
    }

    private void go(String to) {
        path = to;
        selected = -1;
        scroll = 0;
        rows = List.of();
        ask();
    }

    /** Opens the window on {@code to}; used by the drive icons ({@code /mnt/a}). */
    @Override
    public void browse(String to) {
        go(to);
    }

    private void arm(boolean moves) {
        clip = selectedPath();
        clipMoves = moves;
    }

    private void paste() {
        if (clip == null)
            return;
        String name = clip.substring(clip.lastIndexOf('/') + 1);
        line((clipMoves ? "mv " : "cp -r ") + quoted(clip) + " " + quoted((path.equals("/") ? "" : path) + "/" + name));
        if (clipMoves)
            clip = null;
    }

    private void rowMenu() {
        char t = type();
        List<ContextMenu.Item> items = new ArrayList<>();
        if (selected >= 0) {
            if (folder(t) || t == 'p' || t == 'n')
                items.add(new ContextMenu.Item(Component.translatable("gui.feedback.computer.open"), this::openSelected));
            items.add(new ContextMenu.Item(Component.translatable("gui.feedback.computer.copy"), () -> arm(false)));
            items.add(new ContextMenu.Item(Component.translatable("gui.feedback.computer.files.move"), () -> arm(true)));
        }
        items.add(new ContextMenu.Item(Component.translatable("gui.feedback.computer.files.paste"), this::paste, clip != null));
        if (selected >= 0 && (t == 'n' || t == 'p' || t == 'a' || t == 'd'))
            items.add(new ContextMenu.Item(Component.translatable("gui.feedback.computer.delete"), this::askDelete));
        desktop().openMenuAtPointer(items);
    }

    private static String quoted(String p) {
        return p.contains(" ") ? "\"" + p + "\"" : p;
    }

    private String selectedPath() {
        return selected < 0 || selected >= rows.size() ? path : (path.equals("/") ? "" : path) + "/" + rows.get(selected).substring(1);
    }

    private char type() {
        return selected < 0 || selected >= rows.size() ? '?' : rows.get(selected).charAt(0);
    }

    private static boolean folder(char t) {
        return t == 'd' || t == 'm';
    }

    private void line(String text) {
        PacketDistributor.sendToServer(new ComputerStashPayload(ctx.menu().getPos(), ComputerStashPayload.RUN, text));
        ticks = REFRESH_TICKS - 4;
    }

    private void editSelected() {
        desktop().open("terminal");
        line("edit " + quoted(selectedPath()));
    }

    private void openSelected() {
        char t = type();
        if (folder(t))
            go(selectedPath());
        else if (t == 'p')
            line("run " + quoted(selectedPath()));
        else if (t == 'n')
            editSelected();
    }

    private void askDelete() {
        String target = selectedPath();
        desktop().openMenuAtPointer(List.of(
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.files.delete_ask", rows.get(selected).substring(1)), () -> {
                }, false),
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.delete"), () -> line("rm -r " + quoted(target))),
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.menu.cancel"), () -> {
                })));
    }

    @Override
    protected void tick() {
        if (pendingPath != null) {
            if (!pendingPath.isEmpty()) {
                if (!pendingPath.equals(path))
                    selected = -1;
                path = pendingPath;
                rows = new ArrayList<>(pendingRows);
                if (selected >= rows.size())
                    selected = -1;
            }
            pendingPath = null;
        }
        if (shown && ++ticks >= REFRESH_TICKS) {
            ticks = 0;
            ask();
        }
    }

    private int body(int ch) {
        return Math.max(1, (ch - 14 - 4 - 12) / ROW);
    }

    private static String mark(char t) {
        return switch (t) {
            case 'd', 'm' -> "[+]";
            case 'p' -> "(>)";
            case 'a' -> "(a)";
            case 'c' -> "(~)";
            default -> " - ";
        };
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        int cw = ui.w(), ch = ui.h();
        ui.clipped(2, 1, cw - 4, path, skin.accent());
        int visible = body(ch);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - visible)));
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            int index = scroll + i, y = 12 + i * ROW;
            String row = rows.get(index);
            boolean hover = mx >= 0 && mx < cw - 6 && my >= y && my < y + ROW;
            boolean target = dragging && hover && index != pressedRow && folder(row.charAt(0));
            ui.row(0, y, cw - 6, ROW - 1, index == selected || target, hover);
            ui.text(3, y + 2, mark(row.charAt(0)), skin.dim());
            ui.clipped(24, y + 2, cw - 32, row.substring(1), folder(row.charAt(0)) ? skin.accent() : skin.ink());
        }
        if (dragging && pressedRow >= 0 && pressedRow < rows.size())
            ui.clipped(Math.max(0, mx) + 6, Math.max(12, my) - 4, 80, rows.get(pressedRow).substring(1), skin.accent());
        if (rows.isEmpty())
            ui.text(3, 14, Component.translatable("gui.feedback.computer.files.empty"), skin.dim());
        ui.scrollbar(cw - 5, 12, visible * ROW, rows.size(), visible, scroll);
        char t = type();
        up.active = !path.equals("/");
        open.active = selected >= 0 && (folder(t) || t == 'p' || t == 'n');
        run.active = selected >= 0 && t == 'p';
        edit.active = selected >= 0 && (t == 'n' || t == 'p');
        delete.active = selected >= 0 && (t == 'n' || t == 'p' || t == 'a' || t == 'd');
    }

    @Override
    protected boolean mouseClicked(double lx, double ly, int button) {
        int visible = body(contentH());
        int row = (int) ((ly - 12) / ROW);
        if (ly < 12 || row < 0 || row >= visible || lx >= contentW() - 6 || scroll + row >= rows.size())
            return false;
        selected = scroll + row;
        if (button == 0) {
            pressedRow = selected;
            pressX = lx;
            pressY = ly;
            dragging = false;
        }
        if (button == 1) {
            rowMenu();
            return true;
        }
        long now = System.currentTimeMillis();
        if (selected == lastRow && now - lastClick < DOUBLE_CLICK_MS) {
            lastRow = -1;
            openSelected();
        } else {
            lastRow = selected;
            lastClick = now;
        }
        return true;
    }

    private int rowAt(double lx, double ly) {
        int row = (int) ((ly - 12) / ROW);
        int index = scroll + row;
        return ly < 12 || row < 0 || row >= body(contentH()) || lx >= contentW() - 6 || index >= rows.size() ? -1 : index;
    }

    @Override
    protected boolean mouseDragged(double lx, double ly, int button, double dx, double dy) {
        if (button == 0 && pressedRow >= 0 && pressedRow < rows.size() && (dragging || Math.hypot(lx - pressX, ly - pressY) > 4))
            dragging = true;
        return dragging;
    }

    /** A row dropped on a folder row moves there, as {@code mv}. */
    @Override
    protected boolean mouseReleased(double lx, double ly, int button) {
        boolean was = dragging;
        dragging = false;
        int from = pressedRow;
        pressedRow = -1;
        if (!was || button != 0 || from < 0 || from >= rows.size())
            return was;
        int to = rowAt(lx, ly);
        if (to >= 0 && to != from && folder(rows.get(to).charAt(0))) {
            String base = path.equals("/") ? "" : path;
            String src = base + "/" + rows.get(from).substring(1), dst = base + "/" + rows.get(to).substring(1);
            lastRow = -1;
            line("mv " + quoted(src) + " " + quoted(dst + "/" + rows.get(from).substring(1)));
        }
        return true;
    }

    @Override
    protected boolean mouseScrolled(double lx, double ly, double wheel) {
        scroll = Math.max(0, scroll + (wheel > 0 ? -2 : 2));
        return true;
    }
}

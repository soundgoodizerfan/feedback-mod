// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Layout;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerDirPayload;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The file managers that come on their own app disks, all over the same stash filesystem and the same stash lines as {@link FilesWindow}
 * (so what they may do is what the shell may do), differing in how they show it:
 * <ul>
 * <li>{@link Style#COMMANDER} (Dusk Commander): two panes side by side; Copy and Move send the selected row to the other pane's folder.</li>
 * <li>{@link Style#EXPLODER} (Porthole'z Exploder): one tree, folders open in place under their parent.</li>
 * <li>{@link Style#SEEKER} (Seeker): columns, each the contents of the folder picked in the one before it.</li>
 * </ul>
 * Each folder is asked of the server separately and kept in {@link #CACHE}, refreshed while the window is open.
 */
final class FilesPanes extends DesktopWindow implements FileBrowser {

    enum Style { COMMANDER, EXPLODER, SEEKER }

    private static final int ROW = 12, REFRESH_TICKS = 20;
    private static final long DOUBLE_CLICK_MS = 350;
    /** The newest listing the server sent for each folder. */
    private static final Map<String, List<String>> CACHE = new HashMap<>();

    private final ComputerContext ctx;
    private final Style style;
    private Button[] bar = new Button[0];
    private boolean shown;
    private int ticks;
    private long lastClick;
    private String lastKey = "";

    /** The selected thing: its full path and its type letter (see {@link #mark}), or none. */
    private String selPath;
    private char selType = '?';

    // commander
    private final String[] panePath = {"/", "/"};
    private final String[] paneSel = {null, null};
    private final int[] paneScroll = {0, 0};
    private int active;
    // exploder
    private final Set<String> open = new LinkedHashSet<>();
    private int scroll;
    // seeker
    private final List<String> trail = new ArrayList<>(List.of("/"));
    private final List<String> picked = new ArrayList<>();

    FilesPanes(ComputerContext ctx, Style style) {
        super(10, 6, 260, 140, 200, 100, true);
        this.ctx = ctx;
        this.style = style;
    }

    /** The server's answer ({@link ComputerDirPayload.Listing}). */
    static void listed(String path, List<String> rows) {
        if (!path.isEmpty())
            CACHE.put(path, new ArrayList<>(rows));
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.files." + style.name().toLowerCase());
    }

    @Override
    public Glyph glyph() {
        return Glyph.FILES;
    }

    // --- plumbing -------------------------------------------------------------------------------

    private static String child(String dir, String name) {
        return (dir.equals("/") ? "" : dir) + "/" + name;
    }

    private static String parent(String p) {
        int i = p.lastIndexOf('/');
        return i <= 0 ? "/" : p.substring(0, i);
    }

    private static String quoted(String p) {
        return p.contains(" ") ? "\"" + p + "\"" : p;
    }

    private static boolean folder(char t) {
        return t == 'd' || t == 'm';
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

    private List<String> rowsOf(String path) {
        return CACHE.getOrDefault(path, List.of());
    }

    private void ask(String path) {
        PacketDistributor.sendToServer(new ComputerDirPayload(ctx.menu().getPos(), path));
    }

    private Collection<String> needed() {
        Set<String> want = new LinkedHashSet<>();
        switch (style) {
            case COMMANDER -> {
                want.add(panePath[0]);
                want.add(panePath[1]);
            }
            case EXPLODER -> {
                want.add("/");
                want.addAll(open);
            }
            case SEEKER -> want.addAll(trail);
        }
        return want;
    }

    private void askAll() {
        for (String p : needed())
            ask(p);
    }

    private void line(String text) {
        PacketDistributor.sendToServer(new ComputerStashPayload(ctx.menu().getPos(), ComputerStashPayload.RUN, text));
        ticks = REFRESH_TICKS - 4;
    }

    private void select(String path, char type) {
        selPath = path;
        selType = type;
    }

    private void editSelected() {
        desktop().open("terminal");
        line("edit " + quoted(selPath));
    }

    /** What a double-click or Open does to the selected thing. */
    private void activate() {
        if (selPath == null)
            return;
        if (folder(selType))
            enter(selPath);
        else if (selType == 'p')
            line("run " + quoted(selPath));
        else if (selType == 'n')
            editSelected();
    }

    private void enter(String path) {
        switch (style) {
            case COMMANDER -> {
                panePath[active] = path;
                paneSel[active] = null;
                paneScroll[active] = 0;
                select(null, '?');
            }
            case EXPLODER -> {
                if (!open.remove(path))
                    open.add(path);
                ask(path);
            }
            case SEEKER -> {
            }
        }
    }

    private void askDelete() {
        if (selPath == null)
            return;
        String target = selPath;
        desktop().openMenuAtPointer(List.of(
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.files.delete_ask", target.substring(target.lastIndexOf('/') + 1)), () -> {
                }, false),
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.delete"), () -> {
                    line("rm -r " + quoted(target));
                    select(null, '?');
                }),
                new ContextMenu.Item(Component.translatable("gui.feedback.computer.menu.cancel"), () -> {
                })));
    }

    /** Copy or Move to the other pane's folder. */
    private void transfer(boolean moves) {
        if (selPath == null || selPath.equals(panePath[active]))
            return;
        String name = selPath.substring(selPath.lastIndexOf('/') + 1);
        line((moves ? "mv " : "cp -r ") + quoted(selPath) + " " + quoted(child(panePath[1 - active], name)));
    }

    @Override
    public void browse(String to) {
        switch (style) {
            case COMMANDER -> {
                panePath[active] = to;
                paneSel[active] = null;
            }
            case EXPLODER -> {
                String at = "";
                for (String part : to.split("/"))
                    if (!part.isEmpty()) {
                        at += "/" + part;
                        open.add(at);
                    }
                askAll();
            }
            case SEEKER -> {
                trail.clear();
                picked.clear();
                trail.add("/");
                String at = "";
                for (String part : to.split("/"))
                    if (!part.isEmpty()) {
                        picked.add(part);
                        at += "/" + part;
                        trail.add(at);
                    }
                askAll();
            }
        }
    }

    // --- window ---------------------------------------------------------------------------------

    private Button copy, move, openB, runB, editB, deleteB;

    @Override
    protected void build(GuiSkin skin) {
        List<Button> buttons = new ArrayList<>();
        copy = move = openB = null;
        if (style == Style.COMMANDER) {
            buttons.add(copy = GuiStyle.button(skin, Component.translatable("gui.feedback.computer.copy"), b -> transfer(false), 0, 0, 40, 14));
            buttons.add(move = GuiStyle.button(skin, Component.translatable("gui.feedback.computer.files.move"), b -> transfer(true), 0, 0, 40, 14));
        } else
            buttons.add(openB = GuiStyle.button(skin, Component.translatable("gui.feedback.computer.open"), b -> activate(), 0, 0, 40, 14));
        buttons.add(runB = GuiStyle.button(skin, Component.translatable("gui.feedback.computer.run"), b -> line("run " + quoted(selPath)), 0, 0, 40, 14));
        buttons.add(editB = GuiStyle.button(skin, Component.translatable("gui.feedback.computer.edit"), b -> editSelected(), 0, 0, 40, 14));
        buttons.add(deleteB = GuiStyle.button(skin, Component.translatable("gui.feedback.computer.delete"), b -> askDelete(), 0, 0, 40, 14));
        bar = buttons.toArray(new Button[0]);
        for (Button b : bar)
            add(b, 0, 0);
    }

    @Override
    protected void layout(int cw, int ch) {
        List<Layout.Rect> cells = new Layout.Rect(0, 0, cw, ch).bottom(14).columns(bar.length, 3);
        for (int i = 0; i < bar.length; i++) {
            bar[i].setWidth(cells.get(i).w());
            place(bar[i], cells.get(i).x(), cells.get(i).y());
        }
    }

    @Override
    protected void opened() {
        shown = true;
        askAll();
    }

    @Override
    protected void closed() {
        shown = false;
    }

    @Override
    protected void tick() {
        if (shown && ++ticks >= REFRESH_TICKS) {
            ticks = 0;
            askAll();
        }
    }

    private int body(int ch) {
        return Math.max(1, (ch - 14 - 4 - 12) / ROW);
    }

    /** A pane or column's rows, with a way up at the top of a folder that has one. */
    private List<String> shownRows(String path, boolean withUp) {
        List<String> rows = new ArrayList<>(rowsOf(path));
        if (withUp && !path.equals("/"))
            rows.add(0, "d..");
        return rows;
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        switch (style) {
            case COMMANDER -> renderCommander(ui, mx, my);
            case EXPLODER -> renderExploder(ui, mx, my);
            case SEEKER -> renderSeeker(ui, mx, my);
        }
        boolean any = selPath != null, text = selType == 'n' || selType == 'p';
        if (copy != null)
            copy.active = any && !folder(selType) || any && selType == 'd';
        if (move != null)
            move.active = copy.active;
        if (openB != null)
            openB.active = any && (folder(selType) || text);
        runB.active = any && selType == 'p';
        editB.active = any && text;
        deleteB.active = any && (text || selType == 'a' || selType == 'd');
    }

    private void drawRow(Ui ui, GuiSkin skin, int x, int y, int w, String row, boolean picked, boolean hover, int indent) {
        ui.row(x, y, w, ROW - 1, picked, hover);
        char t = row.charAt(0);
        ui.text(x + 3 + indent, y + 2, row.equals("d..") ? " ^ " : mark(t), skin.dim());
        ui.clipped(x + 24 + indent, y + 2, Math.max(8, w - 28 - indent), row.substring(1), folder(t) ? skin.accent() : skin.ink());
    }

    // commander --------------------------------------------------------------------------------

    private int paneW(int cw) {
        return (cw - 4) / 2;
    }

    private void renderCommander(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        int cw = ui.w(), ch = ui.h(), pw = paneW(cw), visible = body(ch);
        for (int p = 0; p < 2; p++) {
            int x = p * (pw + 4);
            List<String> rows = shownRows(panePath[p], true);
            paneScroll[p] = Math.max(0, Math.min(paneScroll[p], Math.max(0, rows.size() - visible)));
            ui.clipped(x + 2, 1, pw - 4, panePath[p], p == active ? skin.accent() : skin.dim());
            for (int i = 0; i < visible && paneScroll[p] + i < rows.size(); i++) {
                String row = rows.get(paneScroll[p] + i);
                int y = 12 + i * ROW;
                boolean hover = mx >= x && mx < x + pw - 6 && my >= y && my < y + ROW;
                drawRow(ui, skin, x, y, pw - 6, row, row.substring(1).equals(paneSel[p]), hover, 0);
            }
            ui.scrollbar(x + pw - 5, 12, visible * ROW, rows.size(), visible, paneScroll[p]);
        }
    }

    private boolean clickCommander(double lx, double ly, int button) {
        int pw = paneW(contentW()), p = lx >= pw + 4 ? 1 : 0, x = p * (pw + 4);
        if (ly < 12 || lx - x >= pw - 6)
            return false;
        int idx = paneScroll[p] + (int) ((ly - 12) / ROW);
        List<String> rows = shownRows(panePath[p], true);
        if ((int) ((ly - 12) / ROW) >= body(contentH()) || idx >= rows.size())
            return false;
        active = p;
        String row = rows.get(idx);
        if (row.equals("d..")) {
            if (doubled(row, p)) {
                panePath[p] = parent(panePath[p]);
                paneSel[p] = null;
                select(null, '?');
            }
            return true;
        }
        paneSel[p] = row.substring(1);
        select(child(panePath[p], row.substring(1)), row.charAt(0));
        if (doubled(row, p))
            activate();
        return true;
    }

    private boolean doubled(String row, int pane) {
        long now = System.currentTimeMillis();
        String key = pane + row + panePath[pane];
        boolean twice = key.equals(lastKey) && now - lastClick < DOUBLE_CLICK_MS;
        lastKey = twice ? "" : key;
        lastClick = now;
        return twice;
    }

    // exploder ---------------------------------------------------------------------------------

    private record Node(String name, char type, String path, int depth) {
    }

    private void flatten(String dir, int depth, List<Node> out) {
        for (String row : rowsOf(dir)) {
            String full = child(dir, row.substring(1));
            out.add(new Node(row.substring(1), row.charAt(0), full, depth));
            if (folder(row.charAt(0)) && open.contains(full))
                flatten(full, depth + 1, out);
        }
    }

    private List<Node> tree() {
        List<Node> nodes = new ArrayList<>();
        flatten("/", 0, nodes);
        return nodes;
    }

    private void renderExploder(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        int cw = ui.w(), ch = ui.h(), visible = body(ch);
        List<Node> nodes = tree();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, nodes.size() - visible)));
        ui.text(2, 1, "/", skin.accent());
        for (int i = 0; i < visible && scroll + i < nodes.size(); i++) {
            Node n = nodes.get(scroll + i);
            int y = 12 + i * ROW, indent = n.depth() * 8;
            boolean hover = mx >= 0 && mx < cw - 6 && my >= y && my < y + ROW;
            ui.row(0, y, cw - 6, ROW - 1, n.path().equals(selPath), hover);
            String m = folder(n.type()) ? (open.contains(n.path()) ? "[-]" : "[+]") : mark(n.type());
            ui.text(3 + indent, y + 2, m, skin.dim());
            ui.clipped(24 + indent, y + 2, Math.max(8, cw - 32 - indent), n.name(), folder(n.type()) ? skin.accent() : skin.ink());
        }
        ui.scrollbar(cw - 5, 12, visible * ROW, nodes.size(), visible, scroll);
    }

    private boolean clickExploder(double lx, double ly, int button) {
        List<Node> nodes = tree();
        int row = (int) ((ly - 12) / ROW), idx = scroll + row;
        if (ly < 12 || row >= body(contentH()) || idx >= nodes.size() || lx >= contentW() - 6)
            return false;
        Node n = nodes.get(idx);
        select(n.path(), n.type());
        if (folder(n.type()) && lx >= 3 + n.depth() * 8 && lx < 22 + n.depth() * 8) {
            enter(n.path());
            return true;
        }
        if (doubled(n.path(), 0))
            activate();
        return true;
    }

    // seeker -----------------------------------------------------------------------------------

    private int columns() {
        return 3;
    }

    private void renderSeeker(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        int cw = ui.w(), ch = ui.h(), visible = body(ch), shownCols = Math.min(columns(), trail.size());
        int first = trail.size() - shownCols, colW = cw / shownCols;
        ui.clipped(2, 1, cw - 4, trail.get(trail.size() - 1), skin.accent());
        for (int c = 0; c < shownCols; c++) {
            int ti = first + c, x = c * colW;
            List<String> rows = rowsOf(trail.get(ti));
            String pick = ti < picked.size() ? picked.get(ti) : null;
            if (c > 0)
                ui.row(x - 1, 12, 1, visible * ROW, false, false);
            for (int i = 0; i < visible && i < rows.size(); i++) {
                String row = rows.get(i);
                int y = 12 + i * ROW;
                boolean hover = mx >= x && mx < x + colW - 2 && my >= y && my < y + ROW;
                ui.row(x, y, colW - 2, ROW - 1, row.substring(1).equals(pick), hover);
                char t = row.charAt(0);
                ui.clipped(x + 3, y + 2, colW - 14, row.substring(1), folder(t) ? skin.accent() : skin.ink());
                if (folder(t))
                    ui.text(x + colW - 10, y + 2, ">", skin.dim());
            }
        }
    }

    private boolean clickSeeker(double lx, double ly, int button) {
        int shownCols = Math.min(columns(), trail.size()), first = trail.size() - shownCols, colW = contentW() / shownCols;
        int c = Math.min(shownCols - 1, (int) (lx / colW)), ti = first + c, row = (int) ((ly - 12) / ROW);
        List<String> rows = rowsOf(trail.get(ti));
        if (ly < 12 || row < 0 || row >= body(contentH()) || row >= rows.size())
            return false;
        String r = rows.get(row), name = r.substring(1);
        while (trail.size() > ti + 1)
            trail.remove(trail.size() - 1);
        while (picked.size() > ti)
            picked.remove(picked.size() - 1);
        picked.add(name);
        String full = child(trail.get(ti), name);
        select(full, r.charAt(0));
        if (folder(r.charAt(0))) {
            trail.add(full);
            ask(full);
        } else if (doubled(full, 0))
            activate();
        return true;
    }

    // input ------------------------------------------------------------------------------------

    @Override
    protected boolean mouseClicked(double lx, double ly, int button) {
        return switch (style) {
            case COMMANDER -> clickCommander(lx, ly, button);
            case EXPLODER -> clickExploder(lx, ly, button);
            case SEEKER -> clickSeeker(lx, ly, button);
        };
    }

    @Override
    protected boolean mouseScrolled(double lx, double ly, double wheel) {
        int d = wheel > 0 ? -2 : 2;
        if (style == Style.COMMANDER)
            paneScroll[lx >= paneW(contentW()) + 4 ? 1 : 0] = Math.max(0, paneScroll[lx >= paneW(contentW()) + 4 ? 1 : 0] + d);
        else
            scroll = Math.max(0, scroll + d);
        return true;
    }
}

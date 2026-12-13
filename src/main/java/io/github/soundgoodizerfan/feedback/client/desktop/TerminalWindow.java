// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.TerminalLook;
import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Terminal app: what the Computer did, newest at the bottom (programs started and stopped, things switched, power lost and back,
 * media moved), what the running programs printed and why they stopped, and below that the stash session with its prompt. It is a
 * character grid ({@link TermGrid}): the prompt, the line being typed and the cursor are characters in cells, and the line is edited here,
 * not by a text box widget. The shell runs on the server; this only sends the line and draws what the block says the session printed.
 */
final class TerminalWindow extends DesktopWindow {

    private final TermContext ctx;
    /** The line being typed, the cursor's place in it, how many rows the view is scrolled up from the bottom. */
    private String typed = "";
    private int cursor, up;
    private int seen = -1, seenTerm = -1, historyAt = -1;
    /** Lines the Terminal added itself (the choices a Tab left), cleared when a line is sent. */
    private List<Component> local = List.of();
    private static final ArrayList<String> HISTORY = new ArrayList<>();
    /** A Tab answer from the server, taken up on the next tick. */
    private static String pendingLine;
    private static List<String> pendingOptions = List.of();
    private List<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line> seenLines = List.of();
    /** The editor, while one is open over the log, and what the server last said to it (taken up on the next tick). */
    private Zepto zepto;
    /** The first word of the last line sent: which editor command asked for the file ({@code edit} takes whichever is installed). */
    private String wanted = "edit";
    private static String[] pendingOpen;
    private static boolean pendingWritable;
    private static String pendingSaved;

    /** One row of output and its colour class: 0 ink, 1 dim, 2 warn. */
    private record Row(String text, int kind) {
    }

    TerminalWindow(TermContext ctx) {
        super(30, 14, 250, 140, 170, 80, true);
        this.ctx = ctx;
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.terminal");
    }

    /** The server's answer to a Tab press ({@code ComputerStashPayload.Completed}). */
    static void completed(String line, List<String> options) {
        pendingLine = line;
        pendingOptions = options;
    }

    /** The server's word of a file for {@code edit}: the editor opens on it. */
    static void editOpened(String path, String text, boolean writable) {
        pendingOpen = new String[] { path, text };
        pendingWritable = writable;
    }

    /** The server's answer to a write from the editor: empty when it went through, else why not. */
    static void editSaved(String failure) {
        pendingSaved = failure;
    }

    private void send(int op, String text) {
        PacketDistributor.sendToServer(new ComputerStashPayload(ctx.menu().getPos(), op, text));
    }

    @Override
    protected void opened() {
        send(ComputerStashPayload.OPEN, "");
    }

    @Override
    protected void closed() {
        send(ComputerStashPayload.STOP, "");
    }

    @Override
    protected void tick() {
        if (pendingOpen != null) {
            String[] open = pendingOpen;
            pendingOpen = null;
            String editor = "zepto".equals(wanted) ? "zepto" : "viz".equals(wanted) || "edmac".equals(wanted) ? wanted
                    : io.github.soundgoodizerfan.feedback.control.computer.ComputerApps.active("editor", id -> ComputerScreen.holds(ctx.menu(), id));
            var save = (java.util.function.Consumer<String>) text -> PacketDistributor.sendToServer(new io.github.soundgoodizerfan.feedback.control.computer.ComputerEditPayload(ctx.menu().getPos(), open[0], text));
            var run = (java.util.function.Consumer<String>) line -> send(ComputerStashPayload.RUN, line);
            var fn = (java.util.function.Consumer<String>) text -> PacketDistributor.sendToServer(new io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerActionPayload(
                    ctx.menu().getPos(), io.github.soundgoodizerfan.feedback.control.programmer.ProgrammerActionPayload.SAVE_FUNCTION, text));
            Runnable done = () -> zepto = null;
            zepto = "viz".equals(editor) ? new Viz(open[0], open[1], pendingWritable, save, run, fn, done)
                    : "edmac".equals(editor) ? new Edmac(open[0], open[1], pendingWritable, save, run, fn, done)
                    : new Zepto(open[0], open[1], pendingWritable, save, run, fn, done);
        }
        if (pendingSaved != null) {
            if (zepto != null)
                zepto.saved(pendingSaved);
            pendingSaved = null;
        }
        if (pendingLine != null) {
            typed = pendingLine;
            cursor = typed.length();
            local = pendingOptions.isEmpty() ? List.of() : List.of(Component.literal(String.join("  ", pendingOptions)));
            pendingLine = null;
            up = 0;
        }
    }

    private void submit() {
        String line = typed;
        if (line.isBlank())
            return;
        if (HISTORY.isEmpty() || !HISTORY.get(HISTORY.size() - 1).equals(line))
            HISTORY.add(line);
        while (HISTORY.size() > 50)
            HISTORY.remove(0);
        historyAt = -1;
        local = List.of();
        wanted = line.strip().split("\\s+", 2)[0];
        send(ComputerStashPayload.RUN, line);
        typed = "";
        cursor = 0;
        up = 0;
    }

    private void recall(int step) {
        if (HISTORY.isEmpty())
            return;
        historyAt = Math.max(-1, Math.min(HISTORY.size() - 1, (historyAt < 0 ? HISTORY.size() : historyAt) + step));
        typed = historyAt < 0 ? "" : HISTORY.get(historyAt);
        cursor = typed.length();
    }

    private void insert(String text) {
        if (typed.length() + text.length() > ControlTuning.STASH_LINE_MAX)
            return;
        typed = typed.substring(0, cursor) + text + typed.substring(cursor);
        cursor += text.length();
        up = 0;
    }

    @Override
    protected boolean typing() {
        return true;
    }

    @Override
    protected boolean charTyped(char c, int modifiers) {
        if (zepto != null)
            return zepto.charTyped(c);
        if (c < 32 || c == 127)
            return false;
        insert(String.valueOf(c));
        return true;
    }

    @Override
    protected boolean keyPressed(int key, int scan, int modifiers) {
        if (zepto != null)
            return zepto.keyPressed(key, modifiers);
        boolean ctrl = (modifiers & 2) != 0;
        switch (key) {
            case 257, 335 -> submit();
            case 259 -> {
                if (cursor > 0) {
                    typed = typed.substring(0, cursor - 1) + typed.substring(cursor);
                    cursor--;
                }
            }
            case 261 -> {
                if (cursor < typed.length())
                    typed = typed.substring(0, cursor) + typed.substring(cursor + 1);
            }
            case 263 -> cursor = Math.max(0, cursor - 1);
            case 262 -> cursor = Math.min(typed.length(), cursor + 1);
            case 268 -> cursor = 0;
            case 269 -> cursor = typed.length();
            case 265 -> recall(-1);
            case 264 -> recall(1);
            case 266 -> up += 5;
            case 267 -> up = Math.max(0, up - 5);
            case 258 -> send(ComputerStashPayload.COMPLETE, typed);
            default -> {
                if (!ctrl)
                    return false;
                switch (key) {
                    case 67 -> send(ComputerStashPayload.STOP, "");
                    case 65 -> cursor = 0;
                    case 69 -> cursor = typed.length();
                    case 85 -> {
                        typed = typed.substring(cursor);
                        cursor = 0;
                    }
                    case 75 -> typed = typed.substring(0, cursor);
                    case 86 -> insert(Minecraft.getInstance().keyboardHandler.getClipboard().replace('\n', ' '));
                    default -> {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean error(Component c) {
        return c.getContents() instanceof TranslatableContents t && (t.getKey().startsWith("gui.feedback.stash.err.") || t.getKey().startsWith("gui.feedback.stash.syntax"));
    }

    @Override
    public Glyph glyph() {
        return Glyph.TERMINAL;
    }

    static Component text(ComputerBlockEntity.LogEntry e) {
        Component arg = e.key().startsWith("switch") || e.key().equals("refused") ? Component.translatable(e.arg()) : Component.literal(e.arg());
        return Component.translatable("gui.feedback.computer.log." + e.key(), arg);
    }

    private static boolean warning(ComputerBlockEntity.LogEntry e) {
        String k = e.key();
        return k.equals("power_off") || k.equals("refused") || k.equals("cron_fail") || k.startsWith("net_lost") || k.startsWith("net_no_")
                || k.equals("net_too_big") || k.equals("net_empty");
    }

    /** Everything above the prompt as rows of at most {@code cols} characters. */
    private List<Row> rows(int cols, ComputerBlockEntity computer, List<ComputerBlockEntity.LogEntry> entries,
            List<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line> lines, List<Component> said, List<Component> live) {
        List<Row> out = new ArrayList<>();
        if (entries.isEmpty() && lines.isEmpty() && said.isEmpty() && live.isEmpty())
            for (String r : TermGrid.wrap(Component.translatable("gui.feedback.computer.log_empty").getString(), cols))
                out.add(new Row(r, 1));
        for (ComputerBlockEntity.LogEntry e : entries) {
            List<String> wrapped = TermGrid.wrap(ComputerScreen.clockText(e.time()) + " " + text(e).getString(), cols);
            for (String r : wrapped)
                out.add(new Row(r, warning(e) ? 2 : 0));
        }
        if (!lines.isEmpty()) {
            out.add(new Row("", 0));
            out.add(new Row(Component.translatable("gui.feedback.computer.messages").getString(), 1));
            for (var l : lines)
                for (String r : TermGrid.wrap(io.github.soundgoodizerfan.feedback.control.controller.FeedtapeText.line(l).getString(), cols))
                    out.add(new Row(r, l.key() == null || l.key().isEmpty() ? 0 : 2));
        }
        if (!said.isEmpty() || !live.isEmpty() || !local.isEmpty())
            out.add(new Row("", 0));
        for (List<Component> block : List.of(said, live, local))
            for (Component c : block)
                for (String r : TermGrid.wrap(c.getString(), cols))
                    out.add(new Row(r, error(c) ? 2 : 0));
        return out;
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        if (zepto != null) {
            zepto.render(ui, skin);
            return;
        }
        ComputerBlockEntity computer = ctx.computer();
        var entries = computer == null ? List.<ComputerBlockEntity.LogEntry>of() : computer.logEntries();
        var lines = computer == null ? List.<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line>of() : computer.lines();
        var said = computer == null ? List.<Component>of() : computer.terminalLines();
        var live = computer == null ? List.<Component>of() : computer.liveLines();
        int cols = TermGrid.cols(ui), gridRows = TermGrid.rows(ui);
        int stamp = said.size() * 31 + live.size() + local.size();
        if (entries.size() != seen || !lines.equals(seenLines) || stamp != seenTerm) {
            seen = entries.size();
            seenTerm = stamp;
            seenLines = List.copyOf(lines);
            up = 0;
        }
        List<Row> all = rows(cols, computer, entries, lines, said, live);
        int body = Math.max(1, gridRows - 1);
        up = Math.max(0, Math.min(up, Math.max(0, all.size() - body)));
        int first = Math.max(0, all.size() - body - up);
        for (int i = 0; i < body && first + i < all.size(); i++) {
            Row r = all.get(first + i);
            TermGrid.put(ui, 0, i, r.text(), r.kind() == 2 ? skin.warn() : r.kind() == 1 ? skin.dim() : skin.ink());
        }
        String prompt = (computer == null ? "/home" : computer.terminalCwd()) + " $ ";
        // the line scrolls sideways so the cursor stays in view
        int avail = Math.max(1, cols - prompt.length());
        int from = Math.max(0, cursor - avail + 1);
        String shown = typed.substring(from, Math.min(typed.length(), from + avail));
        int promptRow = gridRows - 1;
        TermGrid.put(ui, 0, promptRow, prompt, skin.accent());
        TermGrid.put(ui, prompt.length(), promptRow, shown, skin.ink());
        if (System.currentTimeMillis() / 500 % 2 == 0) {
            int at = cursor - from;
            char under = cursor < typed.length() ? typed.charAt(cursor) : ' ';
            if (prompt.length() + at < cols)
                TermGrid.cursor(ui, prompt.length() + at, promptRow, under, skin.ink(), TerminalLook.shade(skin.ink(), 0.05f));
        }
    }

    @Override
    protected boolean mouseScrolled(double lx, double ly, double wheel) {
        up = Math.max(0, up + (wheel > 0 ? 3 : -3));
        return true;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerStashPayload;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Terminal app: what the Computer did, newest at the bottom (programs started and stopped, things switched, power lost and back,
 * media moved), what the running program printed and why it stopped, and below that the stash session with its prompt. The shell runs on
 * the server; this only sends the line and draws what the block says the session printed.
 */
final class TerminalWindow extends DesktopWindow {

    private final ComputerContext ctx;
    private final ScrollArea scroll = new ScrollArea();
    private EditBox input;
    private String typed = "";
    private int seen = -1, seenTerm = -1, historyAt = -1;
    /** Lines the Terminal added itself (the choices a Tab left), cleared when a line is sent. */
    private java.util.List<Component> local = java.util.List.of();
    private static final java.util.ArrayList<String> HISTORY = new java.util.ArrayList<>();
    /** A Tab answer from the server, taken up on the next tick. */
    private static String pendingLine;
    private static java.util.List<String> pendingOptions = java.util.List.of();
    private java.util.List<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line> seenLines = java.util.List.of();

    TerminalWindow(ComputerContext ctx) {
        super(30, 14, 250, 140, 170, 80, true);
        this.ctx = ctx;
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.terminal");
    }

    /** The server's answer to a Tab press ({@code ComputerStashPayload.Completed}). */
    static void completed(String line, java.util.List<String> options) {
        pendingLine = line;
        pendingOptions = options;
    }

    private void send(int op, String text) {
        PacketDistributor.sendToServer(new ComputerStashPayload(ctx.menu().getPos(), op, text));
    }

    @Override
    protected void build(GuiSkin skin) {
        input = add(new EditBox(Minecraft.getInstance().font, 0, 0, 100, 12, Component.empty()), 0, 0);
        input.setMaxLength(ControlTuning.STASH_LINE_MAX);
        input.setBordered(false);
        input.setValue(typed);
        input.setResponder(v -> typed = v);
        focusOn(input);
    }

    @Override
    protected void opened() {
        send(ComputerStashPayload.OPEN, "");
        focusOn(input);
    }

    @Override
    protected void closed() {
        send(ComputerStashPayload.STOP, "");
    }

    @Override
    protected void tick() {
        if (pendingLine != null) {
            input.setValue(pendingLine);
            input.moveCursorToEnd(false);
            local = pendingOptions.isEmpty() ? java.util.List.of() : java.util.List.of(Component.literal(String.join("  ", pendingOptions)));
            pendingLine = null;
            scroll.toEnd();
        }
    }

    private void submit() {
        String line = input.getValue();
        if (line.isBlank())
            return;
        if (HISTORY.isEmpty() || !HISTORY.get(HISTORY.size() - 1).equals(line))
            HISTORY.add(line);
        while (HISTORY.size() > 50)
            HISTORY.remove(0);
        historyAt = -1;
        local = java.util.List.of();
        send(ComputerStashPayload.RUN, line);
        input.setValue("");
    }

    private void recall(int step) {
        if (HISTORY.isEmpty())
            return;
        historyAt = Math.max(-1, Math.min(HISTORY.size() - 1, (historyAt < 0 ? HISTORY.size() : historyAt) + step));
        input.setValue(historyAt < 0 ? "" : HISTORY.get(historyAt));
        input.moveCursorToEnd(false);
    }

    @Override
    protected boolean keyPressed(int key, int scan, int modifiers) {
        if (focused() == input) {
            switch (key) {
                case 257, 335 -> submit();
                case 265 -> recall(-1);
                case 264 -> recall(1);
                case 258 -> send(ComputerStashPayload.COMPLETE, input.getValue());
                case 67 -> {
                    if ((modifiers & 2) == 0 || !input.getHighlighted().isEmpty())
                        return super.keyPressed(key, scan, modifiers);
                    send(ComputerStashPayload.STOP, "");
                }
                default -> {
                    return super.keyPressed(key, scan, modifiers);
                }
            }
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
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

    @Override
    protected void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        ComputerBlockEntity computer = ctx.computer();
        var entries = computer == null ? java.util.List.<ComputerBlockEntity.LogEntry>of() : computer.logEntries();
        var lines = computer == null ? java.util.List.<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line>of() : computer.lines();
        var said = computer == null ? java.util.List.<Component>of() : computer.terminalLines();
        var live = computer == null ? java.util.List.<Component>of() : computer.liveLines();
        String prompt = (computer == null ? "/home" : computer.terminalCwd()) + " $";
        int pw = Minecraft.getInstance().font.width(prompt) + 4;
        place(input, pw, ui.h() - 12);
        input.setWidth(Math.max(20, ui.w() - pw));
        ui.text(0, ui.h() - 10, prompt, skin.accent());
        int bodyH = ui.h() - 14;
        int stamp = said.size() * 31 + live.size() + local.size();
        if (entries.size() != seen || !lines.equals(seenLines) || stamp != seenTerm) {
            seen = entries.size();
            seenTerm = stamp;
            seenLines = java.util.List.copyOf(lines);
            scroll.toEnd();
        }
        int y = scroll.begin(ui, 0, 0, ui.w(), bodyH);
        int top = y, width = scroll.innerWidth() - 36;
        if (entries.isEmpty() && lines.isEmpty() && said.isEmpty() && live.isEmpty())
            y += ui.wrapped(0, y, scroll.innerWidth(), Component.translatable("gui.feedback.computer.log_empty"), skin.dim()) * Ui.LINE;
        for (ComputerBlockEntity.LogEntry e : entries) {
            ui.text(4, y, ComputerScreen.clockText(e.time()), skin.dim());
            y += ui.wrapped(36, y, width, text(e), e.key().equals("power_off") || e.key().equals("refused") || e.key().equals("cron_fail") || e.key().startsWith("net_lost") || e.key().startsWith("net_no_") || e.key().equals("net_too_big") || e.key().equals("net_empty") ? skin.warn() : skin.ink()) * Ui.LINE;
        }
        if (!lines.isEmpty()) {
            y += 4;
            ui.text(4, y, Component.translatable("gui.feedback.computer.messages"), skin.dim());
            y += 11;
            for (var l : lines)
                y += ui.wrapped(4, y, scroll.innerWidth() - 4, io.github.soundgoodizerfan.feedback.control.controller.FeedtapeText.line(l),
                        l.key() == null || l.key().isEmpty() ? skin.ink() : skin.warn()) * Ui.LINE;
        }
        if (!said.isEmpty() || !live.isEmpty() || !local.isEmpty())
            y += 4;
        for (java.util.List<Component> block : java.util.List.of(said, live, local))
            for (Component c : block)
                y += ui.wrapped(4, y, scroll.innerWidth() - 4, c, error(c) ? skin.warn() : skin.ink()) * Ui.LINE;
        scroll.end(ui, y - top + 4);
    }

    @Override
    protected boolean mouseScrolled(double lx, double ly, double wheel) {
        return scroll.scrolled(lx, ly, wheel);
    }
}

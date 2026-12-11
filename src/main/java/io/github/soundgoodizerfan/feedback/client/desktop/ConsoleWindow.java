// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;

import net.minecraft.network.chat.Component;

/**
 * The Console app: what the Computer did, newest at the bottom (programs started and stopped, things switched, power lost and back,
 * media moved), then what the running program printed and why it stopped.
 */
final class ConsoleWindow extends DesktopWindow {

    private final ComputerContext ctx;
    private final ScrollArea scroll = new ScrollArea();
    private int seen = -1;
    private java.util.List<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line> seenLines = java.util.List.of();

    ConsoleWindow(ComputerContext ctx) {
        super(30, 14, 250, 140, 170, 80, true);
        this.ctx = ctx;
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.console");
    }

    @Override
    public Glyph glyph() {
        return Glyph.CONSOLE;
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
        if (entries.isEmpty() && lines.isEmpty()) {
            ui.wrapped(0, 0, ui.w(), Component.translatable("gui.feedback.computer.log_empty"), skin.dim());
            return;
        }
        if (entries.size() != seen || !lines.equals(seenLines)) {
            seen = entries.size();
            seenLines = java.util.List.copyOf(lines);
            scroll.toEnd();
        }
        int y = scroll.begin(ui, 0, 0, ui.w(), ui.h());
        int top = y, width = scroll.innerWidth() - 36;
        for (ComputerBlockEntity.LogEntry e : entries) {
            ui.text(4, y, ComputerScreen.clockText(e.time()), skin.dim());
            y += ui.wrapped(36, y, width, text(e), e.key().equals("power_off") || e.key().equals("refused") || e.key().startsWith("net_lost") || e.key().startsWith("net_no_") || e.key().equals("net_too_big") || e.key().equals("net_empty") ? skin.warn() : skin.ink()) * Ui.LINE;
        }
        if (!lines.isEmpty()) {
            y += 4;
            ui.text(4, y, Component.translatable("gui.feedback.computer.messages"), skin.dim());
            y += 11;
            for (var l : lines)
                y += ui.wrapped(4, y, scroll.innerWidth() - 4, io.github.soundgoodizerfan.feedback.control.controller.FeedtapeText.line(l),
                        l.key() == null || l.key().isEmpty() ? skin.ink() : skin.warn()) * Ui.LINE;
        }
        scroll.end(ui, y - top + 4);
    }

    @Override
    protected boolean mouseScrolled(double lx, double ly, double wheel) {
        return scroll.scrolled(lx, ly, wheel);
    }
}

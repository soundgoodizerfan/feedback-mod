// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.tooltip.Readout;

import net.minecraft.network.chat.Component;

/** The Monitor app: the running program's top-level variables, its messages, and the sensors linked to the Computer. */
final class MonitorWindow extends DesktopWindow {

    private final ComputerContext ctx;
    private final ScrollArea scroll = new ScrollArea();

    MonitorWindow(ComputerContext ctx) {
        super(60, 14, 180, 140, 140, 90, true);
        this.ctx = ctx;
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.monitor");
    }

    @Override
    public Glyph glyph() {
        return Glyph.MONITOR;
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        ComputerBlockEntity linked = ctx.computer();
        if ((linked == null || linked.globals().isEmpty() && linked.lines().isEmpty() && linked.attached().isEmpty())) {
            ui.wrapped(0, 0, ui.w(), Component.translatable("gui.feedback.computer.nothing_running"), skin.dim());
            return;
        }
        int w = ui.w();
        int y = scroll.begin(ui, 0, 0, w, ui.h());
        int inner = scroll.innerWidth();
        int top = y;
        ui.text(4, y, Component.translatable("gui.feedback.computer.variables"), skin.dim());
        y += 11;
        var globals = linked == null ? java.util.Map.<String, String>of() : linked.globals();
        for (var e : globals.entrySet()) {
            ui.row(4, y, inner - 4, e.getKey(), e.getValue(), skin.accent());
            y += Ui.LINE;
        }
        if (globals.isEmpty()) {
            ui.text(4, y, Component.translatable("gui.feedback.computer.no_variables"), skin.dim());
            y += Ui.LINE;
        }
        var lines = linked == null ? java.util.List.<io.github.soundgoodizerfan.feedback.control.feedtape.Runtime.Line>of() : linked.lines();
        if (!lines.isEmpty()) {
            y += 4;
            ui.text(4, y, Component.translatable("gui.feedback.computer.messages"), skin.dim());
            y += 11;
            for (var l : lines) {
                ui.clipped(4, y, inner - 4, io.github.soundgoodizerfan.feedback.control.controller.FeedtapeText.line(l).getString(), l.key() == null || l.key().isEmpty() ? skin.ink() : skin.warn());
                y += Ui.LINE;
            }
        }
        if (linked != null && !linked.attached().isEmpty()) {
            y += 4;
            ui.text(4, y, Component.translatable("gui.feedback.computer.linked_sensors"), skin.dim());
            y += 11;
            for (ComputerBlockEntity.Attached a : linked.attached()) {
                String text = a.quantity() == Quantity.STATE ? (a.value() > 0.5f ? "on" : "off") : Readout.figure(a.quantity(), a.value());
                ui.row(4, y, inner - 4, a.quantity().getSerializedName(), text, skin.accent());
                y += Ui.LINE;
            }
        }
        scroll.end(ui, y - top + 4);
    }

    @Override
    protected boolean mouseScrolled(double lx, double ly, double wheel) {
        return scroll.scrolled(lx, ly, wheel);
    }
}

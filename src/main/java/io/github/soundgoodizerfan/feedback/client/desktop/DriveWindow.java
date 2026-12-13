// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.computer.ComputerActionPayload;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerApps;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerFiles;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBays;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The Drive app: the medium in the drive icon last opened, what is on it, and Edit, Run or Stop, and Eject. */
final class DriveWindow extends DesktopWindow {

    private final ComputerContext ctx;
    private Button edit, run, eject;

    DriveWindow(ComputerContext ctx) {
        super(10, 6, 170, 112, 140, 100, true);
        this.ctx = ctx;
    }

    @Override
    public Component title() {
        int d = ctx.drive();
        return Component.translatable("gui.feedback.computer.drive", (char) ('A' + d) + ":");
    }

    @Override
    public Glyph glyph() {
        return Glyph.DRIVE;
    }

    @Override
    protected void build(GuiSkin skin) {
        edit = add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.edit"), b -> {
            ctx.send(ComputerActionPayload.EDIT, ctx.drive());
            desktop().open("editor");
        }, 0, 0, 48, 14), 0, 0);
        run = add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.run"),
                b -> ctx.send(ComputerActionPayload.RUN, ctx.drive()), 0, 0, 48, 14), 0, 0);
        eject = add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.eject"),
                b -> ctx.send(ComputerActionPayload.EJECT, ctx.drive()), 0, 0, 48, 14), 0, 0);
    }

    @Override
    protected void layout(int cw, int ch) {
        place(edit, 0, ch - 16);
        place(run, 52, ch - 16);
        place(eject, 104, ch - 16);
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        int d = ctx.drive();
        ItemStack medium = ctx.menu().volume(d);
        boolean editing = ctx.computer() != null && ctx.computer().editing();
        boolean has = !medium.isEmpty();
        boolean app = ComputerApps.isApp(medium);
        edit.visible = has && !app;
        edit.active = has && !editing;
        run.visible = has && !app;
        run.active = !editing;
        eject.visible = has;
        eject.active = !editing;

        int w = ui.w();
        GuiSkin skin = ui.skin();
        if (!has) {
            ui.wrapped(0, 0, w, Component.translatable("gui.feedback.computer.empty"), skin.dim());
            return;
        }
        ui.item(medium, 0, 0);
        ui.clipped(22, 4, w - 22, medium.getHoverName().getString(), skin.ink());
        if (app) {
            String id = ComputerApps.idOf(medium);
            boolean dormant = id != null && !ComputerScreen.has(ctx.menu(), id) && ComputerScreen.holds(ctx.menu(), id);
            ui.wrapped(0, 24, w, Component.translatable(dormant ? "gui.feedback.computer.app_dormant" : "gui.feedback.computer.app_hint"),
                    dormant ? skin.warn() : skin.accent());
            String how = "gui.feedback.computer.app_how." + id;
            if (id != null && !dormant && net.minecraft.client.resources.language.I18n.exists(how))
                ui.wrapped(0, 24 + 10 * (Component.translatable("gui.feedback.computer.app_hint").getString().length() * 6 / Math.max(1, w) + 2), w, Component.translatable(how), skin.dim());
            return;
        }
        String text = medium.getOrDefault(FDataComponents.PROGRAM.get(), "");
        int cap = ComputerFiles.capacity(medium);
        if (cap > 0)
            ui.text(0, 14, Component.translatable("gui.feedback.computer.entries", ComputerFiles.entries(medium), cap), skin.dim());
        if (text.isEmpty()) {
            ui.text(0, 24, Component.translatable(ComputerFiles.list(medium).isEmpty() ? "gui.feedback.computer.blank" : "gui.feedback.computer.files_only"), skin.dim());
            return;
        }
        ui.wrapped(0, 24, w, Component.translatable("gui.feedback.computer.program", text.lines().count(), text.length()), skin.ink());
        ui.text(0, 35, Component.translatable("gui.feedback.computer.stored"), skin.dim());
        ui.text(0, 47, Component.translatable("gui.feedback.computer.memory_use"), skin.dim());
        ui.bar(0, 58, w, 5, text.length() / (float) io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX);
        if (editing)
            ui.text(0, 66, Component.translatable("gui.feedback.computer.editing"), skin.accent());
    }
}

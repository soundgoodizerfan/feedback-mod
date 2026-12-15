// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.minigame.MinigameScreens;

import net.minecraft.network.chat.Component;

/**
 * The Edutainment app: the two research games played for fun. Each button opens the game's own screen over the Computer's screen in practice
 * mode ({@link MinigameScreens#openPractice}): the same rules and the same screen the Research Table plays, on a built-in subject, with nothing
 * sent to the server, so no research is done, no ink or specimen is spent and nothing is earned. Closing the game returns to the desktop.
 */
final class EdutainmentWindow extends DesktopWindow {

    private final ComputerContext ctx;

    EdutainmentWindow(ComputerContext ctx) {
        super(60, 20, 170, 96, 170, 96, false);
        this.ctx = ctx;
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.edutainment");
    }

    @Override
    public Glyph glyph() {
        return Glyph.LIBRARY;
    }

    @Override
    protected void build(GuiSkin skin) {
        add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.edutainment.treatise"), b -> ctx.practice(0), 0, 0, 150, 16), 0, 36);
        add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.edutainment.rite"), b -> ctx.practice(1), 0, 0, 150, 16), 0, 56);
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        ui.wrapped(0, 0, ui.w(), Component.translatable("gui.feedback.computer.edutainment.intro"), ui.skin().ink());
    }
}

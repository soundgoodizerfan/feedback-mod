// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.SkinnedScreen;
import io.github.soundgoodizerfan.feedback.client.gui.TerminalLook;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerMenu;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerSettings;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * What a Computer opens to without the Desktop installed: one full-screen Terminal and nothing else. Everything on it is a character of the
 * grid (the panel behind is the glass); there are no windows, icons or widgets. Installing the Desktop App Disk opens the {@link ComputerScreen}.
 */
public class TerminalScreen extends SkinnedScreen<ComputerMenu> implements TermContext {

    private final TerminalWindow term = new TerminalWindow(this);
    private final Ui ui = new Ui(net.minecraft.client.Minecraft.getInstance().font);
    private ComputerSettings settings;

    public TerminalScreen(ComputerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ComputerScreen.skinFor(ComputerScreen.settingsOf(menu)));
        settings = ComputerScreen.settingsOf(menu);
    }

    @Override
    protected void init() {
        imageWidth = Math.min(width - 16, 440);
        imageHeight = Math.min(height - 16, 250);
        super.init();
        term.opened();
    }

    @Override
    public void removed() {
        term.closed();
        super.removed();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        term.tick();
    }

    @Override
    public ComputerMenu menu() {
        return menu;
    }

    @Override
    public ComputerBlockEntity computer() {
        return menu.getComputer();
    }

    @Override
    protected boolean typing() {
        return true;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        ComputerBlockEntity computer = menu.getComputer();
        if (computer != null)
            settings = computer.settings();
        TerminalLook.effects(settings.scanlines(), settings.glow(), settings.band(), settings.boot());
        skin.panel(g, leftPos, topPos, imageWidth, imageHeight);
        int x = leftPos + 8, y = topPos + 8, w = imageWidth - 16, h = imageHeight - 16;
        g.fill(x, y, x + w, y + h, 0xFF050805);
        g.enableScissor(x + 2, y + 2, x + w - 2, y + h - 2);
        ui.begin(g, skin, x + 2, y + 2, w - 4, h - 4);
        term.render(ui, mx - x - 2, my - y - 2);
        g.disableScissor();
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return closing() || key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && term.keyPressed(key, scan, modifiers) || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return closing() || term.charTyped(c, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        return settled() && term.mouseScrolled(0, 0, sy) || super.mouseScrolled(mx, my, sx, sy);
    }
}

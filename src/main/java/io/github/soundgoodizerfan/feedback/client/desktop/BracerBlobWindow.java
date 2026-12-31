// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import net.minecraft.network.chat.Component;

/** The window of a blob that runs on an exo bracer: on a Computer it only says so. */
final class BracerBlobWindow extends DesktopWindow {

    private final Component title, note;

    BracerBlobWindow(String id) {
        super(40, 20, 180, 80, 120, 60, true);
        this.title = Component.translatable("gui.feedback.computer." + id);
        this.note = Component.translatable("gui.feedback.computer.bracer_blob", title);
    }

    @Override
    public Component title() {
        return title;
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        ui.wrapped(2, 4, ui.w() - 4, note, ui.skin().accent());
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.computer.ComputerSettings;

/** What the Computer's apps may ask of the desktop they run on: the Computer's state, and the few things an app can make happen. */
interface ComputerContext extends TermContext {

    /** Sends a {@link io.github.soundgoodizerfan.feedback.control.computer.ComputerActionPayload} action for {@code drive}. */
    void send(int action, int drive);

    /** Sends a {@link io.github.soundgoodizerfan.feedback.control.computer.ComputerFileActionPayload} op: a file on the internal disk (by {@code index}) or a bay ({@code drive}). */
    void sendFile(int op, int index, int drive);

    /** Whether a colour screen is fitted: the Desktop is in a theme's full-colour skin and the phosphor and CRT settings do nothing. */
    default boolean colourScreen() {
        return false;
    }

    /** Whether the running Desktop disk brings a wallpaper of its own, offered after the usual ones (needs a colour screen). */
    default boolean themeWallpaper() {
        return false;
    }

    /** The drive icon last opened (0 to 3). */
    int drive();

    void showDrive(int drive);

    ComputerSettings settings();

    /** Applies new settings at once on this screen and sends them to the server. */
    void change(ComputerSettings settings);

    /** Whether a disk with this app is in a bay. */
    boolean installed(String id);

    /** Plays a research game for fun over this screen: {@code kind} 0 the treatise cards, 1 the rite. Nothing is sent to the server. */
    default void practice(int kind) {
    }

    /** A short notice in the desktop's corner. */
    void toast(net.minecraft.network.chat.Component text);
}

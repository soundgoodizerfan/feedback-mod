// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

/**
 * How the Desktop is laid out, one layer below the {@code GuiSkin} that colours it: where the panel sits, how the launcher Menu lists apps
 * and how a window's title is set. The Desktop disk the Computer runs picks the theme ({@code ComputerApps} job {@code desktop}); the
 * windows and their contents are the same under every theme. A theme is plain data: add a field here and read it where it matters.
 *
 * @param id          the app id of the disk that brings it
 * @param barTop      the panel (launcher, task buttons, tray) is along the top, and the Menu opens below it
 * @param gridMenu    the Menu is a wide grid of apps, three columns or more, instead of a list
 * @param centredTitle a window's title is centred in its title bar
 */
record DesktopTheme(String id, boolean barTop, boolean gridMenu, boolean centredTitle) {

    static final DesktopTheme DEFAULT = new DesktopTheme("desktop", false, false, false);

    /** A top panel with an overview grid, flat; the muted palette waits for its skin. */
    static final DesktopTheme KOBALD = new DesktopTheme("kobald", true, true, true);

    /** The theme the Desktop disk {@code id} brings; the default for an id with none. */
    static DesktopTheme of(String id) {
        return KOBALD.id.equals(id) ? KOBALD : DEFAULT;
    }
}

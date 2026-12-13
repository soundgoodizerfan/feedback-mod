// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;

/**
 * How the Desktop is laid out, one layer below the {@code GuiSkin} that colours it: where the panel sits, how the launcher Menu lists apps
 * and how a window's title is set. The Desktop disk the Computer runs picks the theme ({@code ComputerApps} job {@code desktop}); the
 * windows and their contents are the same under every theme. A theme is plain data: add a field here and read it where it matters.
 *
 * @param id          the app id of the disk that brings it
 * @param barTop      the panel (launcher, task buttons, tray) is along the top, and the Menu opens below it
 * @param gridMenu    the Menu is a wide grid of apps, three columns or more, instead of a list
 * @param centredTitle a window's title is centred in its title bar
 * @param colour      the full-colour skin a Computer with a colour screen fitted draws this Desktop in
 */
record DesktopTheme(String id, boolean barTop, boolean gridMenu, boolean centredTitle, GuiSkin colour) {

    static final DesktopTheme DEFAULT = new DesktopTheme("desktop", false, false, false,
            GuiSkin.flat("COLOUR_DESKTOP", 0xFFE4E7EB, 0xFF8B93A1, 0xFF4FC1A6, 0xFFFFB02E, 0xFF14161A, 0xFF3A3F4A, 0xFF22262D));

    /** A top panel with an overview grid, flat, in a muted slate palette that a colour screen shows. */
    static final DesktopTheme KOBALD = new DesktopTheme("kobald", true, true, true,
            GuiSkin.flat("COLOUR_KOBALD", 0xFFD8DEE9, 0xFF8190A5, 0xFF81A1C1, 0xFFEBCB8B, 0xFF1B1F27, 0xFF3B4252, 0xFF2B303B));

    /** The theme the Desktop disk {@code id} brings; the default for an id with none. */
    static DesktopTheme of(String id) {
        return KOBALD.id.equals(id) ? KOBALD : DEFAULT;
    }
}

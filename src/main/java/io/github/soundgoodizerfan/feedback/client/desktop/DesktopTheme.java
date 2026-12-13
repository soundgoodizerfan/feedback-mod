// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;

/**
 * How the Desktop is laid out, one layer below the {@code GuiSkin} that colours it: where the panel sits, how the launcher Menu lists apps,
 * how a window's chrome is set and what the panel is made of. The Desktop disk the Computer runs picks the theme ({@code ComputerApps} job
 * {@code desktop}); the windows and their contents are the same under every theme. A theme is plain data: add a field here and read it
 * where it matters. The colour fields (title, launcher) apply only on a colour screen.
 *
 * @param id            the app id of the disk that brings it
 * @param barTop        the panel (launcher, task buttons, tray) is along the top, and the Menu opens below it
 * @param gridMenu      the Menu is a wide grid of apps, three columns or more, instead of a list
 * @param centredTitle  a window's title is centred in its title bar
 * @param colour        the full-colour skin a Computer with a colour screen fitted draws this Desktop in
 * @param buttonsLeft   a window's close, minimise, maximise and fullscreen buttons sit at the left of its title bar
 * @param searchMenu    the Menu is a compact list with a search line: type to narrow it, Enter opens the first match
 * @param dock          the panel holds no task buttons; a dock of app icons runs along the bottom of the work area instead
 * @param translucent   the panel lets the wallpaper show through
 * @param titleFrom     colour of the top of a window's title bar, or 0 for the skin's plaque
 * @param titleTo       colour of the bottom of it
 * @param launcher      colour of the launcher button, or 0 for the skin's own
 * @param bliss         the theme brings a wallpaper of its own (a sky over green hills)
 */
record DesktopTheme(String id, boolean barTop, boolean gridMenu, boolean centredTitle, GuiSkin colour, boolean buttonsLeft, boolean searchMenu,
                    boolean dock, boolean translucent, int titleFrom, int titleTo, int launcher, boolean bliss) {

    static final DesktopTheme DEFAULT = new DesktopTheme("desktop", false, false, false,
            GuiSkin.flat("COLOUR_DESKTOP", 0xFFE4E7EB, 0xFF8B93A1, 0xFF4FC1A6, 0xFFFFB02E, 0xFF14161A, 0xFF3A3F4A, 0xFF22262D),
            false, false, false, false, 0, 0, 0, false);

    /** A top panel with an overview grid, flat, in a muted slate palette that a colour screen shows. */
    static final DesktopTheme KOBALD = new DesktopTheme("kobald", true, true, true,
            GuiSkin.flat("COLOUR_KOBALD", 0xFFD8DEE9, 0xFF8190A5, 0xFF81A1C1, 0xFFEBCB8B, 0xFF1B1F27, 0xFF3B4252, 0xFF2B303B),
            false, false, false, false, 0, 0, 0, false);

    /** A translucent bottom panel with a compact Menu and a search line, blue accent. */
    static final DesktopTheme KED = new DesktopTheme("ked", false, false, false,
            GuiSkin.flat("COLOUR_KED", 0xFFE9ECEF, 0xFF93A0AD, 0xFF39A0E6, 0xFFF2A33A, 0xFF16191D, 0xFF2F373F, 0xFF20262C),
            false, true, false, true, 0, 0, 0, false);

    /** A thin top menu bar, a dock of icons along the bottom and window buttons at the left. */
    static final DesktopTheme MACOUN = new DesktopTheme("macoun", true, false, true,
            GuiSkin.flat("COLOUR_MACOUN", 0xFFEDEDED, 0xFF9A9A9F, 0xFF0A84FF, 0xFFFF9F0A, 0xFF1C1C1E, 0xFF3A3A3C, 0xFF2C2C2E),
            true, false, true, false, 0, 0, 0, false);

    /** Blue title bars, a green Start button on a bottom panel, a beige face and a sky-and-hills wallpaper of its own. */
    static final DesktopTheme PORTHOLEZ = new DesktopTheme("portholez", false, false, false,
            GuiSkin.flat("COLOUR_PORTHOLEZ", 0xFF1B1B1B, 0xFF6B6B63, 0xFF245EDC, 0xFFC03030, 0xFFFFFFFF, 0xFF7F9DB9, 0xFFECE9D8),
            false, false, false, false, 0xFF3F8CF3, 0xFF0A4FD6, 0xFF3C9B2E, true);

    private static final DesktopTheme[] ALL = {DEFAULT, KOBALD, KED, MACOUN, PORTHOLEZ};

    /** The theme the Desktop disk {@code id} brings; the default for an id with none. */
    static DesktopTheme of(String id) {
        for (DesktopTheme t : ALL)
            if (t.id.equals(id))
                return t;
        return DEFAULT;
    }
}

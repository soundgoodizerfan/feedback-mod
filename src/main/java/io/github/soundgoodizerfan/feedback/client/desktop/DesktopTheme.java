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
 * @param colour        the full-colour skin a Computer with a colour screen fitted draws this Desktop in by default (one of {@code light} and {@code dark})
 * @param light         the theme's light skin, and {@code dark} its dark one: the Settings Palette tab picks either for any theme
 * @param buttonsLeft   a window's close, minimise, maximise and fullscreen buttons sit at the left of its title bar
 * @param searchMenu    the Menu is a compact list with a search line: type to narrow it, Enter opens the first match
 * @param dock          the panel holds no task buttons; a dock of app icons runs along the bottom of the work area instead
 * @param translucent   the panel lets the wallpaper show through
 * @param titleFrom     colour of the top of a window's title bar, or 0 for the skin's plaque
 * @param titleTo       colour of the bottom of it
 * @param launcher      colour of the launcher button, or 0 for the skin's own
 * @param bliss         the theme brings a wallpaper of its own (a sky over green hills)
 * @param real          on a colour screen, the Desktop is drawn as the product it imitates (rounded windows, shadows, its own chrome) instead of
 *                      the shared flat frame
 * @param icons         how an app's glyph is dressed on a colour screen
 */
record DesktopTheme(String id, boolean barTop, boolean gridMenu, boolean centredTitle, GuiSkin colour, GuiSkin light, GuiSkin dark, boolean buttonsLeft,
                    boolean searchMenu, boolean dock, boolean translucent, int titleFrom, int titleTo, int launcher, boolean bliss, boolean real, Icons icons) {

    /** How an app's glyph is dressed on a colour screen. */
    enum Icons {
        /** The bare glyph in its hue. */
        PLAIN,
        /** A flat rounded tile in the hue with a white glyph. */
        FLAT,
        /** A thin ring and the glyph in its hue, no fill. */
        LINE,
        /** A rounded tile shaded from light to dark, with a white glyph. */
        GLOSS,
        /** A small bevelled tile with a white rim and a glyph with a drop shadow. */
        BEVEL
    }

    private static final int[] GNOME = {0xFFE01B24, 0xFFFF7800, 0xFFF5C211, 0xFF33D17A, 0xFF00B8D4, 0xFF3584E4, 0xFF9141AC};
    private static final int[] BREEZE = {0xFFDA4453, 0xFFF67400, 0xFFFDBC4B, 0xFF27AE60, 0xFF1ABC9C, 0xFF3DAEE9, 0xFF9B59B6};
    private static final int[] APPLE_LIGHT = {0xFFFF3B30, 0xFFFF9500, 0xFFFFCC00, 0xFF34C759, 0xFF5AC8FA, 0xFF0A84FF, 0xFFAF52DE};
    private static final int[] APPLE_DARK = {0xFFFF453A, 0xFFFF9F0A, 0xFFFFD60A, 0xFF32D74B, 0xFF64D2FF, 0xFF0A84FF, 0xFFBF5AF2};
    private static final int[] LUNA = {0xFFC03030, 0xFFE0802A, 0xFFE8C020, 0xFF3C9B2E, 0xFF2AA8C8, 0xFF245EDC, 0xFF7A4CB8};

    private static final GuiSkin DEFAULT_DARK = GuiSkin.flat("COLOUR_DESKTOP", 0xFFE4E7EB, 0xFF8B93A1, 0xFF4FC1A6, 0xFFFFB02E, 0xFF14161A, 0xFF3A3F4A, 0xFF22262D);
    private static final GuiSkin DEFAULT_LIGHT = GuiSkin.flat("COLOUR_DESKTOP_LIGHT", 0xFF1B1F24, 0xFF5B6470, 0xFF1F9E85, 0xFFD98A00, 0xFFFFFFFF, 0xFFC5CBD3, 0xFFEEF0F3);
    private static final GuiSkin KOBALD_DARK = GuiSkin.flat("COLOUR_KOBALD", GNOME, 0xFFD8DEE9, 0xFF8190A5, 0xFF3584E4, 0xFFEBCB8B, 0xFF1B1F27, 0xFF3B4252, 0xFF2B303B);
    private static final GuiSkin KOBALD_LIGHT = GuiSkin.flat("COLOUR_KOBALD_LIGHT", GNOME, 0xFF2E3436, 0xFF77767B, 0xFF3584E4, 0xFFE5A50A, 0xFFFFFFFF, 0xFFC0BFBC, 0xFFEBEBEB);
    private static final GuiSkin KED_LIGHT = GuiSkin.flat("COLOUR_KED_LIGHT", BREEZE, 0xFF232629, 0xFF7F8C8D, 0xFF3DAEE9, 0xFFF67400, 0xFFFCFCFC, 0xFFBDC3C7, 0xFFEFF0F1);
    private static final GuiSkin KED_DARK = GuiSkin.flat("COLOUR_KED", BREEZE, 0xFFEFF0F1, 0xFF7F8C8D, 0xFF3DAEE9, 0xFFF67400, 0xFF1B1E20, 0xFF4D4D4D, 0xFF31363B);
    private static final GuiSkin HONEYCRISP_LIGHT = GuiSkin.flat("COLOUR_HONEYCRISP", APPLE_LIGHT, 0xFF1D1D1F, 0xFF6E6E73, 0xFF0A84FF, 0xFFFF9F0A, 0xFFFFFFFF, 0xFFC7C7CC, 0xFFF2F2F7);
    private static final GuiSkin HONEYCRISP_DARK = GuiSkin.flat("COLOUR_HONEYCRISP_DARK", APPLE_DARK, 0xFFF5F5F7, 0xFF98989D, 0xFF0A84FF, 0xFFFF9F0A, 0xFF1C1C1E, 0xFF38383A, 0xFF2C2C2E);
    private static final GuiSkin PORTHOLEZ_LIGHT = GuiSkin.flat("COLOUR_PORTHOLEZ", LUNA, 0xFF1B1B1B, 0xFF6B6B63, 0xFF245EDC, 0xFFC03030, 0xFFFFFFFF, 0xFF7F9DB9, 0xFFECE9D8);
    private static final GuiSkin PORTHOLEZ_DARK = GuiSkin.flat("COLOUR_PORTHOLEZ_DARK", LUNA, 0xFFEDEDED, 0xFFA0A0A0, 0xFF3A7BEF, 0xFFE04040, 0xFF1E1E1E, 0xFF5A5A5A, 0xFF33363C);

    static final DesktopTheme DEFAULT = new DesktopTheme("desktop", false, false, false, DEFAULT_DARK, DEFAULT_LIGHT, DEFAULT_DARK,
            false, false, false, false, 0, 0, 0, false, false, Icons.PLAIN);

    /** A top panel with an overview grid, flat, GNOME-blue accent; dark by default. */
    static final DesktopTheme KOBALD = new DesktopTheme("kobald", true, true, true, KOBALD_DARK, KOBALD_LIGHT, KOBALD_DARK,
            false, false, false, false, 0, 0, 0, true, true, Icons.FLAT);

    /** A translucent bottom panel with a compact Menu and a search line, Breeze blue; light by default. */
    static final DesktopTheme KED = new DesktopTheme("ked", false, false, false, KED_LIGHT, KED_LIGHT, KED_DARK,
            false, true, false, true, 0, 0, 0, true, true, Icons.LINE);

    /** A thin top menu bar, a dock of icons along the bottom and window buttons at the left; light by default. */
    static final DesktopTheme HONEYCRISP = new DesktopTheme("honeycrisp", true, false, true, HONEYCRISP_LIGHT, HONEYCRISP_LIGHT, HONEYCRISP_DARK,
            true, false, true, false, 0, 0, 0, true, true, Icons.GLOSS);

    /** Blue title bars, a green Start button on a bottom panel, a beige face and a sky-and-hills wallpaper of its own. */
    static final DesktopTheme PORTHOLEZ = new DesktopTheme("portholez", false, false, false, PORTHOLEZ_LIGHT, PORTHOLEZ_LIGHT, PORTHOLEZ_DARK,
            false, false, false, false, 0xFF3F8CF3, 0xFF0A4FD6, 0xFF3C9B2E, true, true, Icons.BEVEL);

    private static final DesktopTheme[] ALL = {DEFAULT, KOBALD, KED, HONEYCRISP, PORTHOLEZ};

    /** The theme the Desktop disk {@code id} brings; the default for an id with none. */
    static DesktopTheme of(String id) {
        for (DesktopTheme t : ALL)
            if (t.id.equals(id))
                return t;
        return DEFAULT;
    }
}

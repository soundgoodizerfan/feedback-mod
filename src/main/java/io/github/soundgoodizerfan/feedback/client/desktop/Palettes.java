// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerSettings.Palette;

/**
 * The named palettes a colour screen can wear instead of its Desktop disk's own colours. Three published colour schemes, each used as plain
 * colour numbers under its own in-world name:
 * <ul>
 * <li>{@code Swede}: the Nord palette (Sven Greb, MIT, https://github.com/nordtheme/nord): Polar Night greys, Snow Storm text and the Frost
 * and Aurora accents.</li>
 * <li>{@code Mochat}: the Catppuccin Mocha palette (Catppuccin, MIT, https://github.com/catppuccin/palette).</li>
 * <li>{@code Gruvebin}: the Gruvbox dark palette (morhetz, MIT/X11 per its README, https://github.com/morhetz/gruvbox).</li>
 * </ul>
 * The roles of the seven skin colours (ink, dim, accent, warn, well, trim, plate) are this mod's choice; the numbers are theirs.
 */
final class Palettes {

    private static final GuiSkin SWEDE = GuiSkin.flat("COLOUR_SWEDE",
            new int[] {0xFFBF616A, 0xFFD08770, 0xFFEBCB8B, 0xFFA3BE8C, 0xFF88C0D0, 0xFF81A1C1, 0xFFB48EAD},
            0xFFD8DEE9, 0xFF81A1C1, 0xFF88C0D0, 0xFFEBCB8B, 0xFF2E3440, 0xFF3B4252, 0xFF434C5E);
    private static final GuiSkin MOCHAT = GuiSkin.flat("COLOUR_MOCHAT",
            new int[] {0xFFF38BA8, 0xFFFAB387, 0xFFF9E2AF, 0xFFA6E3A1, 0xFF94E2D5, 0xFF89B4FA, 0xFFCBA6F7},
            0xFFCDD6F4, 0xFF9399B2, 0xFF89B4FA, 0xFFF9E2AF, 0xFF181825, 0xFF45475A, 0xFF313244);
    private static final GuiSkin GRUVEBIN = GuiSkin.flat("COLOUR_GRUVEBIN",
            new int[] {0xFFFB4934, 0xFFFE8019, 0xFFFABD2F, 0xFFB8BB26, 0xFF8EC07C, 0xFF83A598, 0xFFD3869B},
            0xFFEBDBB2, 0xFFA89984, 0xFFFABD2F, 0xFFFE8019, 0xFF1D2021, 0xFF504945, 0xFF3C3836);

    private Palettes() {
    }

    /** The skin for a palette choice; the Desktop disk's own colours, or its light or dark skin, for the three theme choices. */
    static GuiSkin skin(Palette palette, DesktopTheme theme) {
        return switch (palette) {
            case THEME -> theme.colour();
            case LIGHT -> theme.light();
            case DARK -> theme.dark();
            case SWEDE -> SWEDE;
            case MOCHAT -> MOCHAT;
            case GRUVEBIN -> GRUVEBIN;
        };
    }
}

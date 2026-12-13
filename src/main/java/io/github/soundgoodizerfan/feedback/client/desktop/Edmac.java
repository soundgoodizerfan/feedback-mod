// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.function.Consumer;

/**
 * Edmac, a chord editor: always inserting, every command a Ctrl chord. Ctrl+F, B, N and P move by character and line, Ctrl+A and Ctrl+E go
 * to the line's ends, Ctrl+V pages down, Ctrl+D deletes a character, Ctrl+K kills the rest of the line (or its break), Ctrl+Y yanks it back,
 * Ctrl+S searches, Ctrl+G cancels. Ctrl+X starts a two-key chord: Ctrl+S writes the file, Ctrl+C leaves, then {@code p} prints it to a bay,
 * {@code e} erases a bay, {@code f} saves it as a function.
 */
final class Edmac extends Zepto {

    private boolean chord;

    Edmac(String path, String text, boolean writable, Consumer<String> save, Consumer<String> command, Consumer<String> function, Runnable exit) {
        super(path, text, writable, save, command, function, exit);
    }

    @Override
    String name() {
        return "edmac";
    }

    @Override
    String hints() {
        return "^X^S Save ^X^C Quit ^K Kill ^Y Yank ^S Search ^G Cancel ^X p Print e Erase f Func";
    }

    @Override
    String prompt() {
        return chord ? "C-x-" : null;
    }

    @Override
    boolean charTyped(char c) {
        if (chord && bayFor == 0 && !asking && !searching) {
            chord = false;
            switch (Character.toLowerCase(c)) {
                case 'p' -> askBay('p');
                case 'e' -> askBay('e');
                case 'f' -> saveFunction();
                default -> message = "C-x " + c + " is undefined";
            }
            return true;
        }
        return super.charTyped(c);
    }

    @Override
    boolean keyPressed(int key, int modifiers) {
        boolean ctrl = (modifiers & 2) != 0;
        if (asking || bayFor != 0 || searching)
            return super.keyPressed(key, modifiers);
        if (key == 256) {
            chord = false;
            return true;
        }
        if (!ctrl)
            return super.keyPressed(key, modifiers);
        if (chord) {
            chord = false;
            if (key == 83)
                write();
            else if (key == 67)
                leave();
            else if (key == 71) {
                message = "Quit";
            } else
                message = "C-x C-" + (char) key + " is undefined";
            return true;
        }
        String l = lines.get(row);
        switch (key) {
            case 88 -> chord = true;
            case 71 -> message = "Quit";
            case 70 -> super.keyPressed(262, 0);
            case 66 -> super.keyPressed(263, 0);
            case 78 -> super.keyPressed(264, 0);
            case 80 -> super.keyPressed(265, 0);
            case 65 -> col = 0;
            case 69 -> col = l.length();
            case 86 -> super.keyPressed(267, 0);
            case 68 -> super.keyPressed(261, 0);
            case 83 -> {
                searching = true;
                search = "";
            }
            case 75 -> {
                if (isWritable()) {
                    if (col < l.length()) {
                        cut = l.substring(col);
                        lines.set(row, l.substring(0, col));
                    } else if (row < lines.size() - 1) {
                        cut = "\n";
                        lines.set(row, l + lines.get(row + 1));
                        lines.remove(row + 1);
                    }
                    edited();
                }
            }
            case 89 -> {
                if (isWritable() && !cut.isEmpty()) {
                    if (cut.equals("\n")) {
                        lines.set(row, l.substring(0, col));
                        lines.add(row + 1, l.substring(col));
                        row++;
                        col = 0;
                    } else {
                        lines.set(row, l.substring(0, col) + cut + l.substring(col));
                        col += cut.length();
                    }
                    edited();
                }
            }
            default -> {
                return true;
            }
        }
        return true;
    }
}

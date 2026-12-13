// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.function.Consumer;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.TerminalLook;

/**
 * Zepto, the Terminal's text editor, laid out like nano: a title bar, the text, a message line and the key hints along the bottom, all
 * characters in the cells of a {@link TermGrid}. It edits one file's text in memory; Ctrl+O hands the text to {@code save} and the server's
 * answer comes back through {@link #saved}. Keys: arrows, Home, End, Page Up and Down move; Ctrl+K cuts the line, Ctrl+U pastes it, Ctrl+W
 * searches, Ctrl+O writes the file out, Ctrl+X leaves (asking first if there is anything unwritten). Ctrl+P and Ctrl+E ask for a bay letter and
 * send {@code print FILE a} or {@code erase a} to the shell; Ctrl+F saves the text as a function onto a blank Function Card in hand.
 */
class Zepto {

    final String path;
    final boolean writable;
    final Consumer<String> save;
    final Runnable exit;
    final Consumer<String> command, function;
    /** 'p' or 'e' while the bay letter for Print or Erase is being asked, else 0. */
    char bayFor;
    final ArrayList<String> lines = new ArrayList<>();
    int row, col, top, left;
    boolean modified, asking, searching, leaveAfterSave;
    String message = "", search = "", cut = "";

    Zepto(String path, String text, boolean writable, Consumer<String> save, Consumer<String> command,
            Consumer<String> function, Runnable exit) {
        this.path = path;
        this.writable = writable;
        this.save = save;
        this.exit = exit;
        this.command = command;
        this.function = function;
        for (String l : text.split("\n", -1))
            lines.add(l);
        if (lines.size() > 1 && lines.get(lines.size() - 1).isEmpty())
            lines.remove(lines.size() - 1);
        message = writable ? "" : "Read only: this file cannot be changed now";
    }

    String text() {
        return String.join("\n", lines);
    }

    /** The server's answer to a write: empty when it went through, else why not. */
    void saved(String failure) {
        if (failure.isEmpty()) {
            modified = false;
            message = "Wrote " + lines.size() + (lines.size() == 1 ? " line" : " lines");
            if (leaveAfterSave)
                exit.run();
        } else {
            message = failure;
        }
        leaveAfterSave = false;
    }

    void write() {
        if (!writable) {
            message = "Read only: nothing written";
            return;
        }
        message = "Writing...";
        save.accept(text());
    }

    void clampCol() {
        col = Math.max(0, Math.min(col, lines.get(row).length()));
    }

    void edited() {
        modified = true;
        message = "";
    }

    boolean charTyped(char c) {
        if (c < 32 || c == 127)
            return false;
        if (bayFor != 0) {
            char bay = Character.toLowerCase(c);
            if (bay >= 'a' && bay <= 'd') {
                bayJob(bayFor, bay);
                bayFor = 0;
            }
            return true;
        }
        if (asking) {
            if (c == 'y' || c == 'Y') {
                asking = false;
                leaveAfterSave = true;
                write();
            } else if (c == 'n' || c == 'N') {
                exit.run();
            }
            return true;
        }
        if (searching) {
            search += c;
            return true;
        }
        if (!writable)
            return true;
        String l = lines.get(row);
        lines.set(row, l.substring(0, col) + c + l.substring(col));
        col++;
        edited();
        return true;
    }

    boolean keyPressed(int key, int modifiers) {
        boolean ctrl = (modifiers & 2) != 0;
        if (asking) {
            if (key == 256 || ctrl && key == 67) {
                asking = false;
                message = "";
            }
            return true;
        }
        if (bayFor != 0) {
            if (key == 256 || ctrl && key == 67) {
                bayFor = 0;
                message = "";
            }
            return true;
        }
        if (searching) {
            if (key == 256 || ctrl && key == 67) {
                searching = false;
                message = "";
            } else if (key == 259 && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
            } else if (key == 257 || key == 335) {
                searching = false;
                find();
            }
            return true;
        }
        if (key == 256) {
            leave();
            return true;
        }
        if (ctrl) {
            switch (key) {
                case 79 -> write();
                case 88 -> leave();
                case 80 -> askBay('p');
                case 69 -> askBay('e');
                case 70 -> {
                    function.accept(text());
                    message = "Saving as a function...";
                }
                case 75 -> cutLine();
                case 85 -> pasteLine();
                case 87 -> {
                    searching = true;
                    search = "";
                }
                default -> {
                    return false;
                }
            }
            return true;
        }
        switch (key) {
            case 265 -> {
                if (row > 0)
                    row--;
                clampCol();
            }
            case 264 -> {
                if (row < lines.size() - 1)
                    row++;
                clampCol();
            }
            case 263 -> {
                if (col > 0)
                    col--;
                else if (row > 0) {
                    row--;
                    col = lines.get(row).length();
                }
            }
            case 262 -> {
                if (col < lines.get(row).length())
                    col++;
                else if (row < lines.size() - 1) {
                    row++;
                    col = 0;
                }
            }
            case 268 -> col = 0;
            case 269 -> col = lines.get(row).length();
            case 266 -> {
                row = Math.max(0, row - 10);
                clampCol();
            }
            case 267 -> {
                row = Math.min(lines.size() - 1, row + 10);
                clampCol();
            }
            case 257, 335 -> {
                if (writable) {
                    String l = lines.get(row);
                    lines.set(row, l.substring(0, col));
                    lines.add(row + 1, l.substring(col));
                    row++;
                    col = 0;
                    edited();
                }
            }
            case 259 -> {
                if (writable && col > 0) {
                    String l = lines.get(row);
                    lines.set(row, l.substring(0, col - 1) + l.substring(col));
                    col--;
                    edited();
                } else if (writable && row > 0) {
                    String prev = lines.get(row - 1);
                    lines.set(row - 1, prev + lines.get(row));
                    lines.remove(row);
                    row--;
                    col = prev.length();
                    edited();
                }
            }
            case 261 -> {
                if (writable && col < lines.get(row).length()) {
                    String l = lines.get(row);
                    lines.set(row, l.substring(0, col) + l.substring(col + 1));
                    edited();
                } else if (writable && row < lines.size() - 1) {
                    lines.set(row, lines.get(row) + lines.get(row + 1));
                    lines.remove(row + 1);
                    edited();
                }
            }
            case 258 -> charTyped(' ');
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Sends {@code print FILE bay} ({@code what} 'p') or {@code erase bay} ('e') to the shell. */
    void bayJob(char what, char bay) {
        command.accept((what == 'p' ? "print " + (path.contains(" ") ? "\"" + path + "\"" : path) + " " : "erase ") + bay);
        message = what == 'p' ? "Printing to bay " + bay : "Erasing bay " + bay;
    }

    void saveFunction() {
        function.accept(text());
        message = "Saving as a function...";
    }

    boolean isWritable() {
        return writable;
    }

    String path() {
        return path;
    }

    /** The name in the title bar. */
    String name() {
        return "zepto";
    }

    /** The key hints along the bottom. */
    String hints() {
        return "^O Write ^X Exit ^K Cut ^U Paste ^W Search ^P Print ^E Erase ^F Func";
    }

    /** A line that replaces the message line while an editor mode needs one, or null. */
    String prompt() {
        return null;
    }

    void askBay(char what) {
        bayFor = what;
        message = "";
    }

    void leave() {
        if (modified) {
            asking = true;
            message = "";
        } else {
            exit.run();
        }
    }

    void cutLine() {
        if (!writable)
            return;
        cut = lines.get(row);
        if (lines.size() > 1) {
            lines.remove(row);
            row = Math.min(row, lines.size() - 1);
        } else {
            lines.set(0, "");
        }
        clampCol();
        edited();
    }

    void pasteLine() {
        if (!writable || cut.isEmpty())
            return;
        lines.add(row, cut);
        row++;
        edited();
    }

    void find() {
        if (search.isEmpty())
            return;
        for (int i = 0; i < lines.size(); i++) {
            int r = (row + i) % lines.size();
            int from = i == 0 ? col + 1 : 0;
            int at = from > lines.get(r).length() ? -1 : lines.get(r).indexOf(search, from);
            if (at >= 0) {
                row = r;
                col = at;
                message = "";
                return;
            }
        }
        message = "\"" + search + "\" not found";
    }

    void render(Ui ui, GuiSkin skin) {
        int cols = TermGrid.cols(ui), rows = TermGrid.rows(ui);
        int body = Math.max(1, rows - 3);
        int glass = TerminalLook.shade(skin.ink(), 0.05f);
        if (row < top)
            top = row;
        if (row >= top + body)
            top = row - body + 1;
        if (col < left)
            left = col;
        if (col >= left + cols)
            left = col - cols + 1;

        String title = " " + name() + "  " + path + (modified ? "  [modified]" : "") + (writable ? "" : "  [read only]");
        TermGrid.inverse(ui, 0, 0, pad(title, cols), skin.ink(), glass);
        for (int i = 0; i < body && top + i < lines.size(); i++) {
            String l = lines.get(top + i);
            if (left < l.length())
                TermGrid.put(ui, 0, 1 + i, l.substring(left, Math.min(l.length(), left + cols)), skin.ink());
        }
        String line = bayFor != 0 ? (bayFor == 'p' ? "Print to which bay? (A-D, ^C = cancel)" : "Erase which bay? (A-D, ^C = cancel)")
                : asking ? "Save modified buffer? (Y = yes, N = no, ^C = cancel)" : searching ? "Search: " + search : prompt() != null && message.isEmpty() ? prompt() : message;
        TermGrid.put(ui, 0, rows - 2, line, asking || searching || bayFor != 0 || prompt() != null && message.isEmpty() ? skin.accent() : skin.warn());
        TermGrid.inverse(ui, 0, rows - 1, pad(hints(), cols), skin.dim(), glass);
        if (!asking && !searching && bayFor == 0 && System.currentTimeMillis() / 500 % 2 == 0) {
            String l = lines.get(row);
            int c = col - left;
            if (c >= 0 && c < cols)
                TermGrid.cursor(ui, c, 1 + row - top, col < l.length() ? l.charAt(col) : ' ', skin.ink(), glass);
        }
    }

    private static String pad(String s, int cols) {
        StringBuilder b = new StringBuilder(s.length() > cols ? s.substring(0, cols) : s);
        while (b.length() < cols)
            b.append(' ');
        return b.toString();
    }
}

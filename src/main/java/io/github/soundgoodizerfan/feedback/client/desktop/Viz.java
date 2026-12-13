// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.function.Consumer;

/**
 * Viz, a modal editor: it opens in Normal mode, where keys are commands, and types text only in Insert mode. Normal: h j k l move, w and b
 * jump words, 0 and $ go to the line's ends, gg and G to the file's, x deletes a character, D the rest of the line, dd cuts a line, yy copies
 * it, p and P put it back, i a I A o O start inserting, / searches and n repeats it, ZZ writes and leaves. A colon opens a command line:
 * {@code :w}, {@code :q}, {@code :q!}, {@code :wq}, {@code :print a}, {@code :erase a}, {@code :func}. Esc leaves Insert mode.
 */
final class Viz extends Zepto {

    private enum Mode { NORMAL, INSERT, EX, FIND }

    private Mode mode = Mode.NORMAL;
    private char pending;
    private String line = "";

    Viz(String path, String text, boolean writable, Consumer<String> save, Consumer<String> command, Consumer<String> function, Runnable exit) {
        super(path, text, writable, save, command, function, exit);
    }

    @Override
    String name() {
        return "viz";
    }

    @Override
    String hints() {
        return mode == Mode.INSERT ? "Esc Normal mode" : "i Insert  dd Cut  p Put  / Find  :w Write  :q Quit  :print a  :erase a  :func";
    }

    @Override
    String prompt() {
        return switch (mode) {
            case INSERT -> "-- INSERT --";
            case EX -> ":" + line;
            case FIND -> "/" + line;
            default -> pending != 0 ? String.valueOf(pending) : null;
        };
    }

    @Override
    boolean charTyped(char c) {
        if (bayFor != 0)
            return super.charTyped(c);
        if (c < 32 || c == 127)
            return false;
        switch (mode) {
            case INSERT -> {
                return super.charTyped(c);
            }
            case EX, FIND -> {
                if (line.length() < 60)
                    line += c;
                return true;
            }
            default -> normal(c);
        }
        return true;
    }

    @Override
    boolean keyPressed(int key, int modifiers) {
        boolean ctrl = (modifiers & 2) != 0;
        if (bayFor != 0)
            return super.keyPressed(key, modifiers);
        if (key == 256 || ctrl && key == 67) {
            if (mode == Mode.INSERT && col > 0)
                col--;
            mode = Mode.NORMAL;
            pending = 0;
            line = "";
            message = "";
            return true;
        }
        switch (mode) {
            case INSERT -> {
                return !ctrl && super.keyPressed(key, modifiers);
            }
            case EX, FIND -> {
                if (key == 259) {
                    if (line.isEmpty())
                        mode = Mode.NORMAL;
                    else
                        line = line.substring(0, line.length() - 1);
                } else if (key == 257 || key == 335) {
                    String entered = line;
                    Mode was = mode;
                    mode = Mode.NORMAL;
                    line = "";
                    if (was == Mode.EX)
                        ex(entered.trim());
                    else {
                        search = entered;
                        find();
                    }
                }
                return true;
            }
            default -> {
                if (key == 257 || key == 335) {
                    row = Math.min(lines.size() - 1, row + 1);
                    clampCol();
                    return true;
                }
                if (key == 259) {
                    col = Math.max(0, col - 1);
                    return true;
                }
                if (ctrl)
                    return true;
                return super.keyPressed(key, modifiers);
            }
        }
    }

    private void normal(char c) {
        String l = lines.get(row);
        if (pending != 0) {
            char was = pending;
            pending = 0;
            if (was == 'd' && c == 'd')
                cutLine();
            else if (was == 'y' && c == 'y') {
                cut = l;
                message = "1 line yanked";
            } else if (was == 'g' && c == 'g') {
                row = 0;
                clampCol();
            } else if (was == 'Z' && c == 'Z') {
                leaveAfterSave = true;
                write();
            }
            return;
        }
        switch (c) {
            case 'h' -> col = Math.max(0, col - 1);
            case 'l' -> col = Math.min(Math.max(0, l.length() - 1), col + 1);
            case 'j' -> {
                row = Math.min(lines.size() - 1, row + 1);
                clampCol();
            }
            case 'k' -> {
                row = Math.max(0, row - 1);
                clampCol();
            }
            case '0' -> col = 0;
            case '$' -> col = Math.max(0, l.length() - 1);
            case 'G' -> {
                row = lines.size() - 1;
                clampCol();
            }
            case 'w' -> {
                int i = col;
                while (i < l.length() && l.charAt(i) != ' ')
                    i++;
                while (i < l.length() && l.charAt(i) == ' ')
                    i++;
                col = Math.min(i, Math.max(0, l.length() - 1));
            }
            case 'b' -> {
                int i = Math.max(0, col - 1);
                while (i > 0 && l.charAt(i) == ' ')
                    i--;
                while (i > 0 && l.charAt(i - 1) != ' ')
                    i--;
                col = i;
            }
            case 'x' -> {
                if (isWritable() && col < l.length()) {
                    lines.set(row, l.substring(0, col) + l.substring(col + 1));
                    clampCol();
                    edited();
                }
            }
            case 'D' -> {
                if (isWritable()) {
                    lines.set(row, l.substring(0, col));
                    clampCol();
                    edited();
                }
            }
            case 'i' -> insert();
            case 'a' -> {
                col = Math.min(l.length(), col + 1);
                insert();
            }
            case 'I' -> {
                col = 0;
                insert();
            }
            case 'A' -> {
                col = l.length();
                insert();
            }
            case 'o' -> {
                if (isWritable()) {
                    lines.add(row + 1, "");
                    row++;
                    col = 0;
                    edited();
                    insert();
                }
            }
            case 'O' -> {
                if (isWritable()) {
                    lines.add(row, "");
                    col = 0;
                    edited();
                    insert();
                }
            }
            case 'p' -> {
                if (isWritable() && !cut.isEmpty()) {
                    lines.add(row + 1, cut);
                    row++;
                    clampCol();
                    edited();
                }
            }
            case 'P' -> {
                if (isWritable() && !cut.isEmpty()) {
                    lines.add(row, cut);
                    edited();
                }
            }
            case 'n' -> find();
            case 'u' -> message = "No undo in viz";
            case ':' -> {
                mode = Mode.EX;
                line = "";
            }
            case '/' -> {
                mode = Mode.FIND;
                line = "";
            }
            case 'd', 'y', 'g', 'Z' -> pending = c;
            default -> {
            }
        }
    }

    private void insert() {
        if (!isWritable()) {
            message = "Read only: this file cannot be changed now";
            return;
        }
        mode = Mode.INSERT;
        message = "";
    }

    /** One colon command. */
    private void ex(String cmd) {
        String[] part = cmd.split("\\s+", 2);
        String arg = part.length > 1 ? part[1].trim().toLowerCase() : "";
        switch (part[0]) {
            case "w", "write" -> write();
            case "q", "quit" -> {
                if (modified)
                    message = "No write since last change (:q! to quit anyway)";
                else
                    exit.run();
            }
            case "q!" -> exit.run();
            case "wq", "x" -> {
                leaveAfterSave = true;
                write();
            }
            case "print", "p" -> bay('p', arg);
            case "erase", "e" -> bay('e', arg);
            case "func", "function" -> saveFunction();
            case "" -> {
            }
            default -> message = "Not an editor command: " + part[0];
        }
    }

    private void bay(char what, String arg) {
        if (arg.length() == 1 && arg.charAt(0) >= 'a' && arg.charAt(0) <= 'd')
            bayJob(what, arg.charAt(0));
        else
            message = "Which bay? " + (what == 'p' ? ":print a" : ":erase a") + " (a to d)";
    }
}

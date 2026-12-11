// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.control.controller.ControllerCore;
import io.github.soundgoodizerfan.feedback.control.feedtape.Compiler;
import io.github.soundgoodizerfan.feedback.control.feedtape.Diag;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lexer;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lib;
import io.github.soundgoodizerfan.feedback.control.feedtape.Program;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * A Feedtape program as text: a small code editor (lines with numbers, a caret, keyword colouring, the compiler's findings
 * underlined and listed below, completion at the caret). It compiles on every edit ({@code control/feedtape}); the screen holding
 * it decides what to do with the text. The Programmer's screen and the Computer's Editor window both host one.
 *
 * <p>Keys: arrows, Home, End, Page Up and Down move; Enter, Backspace, Delete edit; Tab takes the highlighted completion (or inserts
 * two spaces); Ctrl+Space opens completion; Ctrl+A selects all, and Ctrl+C, Ctrl+X and Ctrl+V copy, cut and paste it or the clipboard.
 */
public final class ProgramTextPane {

    private static final int LINE_H = 10, DIAG_LINES = 4, MAX_ITEMS = 6;

    private final Font font = Minecraft.getInstance().font;
    private final int top;
    private String text = "", loaded = "";
    private int caret, scroll, wantCol = -1;
    private boolean selectAll, forced, readOnly;
    private Program result;
    private int from;
    private List<String> suggestions = List.of();
    private int pick;
    private int areaW, areaH, gutter;
    /** A fragment editor (one node's text): no compile, no findings, which belong to the whole program. */
    private final boolean fragment;

    /** {@code top}: room left above the text for the host's buttons. */
    public ProgramTextPane(int top) {
        this(top, false);
    }

    public ProgramTextPane(int top, boolean fragment) {
        this.top = top;
        this.fragment = fragment;
        recompile();
    }

    /** Replaces {@code start..end} of the text (a node edited in the node view); the edit is unsent like typing. */
    public void replace(int start, int end, String with) {
        if (readOnly)
            return;
        start = Math.max(0, Math.min(text.length(), start));
        end = Math.max(start, Math.min(text.length(), end));
        text = text.substring(0, start) + with + text.substring(end);
        caret = start + with.length();
        selectAll = false;
        changed();
    }

    public void load(String source, boolean readOnly) {
        text = loaded = source;
        this.readOnly = readOnly;
        caret = Math.min(caret, text.length());
        scroll = 0;
        selectAll = false;
        recompile();
    }

    public String text() {
        return text;
    }

    public boolean dirty() {
        return !text.equals(loaded);
    }

    /** The text as it stands has been sent: it is the clean copy now. */
    public void saved() {
        loaded = text;
    }

    public Program result() {
        return result;
    }

    private void recompile() {
        result = fragment ? Compiler.compile("", Compiler.Limits.NONE)
                : Compiler.compile(text, new Compiler.Limits(ControllerCore.MAX_PROGRAM_SIZE));
        suggest();
    }

    /** Words that complete the one at the caret: keywords, library functions and names already in the program. */
    private void suggest() {
        pick = 0;
        int start = caret;
        while (start > 0 && (Character.isLetterOrDigit(text.charAt(start - 1)) || text.charAt(start - 1) == '_'))
            start--;
        from = start;
        String prefix = text.substring(start, caret);
        if (prefix.isEmpty() && !forced) {
            suggestions = List.of();
            return;
        }
        TreeSet<String> words = new TreeSet<>(Lexer.keywords());
        words.addAll(Lib.names());
        for (Lexer.Token t : Lexer.lex(text))
            if (t.kind() == Lexer.Kind.IDENT && t.end() != caret)
                words.add(t.text());
        List<String> out = new ArrayList<>();
        for (String w : words)
            if (w.startsWith(prefix) && !w.equals(prefix))
                out.add(w);
        suggestions = out;
    }

    // --- geometry ---------------------------------------------------------------------------

    private List<String> lines() {
        return List.of(text.split("\n", -1));
    }

    private int lineOf(int offset) {
        int n = 0;
        for (int i = 0; i < Math.min(offset, text.length()); i++)
            if (text.charAt(i) == '\n')
                n++;
        return n;
    }

    private int lineStart(int line) {
        int at = 0;
        for (int n = 0; n < line; n++) {
            int nl = text.indexOf('\n', at);
            if (nl < 0)
                return text.length();
            at = nl + 1;
        }
        return at;
    }

    private int visible() {
        return Math.max(1, (areaH - top - (fragment ? 0 : DIAG_LINES * LINE_H) - 8) / LINE_H);
    }

    private void keepCaretVisible() {
        int line = lineOf(caret);
        if (line < scroll)
            scroll = line;
        else if (line >= scroll + visible())
            scroll = line - visible() + 1;
    }

    // --- rendering --------------------------------------------------------------------------

    public void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        areaW = ui.w();
        areaH = ui.h();
        gutter = font.width("000") + 6;
        int textH = visible() * LINE_H + 4;
        ui.inset(0, top - 2, areaW, textH);
        List<String> lines = lines();
        ui.clip(1, top - 1, areaW - 2, textH - 2);
        for (int i = 0; i < visible() && scroll + i < lines.size(); i++) {
            int n = scroll + i, y = top + i * LINE_H;
            String line = lines.get(n);
            ui.text(2, y, String.valueOf(n + 1), skin.dim());
            drawLine(ui, skin, line, gutter, y);
            for (Diag d : result.diags)
                if (d.line() == n + 1) {
                    int c0 = Math.min(line.length(), Math.max(0, d.col() - 1));
                    int c1 = Math.min(line.length(), c0 + d.length());
                    int x0 = gutter + font.width(line.substring(0, c0));
                    int x1 = gutter + font.width(line.substring(0, c1));
                    ui.fill(x0, y + LINE_H - 2, Math.max(3, x1 - x0), 1, d.error() ? skin.warn() : skin.accent());
                }
        }
        if (selectAll)
            ui.fill(gutter, top, areaW - gutter - 2, Math.min(lines.size() - scroll, visible()) * LINE_H, 0x40FFFFFF);
        int cl = lineOf(caret) - scroll;
        if (!readOnly && cl >= 0 && cl < visible() && (System.currentTimeMillis() / 500) % 2 == 0) {
            String line = lines.get(lineOf(caret));
            int col = caret - lineStart(lineOf(caret));
            ui.fill(gutter + font.width(line.substring(0, Math.min(col, line.length()))), top + cl * LINE_H, 1, LINE_H - 1, skin.accent());
        }
        ui.unclip();
        ui.scrollbar(areaW - 4, top - 2, textH, lines.size(), visible(), scroll);
        drawPopup(ui, skin, lines);
        if (!fragment)
            drawDiagnostics(ui, skin, top + textH + 2);
    }

    private void drawLine(Ui ui, GuiSkin skin, String line, int x, int y) {
        int comment = commentAt(line);
        String code = comment >= 0 ? line.substring(0, comment) : line;
        for (Lexer.Token t : Lexer.lex(code)) {
            if (t.kind() == Lexer.Kind.EOF)
                continue;
            int start = Math.min(code.length(), t.start()), end = Math.min(code.length(), t.end());
            int tx = x + font.width(code.substring(0, start));
            int c = t.kind() == Lexer.Kind.IDENT && Lexer.keyword(t.text()) ? skin.accent()
                    : t.kind() == Lexer.Kind.BAD ? skin.warn()
                    : t.kind() == Lexer.Kind.STRING || t.kind() == Lexer.Kind.NUMBER ? skin.accent() : skin.ink();
            ui.text(tx, y, code.substring(start, end), c);
        }
        if (comment >= 0)
            ui.text(x + font.width(code), y, line.substring(comment), skin.dim());
    }

    private static int commentAt(String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"')
                quoted = !quoted;
            else if (!quoted && c == '#')
                return i;
        }
        return -1;
    }

    private void drawPopup(Ui ui, GuiSkin skin, List<String> lines) {
        if (suggestions.isEmpty() || readOnly)
            return;
        int cl = lineOf(caret) - scroll;
        if (cl < 0 || cl >= visible())
            return;
        String line = lines.get(lineOf(caret));
        int at = Math.min(line.length(), from - lineStart(lineOf(caret)));
        int x = gutter + font.width(line.substring(0, Math.max(0, at)));
        int n = Math.min(MAX_ITEMS, suggestions.size()), w = 8;
        for (String s : suggestions)
            w = Math.max(w, font.width(s) + 8);
        int y = top + (cl + 1) * LINE_H + 1;
        ui.plaque(x, y, w, n * LINE_H + 4);
        int first = Math.max(0, Math.min(pick - MAX_ITEMS + 1, suggestions.size() - n));
        for (int i = 0; i < n; i++) {
            boolean on = first + i == pick;
            if (on)
                ui.fill(x + 2, y + 2 + i * LINE_H, w - 4, LINE_H, skin.accent() & 0xFFFFFF | 0x50000000);
            ui.text(x + 4, y + 2 + i * LINE_H + 1, suggestions.get(first + i), on ? skin.accent() : skin.ink());
        }
    }

    private void drawDiagnostics(Ui ui, GuiSkin skin, int y) {
        List<Diag> shown = new ArrayList<>(result.diags);
        shown.sort(java.util.Comparator.comparing((Diag d) -> !d.error()).thenComparingInt(Diag::line));
        if (shown.isEmpty()) {
            ui.text(2, y + 1, Component.translatable("gui.feedback.feedtape.ok", result.size, ControllerCore.MAX_PROGRAM_SIZE), skin.accent());
            return;
        }
        int more = Math.max(0, shown.size() - DIAG_LINES);
        for (int i = 0; i < Math.min(shown.size(), DIAG_LINES); i++) {
            Diag d = shown.get(i);
            String msg = Component.translatable(d.langKey(), d.arg()).getString();
            ui.clipped(2, y + i * LINE_H, areaW - 6, d.line() + ":" + d.col() + " " + msg, d.error() ? skin.warn() : skin.accent());
        }
        if (more > 0)
            ui.text(areaW - 40, y + (DIAG_LINES - 1) * LINE_H, "+" + more, skin.dim());
    }

    // --- input ------------------------------------------------------------------------------

    private void insert(String s) {
        if (readOnly)
            return;
        if (selectAll) {
            text = "";
            caret = 0;
            selectAll = false;
        }
        if (text.length() + s.length() > io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX)
            return;
        text = text.substring(0, caret) + s + text.substring(caret);
        caret += s.length();
        changed();
    }

    private void changed() {
        wantCol = -1;
        forced = false;
        keepCaretVisible();
        recompile();
    }

    private void moved() {
        selectAll = false;
        keepCaretVisible();
        suggest();
    }

    private void accept() {
        String item = suggestions.get(pick);
        text = text.substring(0, from) + item + text.substring(caret);
        caret = from + item.length();
        changed();
    }

    public boolean keyPressed(int key, int scan, int mods) {
        boolean ctrl = (mods & 2) != 0;
        boolean popup = !suggestions.isEmpty() && !readOnly;
        if (ctrl && key == 32) {
            forced = true;
            suggest();
            return true;
        }
        if (ctrl && key == 65) {
            selectAll = true;
            return true;
        }
        if (ctrl && (key == 67 || key == 88)) {
            Minecraft.getInstance().keyboardHandler.setClipboard(text);
            if (key == 88 && !readOnly) {
                text = "";
                caret = 0;
                changed();
            }
            return true;
        }
        if (ctrl && key == 86) {
            insert(Minecraft.getInstance().keyboardHandler.getClipboard().replace("\r", "").replace("\t", "  "));
            return true;
        }
        switch (key) {
            case 256 -> {
                if (popup) {
                    forced = false;
                    suggestions = List.of();
                    return true;
                }
                return false;
            }
            case 257, 335 -> {
                if (popup)
                    accept();
                else
                    insert("\n" + indentOf(lineOf(caret)));
                return true;
            }
            case 258 -> {
                if (popup)
                    accept();
                else
                    insert("  ");
                return true;
            }
            case 259 -> {
                if (readOnly)
                    return true;
                if (selectAll) {
                    text = "";
                    caret = 0;
                    selectAll = false;
                } else if (caret > 0) {
                    text = text.substring(0, caret - 1) + text.substring(caret);
                    caret--;
                }
                changed();
                return true;
            }
            case 261 -> {
                if (!readOnly && caret < text.length()) {
                    text = text.substring(0, caret) + text.substring(caret + 1);
                    changed();
                }
                return true;
            }
            case 262 -> {
                caret = Math.min(text.length(), caret + 1);
                wantCol = -1;
                moved();
                return true;
            }
            case 263 -> {
                caret = Math.max(0, caret - 1);
                wantCol = -1;
                moved();
                return true;
            }
            case 264, 265 -> {
                if (popup) {
                    int n = suggestions.size();
                    pick = (pick + (key == 264 ? 1 : n - 1)) % n;
                    return true;
                }
                moveLine(key == 264 ? 1 : -1);
                return true;
            }
            case 266, 267 -> {
                moveLine(key == 267 ? visible() : -visible());
                return true;
            }
            case 268 -> {
                caret = lineStart(lineOf(caret));
                wantCol = -1;
                moved();
                return true;
            }
            case 269 -> {
                int nl = text.indexOf('\n', caret);
                caret = nl < 0 ? text.length() : nl;
                wantCol = -1;
                moved();
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** The leading spaces of a line: Enter keeps the indent. */
    private String indentOf(int line) {
        String s = lines().get(line);
        int i = 0;
        while (i < s.length() && s.charAt(i) == ' ')
            i++;
        return s.substring(0, i);
    }

    private void moveLine(int by) {
        int line = lineOf(caret);
        int col = wantCol >= 0 ? wantCol : caret - lineStart(line);
        wantCol = col;
        int to = Math.max(0, Math.min(lines().size() - 1, line + by));
        caret = lineStart(to) + Math.min(col, lines().get(to).length());
        selectAll = false;
        keepCaretVisible();
        suggest();
    }

    public boolean charTyped(char c) {
        if (c < 32 || c == 127)
            return false;
        insert(String.valueOf(c));
        return true;
    }

    /** {@code lx, ly} in the pane's own coordinates. */
    public boolean mouseClicked(double lx, double ly) {
        if (ly < top - 2 || ly > top + visible() * LINE_H)
            return false;
        int line = Math.max(0, Math.min(lines().size() - 1, scroll + (int) ((ly - top) / LINE_H)));
        String s = lines().get(line);
        int col = 0;
        while (col < s.length() && gutter + font.width(s.substring(0, col + 1)) <= lx + 2)
            col++;
        caret = lineStart(line) + col;
        wantCol = -1;
        moved();
        return true;
    }

    public boolean mouseScrolled(double wheel) {
        scroll = Math.max(0, Math.min(Math.max(0, lines().size() - visible()), scroll - (int) Math.signum(wheel) * 3));
        return true;
    }
}

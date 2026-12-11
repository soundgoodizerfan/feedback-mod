// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer.stash;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

/**
 * A stash line as a tree: items joined by {@code ;}, {@code &&} and {@code ||}, each a pipeline of commands, each command words and an
 * optional redirect. Words keep their quoting so variables and globs are expanded later, when the line runs.
 */
public final class StashParser {

    private StashParser() {
    }

    /** A run of a word: its text and how it was quoted ({@code 0} not, {@code '} single, {@code "} double). */
    public record Seg(String text, char quote) {
    }

    public record Word(List<Seg> segs) {
    }

    public record Cmd(List<Word> words, @Nullable Word out, boolean append) {
    }

    /** {@code op} is how this item follows the one before: {@code ;}, {@code &&} or {@code ||} (empty for the first). */
    public record Item(String op, List<Cmd> pipe, boolean background) {
    }

    private record Tok(@Nullable Word word, String op) {
    }

    /** Lexes {@code line}; a {@code #} at the start of a word comments out the rest of the line. */
    private static List<Tok> lex(String line) {
        List<Tok> out = new ArrayList<>();
        List<Seg> segs = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean in = false;
        int i = 0, n = line.length();
        while (i < n) {
            char c = line.charAt(i);
            if (c == '\'' || c == '"') {
                flush(segs, cur);
                int end = line.indexOf(c, i + 1);
                if (end < 0)
                    throw new StashFs.Err("syntax_quote", String.valueOf(c));
                segs.add(new Seg(line.substring(i + 1, end), c));
                in = true;
                i = end + 1;
            } else if (c == '\\' && i + 1 < n) {
                flush(segs, cur);
                segs.add(new Seg(String.valueOf(line.charAt(i + 1)), '\''));
                in = true;
                i += 2;
            } else if (Character.isWhitespace(c)) {
                in = end(out, segs, cur, in);
                i++;
            } else if (c == '#' && !in && cur.isEmpty()) {
                break;
            } else if (c == '|' || c == '&' || c == ';' || c == '>') {
                in = end(out, segs, cur, in);
                String op = String.valueOf(c);
                if (i + 1 < n && line.charAt(i + 1) == c && c != ';') {
                    op += c;
                    i++;
                }
                out.add(new Tok(null, op));
                i++;
            } else {
                cur.append(c);
                in = true;
                i++;
            }
        }
        end(out, segs, cur, in);
        return out;
    }

    private static void flush(List<Seg> segs, StringBuilder cur) {
        if (!cur.isEmpty()) {
            segs.add(new Seg(cur.toString(), (char) 0));
            cur.setLength(0);
        }
    }

    private static boolean end(List<Tok> out, List<Seg> segs, StringBuilder cur, boolean in) {
        flush(segs, cur);
        if (in) {
            out.add(new Tok(new Word(new ArrayList<>(segs)), ""));
            segs.clear();
        }
        return false;
    }

    public static List<Item> parse(String line) {
        List<Item> items = new ArrayList<>();
        List<Tok> toks = lex(line);
        List<Cmd> pipe = new ArrayList<>();
        List<Word> words = new ArrayList<>();
        Word out = null;
        boolean append = false, background = false;
        String join = "";
        for (int i = 0; i <= toks.size(); i++) {
            Tok t = i < toks.size() ? toks.get(i) : new Tok(null, "END");
            if (t.word() != null) {
                words.add(t.word());
                continue;
            }
            switch (t.op()) {
                case ">", ">>" -> {
                    Tok target = i + 1 < toks.size() ? toks.get(i + 1) : null;
                    if (target == null || target.word() == null)
                        throw new StashFs.Err("syntax", t.op());
                    out = target.word();
                    append = t.op().equals(">>");
                    i++;
                    continue;
                }
                case "&" -> {
                    background = true;
                    continue;
                }
                default -> {
                }
            }
            // |, ||, &&, ; or the end closes the command
            String op = t.op();
            if (words.isEmpty()) {
                if (!pipe.isEmpty() || op.equals("|") || op.equals("||") || op.equals("&&")
                        || op.equals("END") && !join.isEmpty() && !join.equals(";"))
                    throw new StashFs.Err("syntax", op.equals("END") ? "newline" : op);
                if (op.equals(";") && join.isEmpty())
                    join = "";
                continue;
            }
            pipe.add(new Cmd(words, out, append));
            words = new ArrayList<>();
            out = null;
            append = false;
            if (op.equals("|"))
                continue;
            items.add(new Item(join, pipe, background));
            pipe = new ArrayList<>();
            background = false;
            join = op.equals("END") ? "" : op;
        }
        return items;
    }
}

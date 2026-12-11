// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.ArrayList;
import java.util.List;

/**
 * Feedtape's lexer. Tolerant: it never throws, anything it cannot read becomes a {@code BAD} token the parser reports,
 * so one stray character does not hide the other errors (the pattern of the card graph's text form it replaces).
 * {@code #} starts a comment to the end of the line. Newlines are not tokens: as in Lua, the grammar alone decides where
 * a statement ends. A number written against its unit ({@code 400Tu}, {@code 5mB/t}) carries the unit in the token.
 */
public final class Lexer {

    public enum Kind { IDENT, NUMBER, STRING, SYM, EOF, BAD }

    /**
     * One token: {@code line} and {@code col} 1-based, {@code start}/{@code end} offsets into the text. A NUMBER's
     * {@code text} is the digits and {@code unit} the symbol written against them, or null; a STRING's text is the
     * content between the quotes with escapes resolved except {@code \{}, kept for the parser's interpolation.
     */
    public record Token(Kind kind, String text, String unit, int line, int col, int start, int end) {
        public boolean sym(String s) {
            return kind == Kind.SYM && text.equals(s);
        }

        public boolean word(String w) {
            return kind == Kind.IDENT && text.equals(w);
        }
    }

    static final java.util.Set<String> KEYWORDS = java.util.Set.of("if", "then", "else", "end", "while", "do", "for", "in",
            "function", "return", "break", "continue", "when", "match", "case", "const", "global", "and", "or", "not",
            "true", "false", "none");

    /** Whether a word is a keyword; the editor colours them. */
    public static boolean keyword(String word) {
        return KEYWORDS.contains(word);
    }

    /** Every keyword, for the editor's completion. */
    public static java.util.Set<String> keywords() {
        return KEYWORDS;
    }

    private static final String[] SYMS = { "//", "..", "==", "!=", "<=", ">=", "+=", "-=", "*=", "??", "+", "-", "*", "!",
            "/", "%", "^", "<", ">", "=", "(", ")", "{", "}", "[", "]", ",", ".", ":", ";" };

    private Lexer() {
    }

    public static List<Token> lex(String s) {
        List<Token> out = new ArrayList<>();
        int i = 0, line = 1, lineStart = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\n') {
                line++;
                lineStart = ++i;
                continue;
            }
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '#') {
                while (i < n && s.charAt(i) != '\n')
                    i++;
                continue;
            }
            int start = i, col = i - lineStart + 1;
            if (Character.isLetter(c) || c == '_') {
                while (i < n && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_'))
                    i++;
                out.add(new Token(Kind.IDENT, s.substring(start, i), null, line, col, start, i));
                continue;
            }
            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(s.charAt(i + 1)))) {
                while (i < n && Character.isDigit(s.charAt(i)))
                    i++;
                if (i + 1 < n && s.charAt(i) == '.' && Character.isDigit(s.charAt(i + 1))) {
                    i++;
                    while (i < n && Character.isDigit(s.charAt(i)))
                        i++;
                }
                String digits = s.substring(start, i);
                String unit = null;
                if (i < n && Character.isLetter(s.charAt(i))) {
                    int u = i;
                    while (i < n && (Character.isLetter(s.charAt(i)) || ((s.charAt(i) == '/' || s.charAt(i) == '·')
                            && i + 1 < n && Character.isLetter(s.charAt(i + 1)))))
                        i++;
                    unit = s.substring(u, i);
                }
                out.add(new Token(Kind.NUMBER, digits, unit, line, col, start, i));
                continue;
            }
            if (c == '"') {
                StringBuilder b = new StringBuilder();
                i++;
                boolean closed = false;
                while (i < n) {
                    char d = s.charAt(i);
                    if (d == '"') {
                        closed = true;
                        i++;
                        break;
                    }
                    if (d == '\n')
                        break;
                    if (d == '\\' && i + 1 < n) {
                        char e = s.charAt(i + 1);
                        switch (e) {
                            case 'n' -> b.append('\n');
                            case 't' -> b.append('\t');
                            case '{' -> b.append("\\{");
                            default -> b.append(e);
                        }
                        i += 2;
                        continue;
                    }
                    b.append(d);
                    i++;
                }
                out.add(new Token(closed ? Kind.STRING : Kind.BAD, b.toString(), null, line, col, start, i));
                continue;
            }
            String sym = null;
            for (String candidate : SYMS)
                if (s.startsWith(candidate, i)) {
                    sym = candidate;
                    break;
                }
            if (sym != null) {
                i += sym.length();
                out.add(new Token(Kind.SYM, sym, null, line, col, start, i));
            } else {
                i++;
                out.add(new Token(Kind.BAD, String.valueOf(c), null, line, col, start, i));
            }
        }
        out.add(new Token(Kind.EOF, "", null, line, n - lineStart + 1, n, n));
        return out;
    }
}

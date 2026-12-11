// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.control.feedtape.Ast.*;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lexer.Kind;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lexer.Token;

/**
 * Recursive-descent parser for Feedtape. Precedence is Lua's (spec §12), loosest first: {@code or}, {@code ??},
 * {@code and}, comparisons, {@code ..} (right), {@code + -}, {@code * / // %}, unary {@code not -}, {@code ^} (right,
 * so {@code -2^2} is -4). A bad statement is reported and skipped to the next line, so one mistake does not hide
 * the rest.
 */
public final class Parser {

    /** {@code function name(...) ... end}, after the keyword; {@code exported} for {@code global function}, a library function. */
    private FuncDecl funcDecl(At start, boolean exported) {
        Expr target = new Name(at(), name());
        while (accept(".")) {
            String field = name();
            target = new Field(target.at().to(last()), target, field);
        }
        String label = target instanceof Name n ? n.name() : ((Field) target).name();
        FuncLit fn = function(start, label);
        return new FuncDecl(start.to(last()), target, fn, exported);
    }

    private final List<Token> toks;
    private final List<Diag> diags;
    private int p;

    private Parser(List<Token> toks, List<Diag> diags) {
        this.toks = toks;
        this.diags = diags;
    }

    /** Parses a whole program; findings go to {@code diags}. */
    public static List<Stmt> parse(String source, List<Diag> diags) {
        Parser parser = new Parser(Lexer.lex(source), diags);
        List<Stmt> body = parser.block();
        if (parser.peek().kind() != Kind.EOF)
            diags.add(Diag.error(parser.at(), "unexpected", parser.peek().text()));
        return body;
    }

    private static final class Bail extends RuntimeException {
        Bail() {
            super(null, null, false, false);
        }
    }

    // --- tokens ---------------------------------------------------------------------------------

    private Token peek() {
        return toks.get(p);
    }

    private Token peek(int k) {
        return toks.get(Math.min(p + k, toks.size() - 1));
    }

    private Token next() {
        Token t = toks.get(p);
        if (p < toks.size() - 1)
            p++;
        return t;
    }

    private At at() {
        return At.of(peek());
    }

    private At last() {
        return At.of(toks.get(Math.max(0, p - 1)));
    }

    private boolean accept(String sym) {
        Token t = peek();
        if ((t.kind() == Kind.SYM || t.kind() == Kind.IDENT) && t.text().equals(sym)) {
            next();
            return true;
        }
        return false;
    }

    private void expect(String sym) {
        if (!accept(sym))
            fail("expected", sym);
    }

    private Bail fail(String key, Object arg) {
        Token t = peek();
        if (t.kind() == Kind.BAD)
            diags.add(Diag.error(at(), t.end() - t.start() > 1 ? "unclosed_string" : "bad_char", t.text()));
        else
            diags.add(Diag.error(at(), key, arg));
        throw new Bail();
    }

    private String name() {
        Token t = peek();
        if (t.kind() != Kind.IDENT || Lexer.KEYWORDS.contains(t.text()))
            throw fail("name_expected", t.text());
        next();
        return t.text();
    }

    private boolean blockEnd() {
        Token t = peek();
        return t.kind() == Kind.EOF || t.word("end") || t.word("else") || t.word("case");
    }

    // --- statements -----------------------------------------------------------------------------

    private List<Stmt> block() {
        List<Stmt> out = new ArrayList<>();
        while (!blockEnd()) {
            int startP = p;
            try {
                Stmt s = statement();
                if (s != null)
                    out.add(s);
            } catch (Bail bail) {
                int line = toks.get(startP).line();
                if (p == startP)
                    next();
                while (peek().kind() != Kind.EOF && peek().line() <= line && !blockEnd())
                    next();
            }
        }
        return out;
    }

    private void end(At opened) {
        if (!accept("end")) {
            diags.add(Diag.error(opened, "no_end", null));
            throw new Bail();
        }
    }

    private Stmt statement() {
        Token t = peek();
        At start = at();
        if (t.sym(";")) {
            next();
            return null;
        }
        if (t.kind() == Kind.IDENT)
            switch (t.text()) {
                case "if" -> {
                    next();
                    return ifStatement(start);
                }
                case "while" -> {
                    next();
                    Expr cond = expr();
                    accept("do");
                    List<Stmt> body = block();
                    end(start);
                    return new While(start.to(last()), cond, body);
                }
                case "for" -> {
                    next();
                    return forStatement(start);
                }
                case "function" -> {
                    next();
                    return funcDecl(start, false);
                }
                case "return" -> {
                    next();
                    Expr value = blockEnd() || peek().sym(";") ? null : expr();
                    return new Return(start.to(last()), value);
                }
                case "break" -> {
                    next();
                    return new Break(start);
                }
                case "continue" -> {
                    next();
                    return new Continue(start);
                }
                case "when" -> {
                    next();
                    Expr cond = expr();
                    if (!accept("do"))
                        accept("then");
                    List<Stmt> body = block();
                    end(start);
                    return new When(start.to(last()), cond, body);
                }
                case "match" -> {
                    next();
                    return matchStatement(start);
                }
                case "const" -> {
                    next();
                    String n = name();
                    expect("=");
                    return new Const(start.to(last()), n, expr());
                }
                case "global" -> {
                    next();
                    if (accept("function"))
                        return funcDecl(start, true);
                    List<String> names = new ArrayList<>();
                    names.add(name());
                    while (accept(","))
                        names.add(name());
                    return new Global(start.to(last()), names);
                }
                default -> {
                }
            }
        Expr e = expr();
        Token op = peek();
        if (op.sym("=") || op.sym("+=") || op.sym("-=") || op.sym("*=")) {
            next();
            if (!(e instanceof Name || e instanceof Field || e instanceof Index)) {
                diags.add(Diag.error(e.at(), "not_assignable", null));
                throw new Bail();
            }
            Expr value = expr();
            return new Assign(start.to(last()), e, op.text(), value);
        }
        if (!(e instanceof Call || e instanceof MethodCall)) {
            diags.add(Diag.error(e.at(), "not_a_statement", null));
            throw new Bail();
        }
        return new ExprStmt(e.at(), e);
    }

    private Stmt ifStatement(At start) {
        List<Expr> conds = new ArrayList<>();
        List<List<Stmt>> blocks = new ArrayList<>();
        List<Stmt> otherwise = null;
        conds.add(expr());
        accept("then");
        blocks.add(block());
        while (peek().word("else")) {
            next();
            if (accept("if")) {
                conds.add(expr());
                accept("then");
                blocks.add(block());
            } else {
                otherwise = block();
                break;
            }
        }
        end(start);
        return new If(start.to(last()), conds, blocks, otherwise);
    }

    private Stmt forStatement(At start) {
        String first = name();
        if (accept("=")) {
            Expr from = expr();
            expect(",");
            Expr to = expr();
            Expr step = accept(",") ? expr() : null;
            accept("do");
            List<Stmt> body = block();
            end(start);
            return new ForNum(start.to(last()), first, from, to, step, body);
        }
        String second = accept(",") ? name() : null;
        expect("in");
        Expr table = expr();
        accept("do");
        List<Stmt> body = block();
        end(start);
        return second == null ? new ForIn(start.to(last()), null, first, table, body) : new ForIn(start.to(last()), first, second, table, body);
    }

    private Stmt matchStatement(At start) {
        Expr subject = expr();
        List<Case> cases = new ArrayList<>();
        List<Stmt> otherwise = null;
        while (peek().word("case")) {
            next();
            List<Expr> values = new ArrayList<>();
            values.add(expr());
            while (accept(","))
                values.add(expr());
            accept("then");
            cases.add(new Case(values, block()));
        }
        if (accept("else"))
            otherwise = block();
        end(start);
        return new Match(start.to(last()), subject, cases, otherwise);
    }

    private FuncLit function(At start, String label) {
        expect("(");
        List<String> params = new ArrayList<>();
        if (!peek().sym(")")) {
            params.add(name());
            while (accept(","))
                params.add(name());
        }
        expect(")");
        List<Stmt> body = block();
        end(start);
        return new FuncLit(start.to(last()), label, params, body);
    }

    // --- expressions ----------------------------------------------------------------------------

    Expr expr() {
        return or();
    }

    private Expr or() {
        Expr e = coalesce();
        while (peek().word("or")) {
            next();
            Expr r = coalesce();
            e = new Logic(e.at().to(r.at()), "or", e, r);
        }
        return e;
    }

    private Expr coalesce() {
        Expr e = and();
        while (peek().sym("??")) {
            next();
            Expr r = and();
            e = new Logic(e.at().to(r.at()), "??", e, r);
        }
        return e;
    }

    private Expr and() {
        Expr e = comparison();
        while (peek().word("and")) {
            next();
            Expr r = comparison();
            e = new Logic(e.at().to(r.at()), "and", e, r);
        }
        return e;
    }

    private Expr comparison() {
        Expr e = concat();
        while (true) {
            Token t = peek();
            if (t.kind() == Kind.SYM && (t.text().equals("<") || t.text().equals(">") || t.text().equals("<=") || t.text().equals(">=")
                    || t.text().equals("==") || t.text().equals("!="))) {
                next();
                Expr r = concat();
                e = new Binary(e.at().to(r.at()), t.text(), e, r);
            } else
                return e;
        }
    }

    private Expr concat() {
        Expr e = additive();
        if (peek().sym("..")) {
            next();
            Expr r = concat();
            return new Binary(e.at().to(r.at()), "..", e, r);
        }
        return e;
    }

    private Expr additive() {
        Expr e = multiplicative();
        while (peek().sym("+") || peek().sym("-")) {
            String op = next().text();
            Expr r = multiplicative();
            e = new Binary(e.at().to(r.at()), op, e, r);
        }
        return e;
    }

    private Expr multiplicative() {
        Expr e = unary();
        while (peek().sym("*") || peek().sym("/") || peek().sym("//") || peek().sym("%")) {
            String op = next().text();
            Expr r = unary();
            e = new Binary(e.at().to(r.at()), op, e, r);
        }
        return e;
    }

    private Expr unary() {
        At start = at();
        if (peek().word("not") || peek().sym("!")) {
            next();
            Expr e = unary();
            return new Unary(start.to(e.at()), "not", e);
        }
        if (peek().sym("-")) {
            next();
            Expr e = unary();
            return new Unary(start.to(e.at()), "-", e);
        }
        return power();
    }

    private Expr power() {
        Expr base = postfix();
        if (peek().sym("^")) {
            next();
            Expr exp = unary();
            return new Binary(base.at().to(exp.at()), "^", base, exp);
        }
        return base;
    }

    private Expr postfix() {
        Expr e = primary();
        while (true) {
            if (peek().sym("(")) {
                List<Expr> args = args();
                e = new Call(e.at().to(last()), e, args);
            } else if (peek().sym("{") && e instanceof Name) {
                Expr table = primary();
                e = new Call(e.at().to(table.at()), e, List.of(table));
            } else if (peek().sym(".")) {
                next();
                String n = name();
                if (peek().sym("(")) {
                    List<Expr> args = args();
                    e = new MethodCall(e.at().to(last()), e, n, args);
                } else
                    e = new Field(e.at().to(last()), e, n);
            } else if (peek().sym("[")) {
                next();
                Expr key = expr();
                expect("]");
                e = new Index(e.at().to(last()), e, key);
            } else
                return e;
        }
    }

    private List<Expr> args() {
        expect("(");
        List<Expr> args = new ArrayList<>();
        if (!peek().sym(")")) {
            args.add(expr());
            while (accept(","))
                args.add(expr());
        }
        expect(")");
        return args;
    }

    private Expr primary() {
        Token t = peek();
        At start = at();
        switch (t.kind()) {
            case NUMBER -> {
                next();
                return number(t);
            }
            case STRING -> {
                next();
                return string(t);
            }
            case SYM -> {
                if (t.sym("(")) {
                    next();
                    Expr e = expr();
                    expect(")");
                    return e;
                }
                if (t.sym("{"))
                    return table();
            }
            case IDENT -> {
                switch (t.text()) {
                    case "true" -> {
                        next();
                        return new Bool(start, true);
                    }
                    case "false" -> {
                        next();
                        return new Bool(start, false);
                    }
                    case "none" -> {
                        next();
                        return new NoneLit(start);
                    }
                    case "function" -> {
                        next();
                        return function(start, null);
                    }
                    case "if" -> {
                        next();
                        Expr cond = expr();
                        expect("then");
                        Expr a = expr();
                        expect("else");
                        Expr b = expr();
                        return new IfExpr(start.to(b.at()), cond, a, b);
                    }
                    default -> {
                        if (!Lexer.KEYWORDS.contains(t.text())) {
                            next();
                            return new Name(start, t.text());
                        }
                    }
                }
            }
            default -> {
            }
        }
        throw fail(t.kind() == Kind.EOF ? "unexpected_end" : "expression_expected", t.text());
    }

    private Expr number(Token t) {
        double value;
        try {
            value = Double.parseDouble(t.text());
        } catch (NumberFormatException e) {
            diags.add(Diag.error(At.of(t), "bad_number", t.text()));
            value = 0;
        }
        String unit = t.unit();
        At at = At.of(t);
        // A unit after a space: a known symbol not used as a name (not called, indexed, assigned or fielded).
        if (unit == null && peek().kind() == Kind.IDENT && Dim.unit(peek().text()) != null) {
            Token after = peek(1);
            if (!(after.sym("(") || after.sym(".") || after.sym("[") || after.sym("=") || after.sym("{"))) {
                unit = next().text();
                at = at.to(last());
            }
        }
        if (unit == null)
            return new Num(at, value, Dim.NONE);
        Dim.Unit u = Dim.parse(unit);
        if (u == null) {
            diags.add(Diag.error(at, "unknown_unit", unit));
            return new Num(at, value, Dim.NONE);
        }
        return new Num(at, value * u.scale(), u.dim());
    }

    private Expr string(Token t) {
        String raw = t.text();
        List<Object> parts = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        int i = 0;
        while (i < raw.length()) {
            char c = raw.charAt(i);
            if (c == '\\' && i + 1 < raw.length() && raw.charAt(i + 1) == '{') {
                text.append('{');
                i += 2;
                continue;
            }
            if (c != '{') {
                text.append(c);
                i++;
                continue;
            }
            int close = raw.indexOf('}', i);
            if (close < 0) {
                diags.add(Diag.error(At.of(t), "unclosed_interpolation", null));
                break;
            }
            if (text.length() > 0) {
                parts.add(text.toString());
                text.setLength(0);
            }
            parts.add(interpolated(raw.substring(i + 1, close), t, i + 1));
            i = close + 1;
        }
        if (text.length() > 0 || parts.isEmpty())
            parts.add(text.toString());
        return new Str(At.of(t), parts);
    }

    /** The expression inside a string's {@code {}}, its positions shifted to where it sits in the source. */
    private Expr interpolated(String inner, Token str, int offset) {
        int base = str.start() + 1 + offset, col = str.col() + 1 + offset;
        List<Token> shifted = new ArrayList<>();
        for (Token k : Lexer.lex(inner))
            shifted.add(new Token(k.kind(), k.text(), k.unit(), str.line(), col + k.start(), base + k.start(), base + k.end()));
        Parser sub = new Parser(shifted, diags);
        try {
            Expr e = sub.expr();
            if (sub.peek().kind() != Kind.EOF)
                diags.add(Diag.error(sub.at(), "unexpected", sub.peek().text()));
            return e;
        } catch (Bail bail) {
            return new NoneLit(At.of(str));
        }
    }

    private Expr table() {
        At start = at();
        expect("{");
        List<Entry> entries = new ArrayList<>();
        while (!peek().sym("}")) {
            if (peek().kind() == Kind.IDENT && !Lexer.KEYWORDS.contains(peek().text()) && peek(1).sym("=")) {
                At kat = at();
                String key = next().text();
                next();
                entries.add(new Entry(new Str(kat, List.of(key)), expr()));
            } else if (peek().sym("[")) {
                next();
                Expr key = expr();
                expect("]");
                expect("=");
                entries.add(new Entry(key, expr()));
            } else
                entries.add(new Entry(null, expr()));
            if (!accept(",") && !accept(";"))
                break;
        }
        expect("}");
        return new TableLit(start.to(last()), entries);
    }
}

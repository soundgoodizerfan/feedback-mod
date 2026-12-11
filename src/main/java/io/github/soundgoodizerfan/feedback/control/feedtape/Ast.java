// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.List;

/** Feedtape's syntax tree, as the parser builds it and the compiler lowers it to IR. Every node knows where it was written. */
public final class Ast {

    private Ast() {
    }

    /** A span of source: 1-based line and column, and the offsets it covers. */
    public record At(int line, int col, int start, int end) {
        static At of(Lexer.Token t) {
            return new At(t.line(), t.col(), t.start(), t.end());
        }

        At to(At last) {
            return new At(line, col, start, Math.max(end, last.end));
        }
    }

    // --- expressions ------------------------------------------------------------------------------

    public sealed interface Expr {
        At at();
    }

    public record Num(At at, double value, Dim dim) implements Expr {
    }

    /** A string; {@code parts} are Strings and Exprs in order, so {@code "T: {t}"} is two parts. */
    public record Str(At at, List<Object> parts) implements Expr {
    }

    public record Bool(At at, boolean value) implements Expr {
    }

    public record NoneLit(At at) implements Expr {
    }

    public record Name(At at, String name) implements Expr {
    }

    public record Field(At at, Expr object, String name) implements Expr {
    }

    public record Index(At at, Expr object, Expr key) implements Expr {
    }

    public record Call(At at, Expr fn, List<Expr> args) implements Expr {
    }

    /** {@code object.name(args)}: a device's or table's function, called without making a bound function value. */
    public record MethodCall(At at, Expr object, String name, List<Expr> args) implements Expr {
    }

    /** Arithmetic, comparison and {@code ..}: op is the symbol. */
    public record Binary(At at, String op, Expr left, Expr right) implements Expr {
    }

    /** {@code and}, {@code or}, {@code ??}: the right side runs only when needed. */
    public record Logic(At at, String op, Expr left, Expr right) implements Expr {
    }

    /** {@code -} or {@code not}. */
    public record Unary(At at, String op, Expr operand) implements Expr {
    }

    public record IfExpr(At at, Expr cond, Expr then, Expr otherwise) implements Expr {
    }

    /** {@code key} null for a positional entry. */
    public record Entry(Expr key, Expr value) {
    }

    public record TableLit(At at, List<Entry> entries) implements Expr {
    }

    public record FuncLit(At at, String name, List<String> params, List<Stmt> body) implements Expr {
    }

    // --- statements -------------------------------------------------------------------------------

    public sealed interface Stmt {
        At at();
    }

    /** {@code target op value}, op one of {@code = += -= *=}; target a Name, Field or Index. */
    public record Assign(At at, Expr target, String op, Expr value) implements Stmt {
    }

    public record ExprStmt(At at, Expr expr) implements Stmt {
    }

    public record If(At at, List<Expr> conds, List<List<Stmt>> blocks, List<Stmt> otherwise) implements Stmt {
    }

    public record While(At at, Expr cond, List<Stmt> body) implements Stmt {
    }

    public record ForNum(At at, String var, Expr from, Expr to, Expr step, List<Stmt> body) implements Stmt {
    }

    /** {@code for key, value in table}; {@code value} null when only one name is given (then it is the value). */
    public record ForIn(At at, String key, String value, Expr table, List<Stmt> body) implements Stmt {
    }

    public record FuncDecl(At at, Expr target, FuncLit fn, boolean exported) implements Stmt {
    }

    public record Return(At at, Expr value) implements Stmt {
    }

    public record Break(At at) implements Stmt {
    }

    public record Continue(At at) implements Stmt {
    }

    public record When(At at, Expr cond, List<Stmt> body) implements Stmt {
    }

    public record Case(List<Expr> values, List<Stmt> body) {
    }

    public record Match(At at, Expr subject, List<Case> cases, List<Stmt> otherwise) implements Stmt {
    }

    public record Const(At at, String name, Expr value) implements Stmt {
    }

    public record Global(At at, List<String> names) implements Stmt {
    }
}

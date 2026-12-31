// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.control.feedtape.Ast.*;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lexer.Token;

import org.jetbrains.annotations.Nullable;

/**
 * A Feedtape program as blocks, for the block editor: a projection of the syntax tree, never its own source. {@link #parse} reads the text
 * and {@link #print} writes it back, so the text stays the program and the two views cannot disagree. Printing is semantic, not byte for
 * byte: indentation, spacing, redundant brackets and blank lines are normalised; comments are kept (a comment line stays before its
 * statement, a trailing comment stays on its line). Literals keep the text they were written with ({@code 1360Tu}, {@code "T: {t}"}), and a
 * table or function written inside an expression is a {@link Kind#RAW} block holding its source, so no construct of the language is hidden.
 *
 * <p>Statements stack in {@link Body}s (the program is one body); a reporter nests in a statement's or another reporter's inputs.
 */
public final class Blocks {

    /** What stands in an input nobody has filled; the compiler refuses it with {@code empty_input}. */
    public static final String EMPTY = "__";

    /** The shapes a block is drawn in. */
    public enum Shape {
        /** A notched block in a stack. */
        STATEMENT,
        /** A statement with bodies wrapped in it. */
        C,
        /** A statement nothing can follow ({@code return}, {@code break}, {@code continue}). */
        CAP,
        /** A rounded value that nests in an input. */
        REPORTER,
        /** A pointed truth value. */
        BOOLEAN
    }

    /** What a block is; each is one syntax tree node (or a family of them told apart by {@link Block#name}). */
    public enum Kind {
        // statements
        SET, CONST, GLOBAL, DO, IF, WHILE, WHEN, FOR, EACH, FUNCTION, MATCH, RETURN, BREAK, CONTINUE,
        // reporters
        NUM, STR, BOOL, NONE, NAME, FIELD, INDEX, CALL, METHOD, BINARY, LOGIC, UNARY, IFEXPR, RAW;

        public boolean statement() {
            return ordinal() <= CONTINUE.ordinal();
        }
    }

    /** One block: its kind, its text (an operator, a name or a literal as written), its inputs, its bodies and its comments. */
    public static final class Block {
        public final Kind kind;
        /** The operator, variable, field or function name, or literal text; for {@code SET} the assignment operator. */
        public String name = "";
        /** The inputs in order, null where one is empty. {@code CALL}: the function (when {@link #name} is empty) then the arguments. */
        public final List<Block> in = new ArrayList<>();
        public final List<Body> bodies = new ArrayList<>();
        /** An {@code else} body is the last of {@link #bodies}; a global function is {@code exported}. */
        public boolean hasElse, exported;
        /** Comment lines (with their {@code #}, blank lines kept) before the block, and a trailing comment after it (after {@code end} for a C block). */
        public String lead = "", note = "";

        public Block(Kind kind) {
            this.kind = kind;
        }

        public Block(Kind kind, String name) {
            this.kind = kind;
            this.name = name;
        }

        /** How this block is drawn. */
        public Shape shape() {
            return switch (kind) {
                case IF, WHILE, WHEN, FOR, EACH, FUNCTION, MATCH -> Shape.C;
                case RETURN, BREAK, CONTINUE -> Shape.CAP;
                case SET, CONST, GLOBAL, DO -> Shape.STATEMENT;
                case BOOL -> Shape.BOOLEAN;
                case LOGIC -> name.equals("??") ? Shape.REPORTER : Shape.BOOLEAN;
                case BINARY -> isCompare(name) ? Shape.BOOLEAN : Shape.REPORTER;
                case UNARY -> name.equals("not") ? Shape.BOOLEAN : Shape.REPORTER;
                default -> Shape.REPORTER;
            };
        }
    }

    /** A run of statements: the program, or what a C block wraps. {@code note} follows the header line, {@code tail} comments precede the closer. */
    public static final class Body {
        public String label;
        public final List<Block> stmts = new ArrayList<>();
        public String note = "", tail = "";

        public Body(String label) {
            this.label = label;
        }
    }

    public static boolean isCompare(String op) {
        return switch (op) {
            case "<", ">", "<=", ">=", "==", "!=" -> true;
            default -> false;
        };
    }

    /** The program: one body, drawn under the hat. */
    public final Body program = new Body("program");

    private Blocks() {
    }

    // --- parsing ----------------------------------------------------------------------------------

    /** The blocks of {@code source}, or null when it does not parse (a skipped line would be lost on the next write). */
    @Nullable
    public static Blocks parse(String source) {
        List<Diag> diags = new ArrayList<>();
        List<Stmt> body = Parser.parse(source, diags);
        if (diags.stream().anyMatch(Diag::error))
            return null;
        Blocks b = new Blocks();
        new Reader(source).chain(b.program, body, source.length());
        return b;
    }

    /** The block for one expression typed into an input, or null when it does not parse as one. */
    @Nullable
    public static Block expression(String text) {
        List<Diag> diags = new ArrayList<>();
        String src = "x = " + text;
        List<Stmt> body = Parser.parse(src, diags);
        if (diags.stream().anyMatch(Diag::error) || body.size() != 1 || !(body.get(0) instanceof Assign a))
            return null;
        return new Reader(src).expr(a.value());
    }

    private static final class Reader {
        private final String src;
        private final List<Token> toks;
        @Nullable
        private Block lastBlock;
        @Nullable
        private Body lastBody;

        Reader(String src) {
            this.src = src;
            this.toks = Lexer.lex(src);
        }

        private String cut(int a, int b) {
            a = Math.max(0, Math.min(src.length(), a));
            return src.substring(a, Math.max(a, Math.min(src.length(), b)));
        }

        private String cut(At at) {
            return cut(at.start(), at.end());
        }

        /** The comments between the token before {@code offset} and {@code offset}: the first line's trails what came before, the rest are returned. */
        private String gap(int offset) {
            int prev = 0;
            for (Token t : toks) {
                if (t.kind() == Lexer.Kind.EOF || t.end() > offset)
                    break;
                prev = t.end();
            }
            String[] lines = cut(prev, offset).split("\n", -1);
            int from = 0;
            if (prev > 0) {
                String first = lines[0].strip();
                if (first.startsWith("#")) {
                    if (lastBlock != null)
                        lastBlock.note = first;
                    else if (lastBody != null)
                        lastBody.note = first;
                }
                from = 1;
            }
            StringBuilder out = new StringBuilder();
            for (int i = from; i < lines.length; i++) {
                String line = lines[i].strip();
                if (line.startsWith("#") || line.isEmpty() && i < lines.length - 1)
                    out.append(line).append('\n');
            }
            return out.toString();
        }

        /** The offset of the {@code end}, {@code else} or {@code case} that closes a block whose content stops at {@code from}. */
        private int closer(int from, int limit) {
            for (Token t : toks)
                if (t.start() >= from && (t.word("end") || t.word("else") || t.word("case")))
                    return t.start();
            return limit;
        }

        private void chain(Body into, List<Stmt> body, int closeAt) {
            lastBlock = null;
            lastBody = into;
            for (Stmt s : body) {
                String lead = gap(s.at().start());
                Block b = statement(s);
                b.lead = lead;
                into.stmts.add(b);
                lastBlock = b;
            }
            into.tail = gap(closeAt);
        }

        private void body(Block n, String label, List<Stmt> body, int headerEnd) {
            int from = body.isEmpty() ? headerEnd : body.get(body.size() - 1).at().end();
            Body b = new Body(label);
            n.bodies.add(b);
            chain(b, body, closer(from, src.length()));
        }

        private Block statement(Stmt s) {
            switch (s) {
                case ExprStmt e -> {
                    Block n = new Block(Kind.DO);
                    n.in.add(expr(e.expr()));
                    return n;
                }
                case Assign a -> {
                    Block n = new Block(Kind.SET, a.op());
                    n.in.add(expr(a.target()));
                    n.in.add(expr(a.value()));
                    return n;
                }
                case Const c -> {
                    Block n = new Block(Kind.CONST, c.name());
                    n.in.add(expr(c.value()));
                    return n;
                }
                case Global g -> {
                    return new Block(Kind.GLOBAL, String.join(", ", g.names()));
                }
                case If f -> {
                    Block n = new Block(Kind.IF);
                    for (int i = 0; i < f.conds().size(); i++) {
                        n.in.add(expr(f.conds().get(i)));
                        body(n, i == 0 ? "then" : "else if", f.blocks().get(i), f.conds().get(i).at().end());
                    }
                    if (f.otherwise() != null) {
                        n.hasElse = true;
                        body(n, "else", f.otherwise(), f.otherwise().isEmpty() ? f.at().start() : f.otherwise().get(0).at().start());
                    }
                    return n;
                }
                case While w -> {
                    Block n = new Block(Kind.WHILE);
                    n.in.add(expr(w.cond()));
                    body(n, "do", w.body(), w.cond().at().end());
                    return n;
                }
                case When w -> {
                    Block n = new Block(Kind.WHEN);
                    n.in.add(expr(w.cond()));
                    body(n, "do", w.body(), w.cond().at().end());
                    return n;
                }
                case ForNum f -> {
                    Block n = new Block(Kind.FOR, f.var());
                    n.in.add(expr(f.from()));
                    n.in.add(expr(f.to()));
                    n.in.add(f.step() == null ? null : expr(f.step()));
                    body(n, "do", f.body(), (f.step() != null ? f.step() : f.to()).at().end());
                    return n;
                }
                case ForIn f -> {
                    Block n = new Block(Kind.EACH, f.key() == null ? f.value() : f.key() + ", " + f.value());
                    n.in.add(expr(f.table()));
                    body(n, "do", f.body(), f.table().at().end());
                    return n;
                }
                case FuncDecl f -> {
                    Block n = new Block(Kind.FUNCTION, cut(f.target().at()) + "(" + String.join(", ", f.fn().params()) + ")");
                    n.exported = f.exported();
                    body(n, "body", f.fn().body(), f.fn().at().start());
                    return n;
                }
                case Match m -> {
                    Block n = new Block(Kind.MATCH);
                    n.in.add(expr(m.subject()));
                    for (Case c : m.cases()) {
                        At first = c.values().get(0).at(), end = c.values().get(c.values().size() - 1).at();
                        n.in.add(new Block(Kind.RAW, cut(first.start(), end.end())));
                        body(n, "case", c.body(), end.end());
                    }
                    if (m.otherwise() != null) {
                        n.hasElse = true;
                        body(n, "else", m.otherwise(), m.otherwise().isEmpty() ? m.at().start() : m.otherwise().get(0).at().start());
                    }
                    return n;
                }
                case Return r -> {
                    Block n = new Block(Kind.RETURN);
                    n.in.add(r.value() == null ? null : expr(r.value()));
                    return n;
                }
                case Break b -> {
                    return new Block(Kind.BREAK);
                }
                case Continue c -> {
                    return new Block(Kind.CONTINUE);
                }
            }
        }

        /** The block for an expression; null for the empty-input marker. */
        @Nullable
        Block expr(Expr e) {
            switch (e) {
                case Num n -> {
                    return new Block(Kind.NUM, cut(n.at()));
                }
                case Str s -> {
                    return new Block(Kind.STR, cut(s.at()));
                }
                case Bool b -> {
                    return new Block(Kind.BOOL, b.value() ? "true" : "false");
                }
                case NoneLit n -> {
                    return new Block(Kind.NONE, "none");
                }
                case Name n -> {
                    return n.name().equals(EMPTY) ? null : new Block(Kind.NAME, n.name());
                }
                case Field f -> {
                    Block b = new Block(Kind.FIELD, f.name());
                    b.in.add(expr(f.object()));
                    return b;
                }
                case Index i -> {
                    Block b = new Block(Kind.INDEX);
                    b.in.add(expr(i.object()));
                    b.in.add(expr(i.key()));
                    return b;
                }
                case Call c -> {
                    Block b = new Block(Kind.CALL);
                    if (path(c.fn()))
                        b.name = cut(c.fn().at());
                    else
                        b.in.add(expr(c.fn()));
                    for (Expr a : c.args())
                        b.in.add(expr(a));
                    return b;
                }
                case MethodCall m -> {
                    Block b = new Block(Kind.METHOD, m.name());
                    b.in.add(expr(m.object()));
                    for (Expr a : m.args())
                        b.in.add(expr(a));
                    return b;
                }
                case Binary b -> {
                    return two(Kind.BINARY, b.op(), b.left(), b.right());
                }
                case Logic l -> {
                    return two(Kind.LOGIC, l.op(), l.left(), l.right());
                }
                case Unary u -> {
                    Block b = new Block(Kind.UNARY, u.op());
                    b.in.add(expr(u.operand()));
                    return b;
                }
                case IfExpr i -> {
                    Block b = new Block(Kind.IFEXPR);
                    b.in.add(expr(i.cond()));
                    b.in.add(expr(i.then()));
                    b.in.add(expr(i.otherwise()));
                    return b;
                }
                default -> {
                    return new Block(Kind.RAW, cut(e.at()));
                }
            }
        }

        private Block two(Kind kind, String op, Expr l, Expr r) {
            Block b = new Block(kind, op);
            b.in.add(expr(l));
            b.in.add(expr(r));
            return b;
        }

        private static boolean path(Expr e) {
            return e instanceof Name || e instanceof Field f && path(f.object());
        }
    }

    /** What a library function's input is called on its block. */
    public static String argLabel(String fn, int i) {
        String[] names = switch (fn) {
            case "print", "page" -> new String[] { "text" };
            case "link" -> new String[] { "name" };
            case "sleep" -> new String[] { "time" };
            case "avg", "delta" -> new String[] { "reading", "time" };
            case "clamp" -> new String[] { "x", "min", "max" };
            case "assert" -> new String[] { "check", "message" };
            default -> new String[0];
        };
        return i < names.length ? names[i] : "arg " + (i + 1);
    }

    /** The statements of a snippet, or null when it does not parse as a program. */
    @Nullable
    public static List<Block> parseStack(String text) {
        Blocks b = parse(text);
        return b == null ? null : b.program.stmts;
    }

    /** A run of statements as source. */
    public static String print(List<Block> stmts) {
        Body body = new Body("snippet");
        body.stmts.addAll(stmts);
        StringBuilder out = new StringBuilder();
        stack(out, body, 0);
        return out.toString();
    }

    // --- printing ---------------------------------------------------------------------------------

    public String print() {
        StringBuilder out = new StringBuilder();
        stack(out, program, 0);
        return out.toString();
    }

    private static void line(StringBuilder out, int depth, String text) {
        out.append("    ".repeat(depth)).append(text).append('\n');
    }

    private static void comments(StringBuilder out, int depth, String block) {
        if (block.isEmpty())
            return;
        for (String l : block.substring(0, block.length() - 1).split("\n", -1))
            if (l.isEmpty())
                out.append('\n');
            else
                line(out, depth, l);
    }

    private static String note(String header, String note) {
        return note.isEmpty() ? header : header + " " + note;
    }

    private static void stack(StringBuilder out, Body body, int depth) {
        for (Block b : body.stmts)
            statement(out, b, depth);
        comments(out, depth, body.tail);
    }

    private static void body(StringBuilder out, Body b, int depth, String header) {
        line(out, depth, note(header, b.note));
        stack(out, b, depth + 1);
    }

    private static void statement(StringBuilder out, Block n, int depth) {
        comments(out, depth, n.lead);
        switch (n.kind) {
            case IF -> {
                for (int i = 0; i < n.in.size(); i++)
                    body(out, n.bodies.get(i), depth, (i == 0 ? "if " : "else if ") + required(n.in.get(i)) + " then");
                if (n.hasElse) {
                    Body other = n.bodies.get(n.bodies.size() - 1);
                    // "else" followed by "if" would read as an else-if
                    body(out, other, depth, !other.stmts.isEmpty() && other.stmts.get(0).kind == Kind.IF ? "else ;" : "else");
                }
                line(out, depth, note("end", n.note));
            }
            case WHILE -> {
                body(out, n.bodies.get(0), depth, "while " + required(n.in.get(0)) + " do");
                line(out, depth, note("end", n.note));
            }
            case WHEN -> {
                body(out, n.bodies.get(0), depth, "when " + required(n.in.get(0)));
                line(out, depth, note("end", n.note));
            }
            case FOR -> {
                Block step = n.in.get(2);
                body(out, n.bodies.get(0), depth, "for " + n.name + " = " + required(n.in.get(0)) + ", " + required(n.in.get(1))
                        + (step == null ? "" : ", " + required(step)) + " do");
                line(out, depth, note("end", n.note));
            }
            case EACH -> {
                body(out, n.bodies.get(0), depth, "for " + n.name + " in " + required(n.in.get(0)) + " do");
                line(out, depth, note("end", n.note));
            }
            case FUNCTION -> {
                body(out, n.bodies.get(0), depth, (n.exported ? "global function " : "function ") + n.name);
                line(out, depth, note("end", n.note));
            }
            case MATCH -> {
                line(out, depth, "match " + required(n.in.get(0)));
                for (int i = 1; i < n.in.size(); i++)
                    body(out, n.bodies.get(i - 1), depth, "case " + required(n.in.get(i)));
                if (n.hasElse)
                    body(out, n.bodies.get(n.bodies.size() - 1), depth, "else");
                line(out, depth, note("end", n.note));
            }
            default -> {
                String text = switch (n.kind) {
                    case SET -> required(n.in.get(0)) + " " + n.name + " " + required(n.in.get(1));
                    case CONST -> "const " + n.name + " = " + required(n.in.get(0));
                    case GLOBAL -> "global " + n.name;
                    case RETURN -> n.in.get(0) == null ? "return" : "return " + required(n.in.get(0));
                    case BREAK -> "break";
                    case CONTINUE -> "continue";
                    default -> required(n.in.get(0));
                };
                line(out, depth, note(text.startsWith("(") ? ";" + text : text, n.note));
            }
        }
    }

    private static String required(@Nullable Block b) {
        return expr(b, 0);
    }

    private static int level(String op) {
        return switch (op) {
            case "or" -> 1;
            case "??" -> 2;
            case "and" -> 3;
            case "<", ">", "<=", ">=", "==", "!=" -> 4;
            case ".." -> 5;
            case "+", "-" -> 6;
            case "^" -> 9;
            default -> 7;
        };
    }

    /** A reporter as source, bracketed when it binds looser than {@code min}; an empty input is the marker the compiler refuses. */
    public static String expr(@Nullable Block n, int min) {
        if (n == null)
            return EMPTY;
        int level = 10;
        String out;
        switch (n.kind) {
            case BINARY, LOGIC -> {
                level = level(n.name);
                boolean right = n.name.equals("..") || n.name.equals("^");
                int a = right ? (n.name.equals("^") ? 10 : level + 1) : level;
                int b = right ? (n.name.equals("^") ? 8 : level) : level + 1;
                out = expr(n.in.get(0), a) + " " + n.name + " " + expr(n.in.get(1), b);
            }
            case UNARY -> {
                level = 8;
                out = (n.name.equals("not") ? "not " : n.name) + expr(n.in.get(0), 8);
            }
            case IFEXPR -> {
                level = 0;
                out = "if " + expr(n.in.get(0), 0) + " then " + expr(n.in.get(1), 0) + " else " + expr(n.in.get(2), 0);
            }
            case FIELD -> out = expr(n.in.get(0), 10) + "." + n.name;
            case INDEX -> out = expr(n.in.get(0), 10) + "[" + expr(n.in.get(1), 0) + "]";
            case CALL -> {
                int first = n.name.isEmpty() ? 1 : 0;
                StringBuilder b = new StringBuilder(first == 1 ? expr(n.in.get(0), 10) : n.name).append('(');
                for (int i = first; i < n.in.size(); i++)
                    b.append(i > first ? ", " : "").append(expr(n.in.get(i), 0));
                out = b.append(')').toString();
            }
            case METHOD -> {
                StringBuilder b = new StringBuilder(expr(n.in.get(0), 10)).append('.').append(n.name).append('(');
                for (int i = 1; i < n.in.size(); i++)
                    b.append(i > 1 ? ", " : "").append(expr(n.in.get(i), 0));
                out = b.append(')').toString();
            }
            default -> out = n.name;
        }
        return level < min ? "(" + out + ")" : out;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.github.soundgoodizerfan.feedback.control.feedtape.Ast.*;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lexer.Kind;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lexer.Token;

import org.jetbrains.annotations.Nullable;

/**
 * A Feedtape program as linked cards, for the node view. A statement card links to the next one (order wires, with a pin per
 * body); a value card wires its output into one input of another card, which is the same as writing the call inside it. The
 * text stays the program: {@link #parse} builds the cards and {@link #print} writes them back, comments included. Cards not
 * linked to the start card are {@link #loose}; they are not in the text and travel in the {@link #layout} string with every
 * card's position.
 */
public final class NodeGraph {

    public enum Type {
        START(false, false), CALL(true, true), ASSIGN(true, false), IF(true, false), WHILE(true, false), FOR(true, false),
        EACH(true, false), WHEN(true, false), MATCH(true, false), FUNCTION(true, false), RETURN(true, false), BREAK(true, false),
        CONTINUE(true, false), CONST(true, false), GLOBAL(true, false), OP(false, true), UNARY(false, true), VALUE(false, true),
        CODE(false, true);

        /** Whether the card sits in an order chain, and whether it gives a value. A call does both. */
        public final boolean statement, value;

        Type(boolean statement, boolean value) {
            this.statement = statement;
            this.value = value;
        }
    }

    /** One input: text typed into it, or the card wired into it; both empty is an unfilled input. */
    public static final class Slot {
        public String label;
        public String text = "";
        @Nullable
        public Node wired;

        public Slot(String label) {
            this.label = label;
        }

        public boolean empty() {
            return wired == null && text.isEmpty();
        }
    }

    /** One body pin and the first statement in it. */
    public static final class Body {
        public String label;
        @Nullable
        public Node head;
        /** Comments after the body's header line and before its end. */
        String note = "", tail = "";

        Body(String label) {
            this.label = label;
        }
    }

    public static final class Node {
        public final Type type;
        /** The call's name, operator, variable, parameter list or code, whichever the type names. */
        public String name = "";
        /** An assignment's {@code = += -= *=}. */
        public String op = "";
        public final List<Slot> slots = new ArrayList<>();
        public final List<Body> bodies = new ArrayList<>();
        @Nullable
        public Node next;
        public float x, y;
        /** Comment lines above the statement and after it on its line. */
        String lead = "", note = "";
        public boolean exported, hasElse;

        public Node(Type type) {
            this.type = type;
        }

        public Slot slot(String label) {
            Slot s = new Slot(label);
            slots.add(s);
            return s;
        }

        public Body body(String label) {
            Body b = new Body(label);
            bodies.add(b);
            return b;
        }
    }

    /** A card's size on the canvas, which the client measures. */
    public interface Sizer {
        int width(Node n);

        int height(Node n);
    }

    public static final String EMPTY = "__";

    public final Node start = new Node(Type.START);
    public final List<Node> loose = new ArrayList<>();
    private boolean placed;

    private NodeGraph() {
        start.body("run");
    }

    // --- parsing ---------------------------------------------------------------------------------

    /** The cards of {@code source}, or null when it does not parse: a skipped line would be lost on the next write. */
    @Nullable
    public static NodeGraph parse(String source) {
        List<Diag> diags = new ArrayList<>();
        List<Stmt> body = Parser.parse(source, diags);
        if (diags.stream().anyMatch(Diag::error))
            return null;
        NodeGraph g = new NodeGraph();
        new Reader(source).chain(g.start.bodies.get(0), body, source.length());
        return g;
    }

    private static final class Reader {
        private final String src;
        private final List<Token> toks;
        /** Where the last line's trailing comment belongs: the card or body it was written after. */
        @Nullable
        private Node lastNode;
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

        /** The comments between the token before {@code offset} and {@code offset}: the first line's goes back, the rest are returned. */
        private String gap(int offset) {
            int prev = 0;
            for (Token t : toks) {
                if (t.kind() == Kind.EOF || t.end() > offset)
                    break;
                prev = t.end();
            }
            String[] lines = cut(prev, offset).split("\n", -1);
            int from = 0;
            if (prev > 0) {
                String first = lines[0].strip();
                if (first.startsWith("#")) {
                    if (lastNode != null)
                        lastNode.note = first;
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

        /** Where a block with no statements closes: the closer after the header expression or keyword at {@code from}. */
        private void chain(Body into, List<Stmt> body, int closeAt) {
            Node last = null;
            lastNode = null;
            lastBody = into;
            for (Stmt s : body) {
                String lead = gap(s.at().start());
                Node n = statement(s);
                n.lead = lead;
                if (last == null)
                    into.head = n;
                else
                    last.next = n;
                last = n;
                lastNode = n;
            }
            into.tail = gap(closeAt);
        }

        private void block(Node n, String label, List<Stmt> body, int headerEnd) {
            int from = body.isEmpty() ? headerEnd : body.get(body.size() - 1).at().end();
            int close = closer(from, src.length());
            Body b = n.body(label);
            chain(b, body, close);
        }

        private Node statement(Stmt s) {
            switch (s) {
                case ExprStmt e -> {
                    return value(e.expr());
                }
                case Assign a -> {
                    Node n = new Node(Type.ASSIGN);
                    n.name = cut(a.target().at());
                    n.op = a.op();
                    fill(n.slot("value"), a.value());
                    return n;
                }
                case Const c -> {
                    Node n = new Node(Type.CONST);
                    n.name = c.name();
                    fill(n.slot("value"), c.value());
                    return n;
                }
                case Global g -> {
                    Node n = new Node(Type.GLOBAL);
                    n.name = String.join(", ", g.names());
                    return n;
                }
                case If f -> {
                    Node n = new Node(Type.IF);
                    for (int i = 0; i < f.conds().size(); i++) {
                        fill(n.slot(i == 0 ? "if" : "else if"), f.conds().get(i));
                        block(n, i == 0 ? "then" : "then " + (i + 1), f.blocks().get(i), f.conds().get(i).at().end());
                    }
                    if (f.otherwise() != null) {
                        n.hasElse = true;
                        block(n, "else", f.otherwise(), f.otherwise().isEmpty() ? f.at().start() : f.otherwise().get(0).at().start());
                    }
                    return n;
                }
                case While w -> {
                    Node n = new Node(Type.WHILE);
                    fill(n.slot("while"), w.cond());
                    block(n, "do", w.body(), w.cond().at().end());
                    return n;
                }
                case When w -> {
                    Node n = new Node(Type.WHEN);
                    fill(n.slot("when"), w.cond());
                    block(n, "do", w.body(), w.cond().at().end());
                    return n;
                }
                case ForNum f -> {
                    Node n = new Node(Type.FOR);
                    n.name = f.var();
                    fill(n.slot("from"), f.from());
                    fill(n.slot("to"), f.to());
                    Slot step = n.slot("step");
                    if (f.step() != null)
                        fill(step, f.step());
                    block(n, "do", f.body(), (f.step() != null ? f.step() : f.to()).at().end());
                    return n;
                }
                case ForIn f -> {
                    Node n = new Node(Type.EACH);
                    n.name = f.key() == null ? f.value() : f.key() + ", " + f.value();
                    fill(n.slot("in"), f.table());
                    block(n, "do", f.body(), f.table().at().end());
                    return n;
                }
                case FuncDecl f -> {
                    Node n = new Node(Type.FUNCTION);
                    n.name = cut(f.target().at()) + "(" + String.join(", ", f.fn().params()) + ")";
                    n.exported = f.exported();
                    block(n, "body", f.fn().body(), f.fn().at().start());
                    return n;
                }
                case Match m -> {
                    Node n = new Node(Type.MATCH);
                    fill(n.slot("match"), m.subject());
                    for (Case c : m.cases()) {
                        At first = c.values().get(0).at(), end = c.values().get(c.values().size() - 1).at();
                        n.slot("case").text = cut(first.start(), end.end());
                        block(n, "case " + n.bodies.size() + 1, c.body(), end.end());
                    }
                    if (m.otherwise() != null) {
                        n.hasElse = true;
                        block(n, "else", m.otherwise(), m.otherwise().isEmpty() ? m.at().start() : m.otherwise().get(0).at().start());
                    }
                    return n;
                }
                case Return r -> {
                    Node n = new Node(Type.RETURN);
                    Slot v = n.slot("value");
                    if (r.value() != null)
                        fill(v, r.value());
                    return n;
                }
                case Break b -> {
                    return new Node(Type.BREAK);
                }
                case Continue c -> {
                    return new Node(Type.CONTINUE);
                }
            }
        }

        private static boolean path(Expr e) {
            return e instanceof Name || e instanceof Field f && path(f.object());
        }

        /** Whether an expression is typed into an input rather than drawn as its own card. */
        private boolean inline(Expr e) {
            return switch (e) {
                case Num n -> true;
                case Str s -> true;
                case Bool b -> true;
                case NoneLit n -> true;
                case Name n -> true;
                case Field f -> path(f);
                case Index i -> path(i.object()) && inline(i.key());
                case Unary u -> u.op().equals("-") && u.operand() instanceof Num;
                case TableLit t -> !cut(t.at()).contains("\n") && cut(t.at()).length() <= 24;
                default -> false;
            };
        }

        private void fill(Slot slot, Expr e) {
            if (e instanceof Name n && n.name().equals(EMPTY))
                return;
            if (inline(e))
                slot.text = cut(e.at());
            else
                slot.wired = value(e);
        }

        private Node value(Expr e) {
            switch (e) {
                case Call c -> {
                    Node n = new Node(Type.CALL);
                    int first = 0;
                    if (path(c.fn()))
                        n.name = cut(c.fn().at());
                    else {
                        fill(n.slot("fn"), c.fn());
                        first = 1;
                    }
                    for (int i = 0; i < c.args().size(); i++)
                        fill(n.slot(argLabel(n.name, i)), c.args().get(i));
                    return n;
                }
                case MethodCall m -> {
                    Node n = new Node(Type.CALL);
                    if (path(m.object()))
                        n.name = cut(m.object().at()) + "." + m.name();
                    else {
                        n.name = "." + m.name();
                        fill(n.slot("on"), m.object());
                    }
                    for (int i = 0; i < m.args().size(); i++)
                        fill(n.slot(argLabel(n.name, i)), m.args().get(i));
                    return n;
                }
                case Binary b -> {
                    return op(b.op(), b.left(), b.right());
                }
                case Logic l -> {
                    return op(l.op(), l.left(), l.right());
                }
                case Unary u -> {
                    Node n = new Node(Type.UNARY);
                    n.name = u.op();
                    fill(n.slot("a"), u.operand());
                    return n;
                }
                default -> {
                    Node n = new Node(inline(e) ? Type.VALUE : Type.CODE);
                    n.name = cut(e.at());
                    return n;
                }
            }
        }

        private Node op(String op, Expr left, Expr right) {
            Node n = new Node(Type.OP);
            n.name = op;
            fill(n.slot("a"), left);
            fill(n.slot("b"), right);
            return n;
        }
    }

    /** What a library function's input is called on its card. */
    public static String argLabel(String fn, int i) {
        String[] names = switch (fn) {
            case "print" -> new String[] { "text" };
            case "link" -> new String[] { "name" };
            case "sleep" -> new String[] { "time" };
            case "avg", "delta" -> new String[] { "reading", "time" };
            case "clamp" -> new String[] { "x", "min", "max" };
            case "assert" -> new String[] { "check", "message" };
            default -> new String[0];
        };
        return i < names.length ? names[i] : "arg " + (i + 1);
    }

    /** What typed into an input becomes: a card to wire in when it is more than a plain figure or name, else null. */
    @Nullable
    public static Node expression(String text) {
        List<Diag> diags = new ArrayList<>();
        List<Stmt> body = Parser.parse("x = " + text, diags);
        if (diags.stream().anyMatch(Diag::error) || body.size() != 1 || !(body.get(0) instanceof Assign a))
            return null;
        Reader r = new Reader("x = " + text);
        return r.inline(a.value()) ? null : r.value(a.value());
    }

    // --- printing ---------------------------------------------------------------------------------

    public String print() {
        StringBuilder out = new StringBuilder();
        chain(out, start.bodies.get(0), 0);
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

    private static void chain(StringBuilder out, Body body, int depth) {
        for (Node n = body.head; n != null; n = n.next)
            statement(out, n, depth);
        comments(out, depth, body.tail);
    }

    private static void body(StringBuilder out, Body b, int depth, String header) {
        line(out, depth, note(header, b.note));
        chain(out, b, depth + 1);
    }

    private static void statement(StringBuilder out, Node n, int depth) {
        comments(out, depth, n.lead);
        switch (n.type) {
            case IF -> {
                for (int i = 0; i < n.slots.size(); i++)
                    body(out, n.bodies.get(i), depth, (i == 0 ? "if " : "else if ") + required(n.slots.get(i)) + " then");
                if (n.hasElse) {
                    Body other = n.bodies.get(n.bodies.size() - 1);
                    // "else" followed by "if" would read as an elseif
                    body(out, other, depth, other.head != null && other.head.type == Type.IF ? "else ;" : "else");
                }
                line(out, depth, note("end", n.note));
            }
            case WHILE -> {
                body(out, n.bodies.get(0), depth, "while " + required(n.slots.get(0)) + " do");
                line(out, depth, note("end", n.note));
            }
            case WHEN -> {
                body(out, n.bodies.get(0), depth, "when " + required(n.slots.get(0)));
                line(out, depth, note("end", n.note));
            }
            case FOR -> {
                Slot step = n.slots.get(2);
                body(out, n.bodies.get(0), depth, "for " + n.name + " = " + required(n.slots.get(0)) + ", " + required(n.slots.get(1))
                        + (step.empty() ? "" : ", " + required(step)) + " do");
                line(out, depth, note("end", n.note));
            }
            case EACH -> {
                body(out, n.bodies.get(0), depth, "for " + n.name + " in " + required(n.slots.get(0)) + " do");
                line(out, depth, note("end", n.note));
            }
            case FUNCTION -> {
                body(out, n.bodies.get(0), depth, (n.exported ? "global function " : "function ") + n.name);
                line(out, depth, note("end", n.note));
            }
            case MATCH -> {
                line(out, depth, "match " + required(n.slots.get(0)));
                for (int i = 1; i < n.slots.size(); i++)
                    body(out, n.bodies.get(i - 1), depth, "case " + required(n.slots.get(i)));
                if (n.hasElse)
                    body(out, n.bodies.get(n.bodies.size() - 1), depth, "else");
                line(out, depth, note("end", n.note));
            }
            default -> {
                String text = switch (n.type) {
                    case ASSIGN -> n.name + " " + n.op + " " + required(n.slots.get(0));
                    case CONST -> "const " + n.name + " = " + required(n.slots.get(0));
                    case GLOBAL -> "global " + n.name;
                    case RETURN -> n.slots.get(0).empty() ? "return" : "return " + required(n.slots.get(0));
                    case BREAK -> "break";
                    case CONTINUE -> "continue";
                    default -> expr(n, 0);
                };
                line(out, depth, note(text.startsWith("(") ? ";" + text : text, n.note));
            }
        }
    }

    private static String required(Slot s) {
        return slot(s, 0);
    }

    private static String slot(Slot s, int min) {
        if (s.wired != null)
            return expr(s.wired, min);
        if (s.text.isEmpty())
            return EMPTY;
        return min >= 9 && s.text.startsWith("-") ? "(" + s.text + ")" : s.text;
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

    /** A value card as source, bracketed when it binds looser than {@code min}. */
    public static String expr(Node n, int min) {
        int level = 10;
        String out;
        switch (n.type) {
            case OP -> {
                level = level(n.name);
                boolean right = n.name.equals("..") || n.name.equals("^");
                int a = right ? (n.name.equals("^") ? 10 : level + 1) : level;
                int b = right ? (n.name.equals("^") ? 8 : level) : level + 1;
                out = slot(n.slots.get(0), a) + " " + n.name + " " + slot(n.slots.get(1), b);
            }
            case UNARY -> {
                level = 8;
                out = (n.name.equals("not") ? "not " : n.name) + slot(n.slots.get(0), 8);
            }
            case CALL -> {
                StringBuilder b = new StringBuilder();
                int first = 0;
                if (n.name.isEmpty()) {
                    b.append(slot(n.slots.get(0), 10));
                    first = 1;
                } else if (n.name.startsWith(".")) {
                    b.append(slot(n.slots.get(0), 10)).append(n.name);
                    first = 1;
                } else
                    b.append(n.name);
                b.append('(');
                for (int i = first; i < n.slots.size(); i++)
                    b.append(i > first ? ", " : "").append(slot(n.slots.get(i), 0));
                out = b.append(')').toString();
            }
            default -> {
                out = n.name.isEmpty() ? EMPTY : n.name;
                if (n.type == Type.CODE)
                    level = 0;
            }
        }
        return level < min ? "(" + out + ")" : out;
    }

    // --- links ------------------------------------------------------------------------------------

    /** Every card, linked ones first in reading order, then the loose ones. */
    public List<Node> nodes() {
        List<Node> out = new ArrayList<>();
        collect(start, out);
        for (Node n : loose)
            collect(n, out);
        return out;
    }

    private static void collect(Node n, List<Node> out) {
        for (; n != null; n = n.next) {
            out.add(n);
            for (Slot s : n.slots)
                if (s.wired != null)
                    collect(s.wired, out);
            for (Body b : n.bodies)
                collect(b.head, out);
        }
    }

    private static boolean reaches(Node from, Node to) {
        List<Node> all = new ArrayList<>();
        collect(from, all);
        return all.contains(to);
    }

    /** Cuts every link into {@code node}, leaving it (and what follows it) loose. */
    public void unlink(Node node) {
        if (node == start)
            return;
        loose.remove(node);
        for (Node n : nodes()) {
            if (n.next == node)
                n.next = null;
            for (Slot s : n.slots)
                if (s.wired == node)
                    s.wired = null;
            for (Body b : n.bodies)
                if (b.head == node)
                    b.head = null;
        }
        loose.add(node);
    }

    /** Takes one card out of its order chain, closing the gap; what follows it stays where it was. */
    private void lift(Node node) {
        Node after = node.next;
        node.next = null;
        for (Node n : nodes()) {
            if (n.next == node)
                n.next = after;
            for (Slot s : n.slots)
                if (s.wired == node)
                    s.wired = null;
            for (Body b : n.bodies)
                if (b.head == node)
                    b.head = after;
        }
        int i = loose.indexOf(node);
        if (i >= 0) {
            loose.remove(i);
            if (after != null)
                loose.add(i, after);
        }
    }

    /**
     * Wires an order pin to {@code to}: pin -1 is "then", otherwise a body. {@code to} brings what follows it, and whatever
     * was on the pin goes after that. False when it would loop or {@code to} is not a statement.
     */
    public boolean linkOrder(Node from, int pin, Node to) {
        if (to == start || !to.type.statement || from == to || reaches(to, from))
            return false;
        if (!from.type.statement && from != start)
            return false;
        unlink(to);
        Node old = pin < 0 ? from.next : from.bodies.get(pin).head;
        if (pin < 0)
            from.next = to;
        else
            from.bodies.get(pin).head = to;
        loose.remove(to);
        if (old != null) {
            Node end = to;
            while (end.next != null)
                end = end.next;
            end.next = old;
        }
        return true;
    }

    /** Wires {@code value}'s output into an input. A call taken out of an order chain leaves the chain joined behind it. */
    public boolean linkValue(Node value, Node into, int slot) {
        if (!value.type.value || value == into || reachesBySlot(value, into))
            return false;
        lift(value);
        Slot s = into.slots.get(slot);
        if (s.wired != null)
            loose.add(s.wired);
        s.wired = value;
        s.text = "";
        return true;
    }

    private static boolean reachesBySlot(Node from, Node to) {
        for (Slot s : from.slots)
            if (s.wired != null && (s.wired == to || reachesBySlot(s.wired, to)))
                return true;
        return false;
    }

    /** Removes one card. The chain closes over it; cards wired into it or inside its bodies become loose. */
    public void delete(Node node) {
        if (node == start)
            return;
        lift(node);
        loose.remove(node);
        for (Slot s : node.slots)
            if (s.wired != null)
                loose.add(s.wired);
        for (Body b : node.bodies)
            if (b.head != null)
                loose.add(b.head);
    }

    /** The source of one card as a snippet to paste, without what follows it. */
    public static String snippet(Node n) {
        if (!n.type.statement)
            return "=" + expr(n, 0);
        StringBuilder out = new StringBuilder();
        statement(out, n, 0);
        return out.toString();
    }

    private static String chainSnippet(Node n) {
        if (!n.type.statement)
            return "=" + expr(n, 0);
        StringBuilder out = new StringBuilder();
        for (; n != null; n = n.next)
            statement(out, n, 0);
        return out.toString();
    }

    /** Adds a snippet's cards as loose ones and returns the first, or null when it does not parse. */
    @Nullable
    public Node paste(String snippet) {
        Node made;
        if (snippet.startsWith("=")) {
            String text = snippet.substring(1);
            if (text.equals(EMPTY))
                made = new Node(Type.VALUE);
            else {
                made = expression(text);
                if (made == null) {
                    made = new Node(Type.VALUE);
                    made.name = text;
                }
            }
        } else {
            NodeGraph g = parse(snippet);
            made = g == null ? null : g.start.bodies.get(0).head;
        }
        if (made != null)
            loose.add(made);
        return made;
    }

    // --- layout -----------------------------------------------------------------------------------

    private static final int GAP_X = 24, GAP_Y = 14;

    /** The card positions and loose cards, to store beside the text. */
    public String layout() {
        JsonObject o = new JsonObject();
        o.addProperty("h", print().hashCode());
        JsonArray p = new JsonArray();
        for (Node n : nodes()) {
            p.add(Math.round(n.x));
            p.add(Math.round(n.y));
        }
        o.add("p", p);
        JsonArray l = new JsonArray();
        for (Node n : loose)
            l.add(chainSnippet(n));
        o.add("l", l);
        return o.toString();
    }

    /** Puts the stored loose cards back and places every card: where it was stored if the text is unchanged, else tidily. */
    public void restore(String layout, Sizer sizes) {
        JsonArray p = null;
        try {
            if (!layout.isEmpty()) {
                JsonObject o = JsonParser.parseString(layout).getAsJsonObject();
                for (var e : o.getAsJsonArray("l"))
                    paste(e.getAsString());
                if (o.get("h").getAsInt() == print().hashCode())
                    p = o.getAsJsonArray("p");
            }
        } catch (RuntimeException ignored) {
            // a layout nobody can read costs only the positions
        }
        List<Node> all = nodes();
        if (p != null && p.size() == all.size() * 2) {
            for (int i = 0; i < all.size(); i++) {
                all.get(i).x = p.get(i * 2).getAsFloat();
                all.get(i).y = p.get(i * 2 + 1).getAsFloat();
            }
            placed = true;
        } else
            arrange(sizes);
    }

    public boolean placed() {
        return placed;
    }

    /** Order runs downward, bodies sit to the right of their card, and the values feeding a card sit to its left. */
    public void arrange(Sizer sizes) {
        float[] box = place(start, 0, 0, sizes);
        start.x = 0;
        float y = box[3] + GAP_Y * 3;
        for (Node n : loose)
            y = place(n, 0, y, sizes)[3] + GAP_Y * 2;
        placed = true;
    }

    /** Places a chain with its first card's left edge at x and returns its bounds {x0, y0, x1, y1}. */
    private float[] place(Node head, float x, float y, Sizer sizes) {
        float[] box = { x, y, x, y };
        float cy = y;
        for (Node n = head; n != null; n = n.next) {
            int w = sizes.width(n), h = sizes.height(n);
            n.x = x;
            n.y = cy;
            float bottom = cy + h;
            float vy = cy;
            for (Slot s : n.slots)
                if (s.wired != null) {
                    float[] v = feed(s.wired, x - GAP_X, vy, sizes);
                    vy = v[3] + GAP_Y / 2f;
                    bottom = Math.max(bottom, v[3]);
                    box[0] = Math.min(box[0], v[0]);
                }
            float by = cy;
            for (Body b : n.bodies) {
                if (b.head == null)
                    continue;
                // measure at the origin, then shift clear of this card
                float[] inner = place(b.head, 0, by, sizes);
                float shift = x + w + GAP_X * 2 - inner[0];
                move(b.head, shift);
                by = inner[3] + GAP_Y;
                bottom = Math.max(bottom, inner[3]);
                box[2] = Math.max(box[2], inner[2] + shift);
            }
            box[2] = Math.max(box[2], x + w);
            box[3] = Math.max(box[3], bottom);
            cy = bottom + GAP_Y;
        }
        return box;
    }

    /** Places a value card with its right edge at {@code right}, its own inputs further left. */
    private float[] feed(Node n, float right, float y, Sizer sizes) {
        int w = sizes.width(n), h = sizes.height(n);
        n.x = right - w;
        n.y = y;
        float[] box = { n.x, y, right, y + h };
        float vy = y;
        for (Slot s : n.slots)
            if (s.wired != null) {
                float[] v = feed(s.wired, n.x - GAP_X, vy, sizes);
                vy = v[3] + GAP_Y / 2f;
                box[0] = Math.min(box[0], v[0]);
                box[3] = Math.max(box[3], v[3]);
            }
        return box;
    }

    private static void move(Node head, float dx) {
        List<Node> all = new ArrayList<>();
        collect(head, all);
        for (Node n : all)
            n.x += dx;
    }
}

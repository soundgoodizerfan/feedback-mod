// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.control.feedtape.Ast.*;
import io.github.soundgoodizerfan.feedback.control.feedtape.Diag;
import io.github.soundgoodizerfan.feedback.control.feedtape.Parser;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

/**
 * The node view of a Feedtape program (spec §8, §10.8): a second view of the same text, never its own source. Statements
 * stack top to bottom; each {@code if}, {@code when}, assignment or call is a header node with its expression drawn as a tree
 * of nodes wired in to its right; bodies indent. Loops, functions, tables and anything else draw as text blocks. Every node
 * covers a span of the source, so editing a node replaces that span of text ({@link #at}); the view is rebuilt from the text
 * after each edit. Laid out once per text change, drawn from that layout.
 */
public final class ProgramNodePane {

    /** A drawn node: where it sits, what it says, and the source span it stands for. */
    public record Box(int x, int y, int w, int h, String label, int start, int end, Kind kind) {
    }

    public enum Kind { HEADER, EXPR, TEXT }

    private record Wire(int x0, int y0, int x1, int y1) {
    }

    private static final int BOX_H = 12, GAP = 10, ROW_GAP = 4, INDENT = 14, LINE_H = 10, LEAF_MAX = 110;

    private final Font font = Minecraft.getInstance().font;
    private final int top;
    private final List<Box> boxes = new ArrayList<>();
    private final List<Wire> wires = new ArrayList<>();
    private String source = "";
    @Nullable
    private Diag firstError;
    private int contentW, contentH, scrollX, scrollY;

    /** {@code top}: room left above the graph for the host's buttons. */
    public ProgramNodePane(int top) {
        this.top = top;
    }

    /** Lays the graph out for {@code text}; a no-op when the text is the one shown. */
    public void load(String text) {
        if (text.equals(source) && !boxes.isEmpty())
            return;
        source = text;
        boxes.clear();
        wires.clear();
        childExtent.clear();
        List<Diag> diags = new ArrayList<>();
        List<Stmt> body = Parser.parse(text, diags);
        firstError = diags.stream().filter(Diag::error).findFirst().orElse(null);
        contentW = 0;
        contentH = block(body, 4, 4);
    }

    // --- layout -----------------------------------------------------------------------------

    private int block(List<Stmt> body, int x, int y) {
        for (Stmt s : body)
            y = statement(s, x, y) + ROW_GAP;
        return y;
    }

    private int statement(Stmt s, int x, int y) {
        switch (s) {
            case If f -> {
                for (int i = 0; i < f.conds().size(); i++) {
                    y = header(i == 0 ? "if" : "elseif", f.at(), f.conds().get(i), x, y);
                    y = block(f.blocks().get(i), x + INDENT, y + ROW_GAP);
                }
                if (!f.otherwise().isEmpty()) {
                    box(x, y, "else", f.at(), Kind.HEADER);
                    y = block(f.otherwise(), x + INDENT, y + BOX_H + ROW_GAP);
                }
                return y - ROW_GAP;
            }
            case When w -> {
                y = header("when", w.at(), w.cond(), x, y);
                return block(w.body(), x + INDENT, y + ROW_GAP) - ROW_GAP;
            }
            case Assign a -> {
                return header(span(a.target().at()) + " " + a.op(), a.at(), a.value(), x, y);
            }
            case ExprStmt e when e.expr() instanceof Call || e.expr() instanceof MethodCall -> {
                expr(e.expr(), x, y, Kind.HEADER);
                return y + childExtent.get(e.expr());
            }
            default -> {
                return textBlock(s.at(), x, y);
            }
        }
    }

    /** A header node with an expression tree wired in to its right; returns the bottom of both. */
    private int header(String label, At at, Expr e, int x, int y) {
        Box h = box(x, y, label, at, Kind.HEADER);
        wire(h, expr(e, x + h.w() + GAP, y, Kind.EXPR));
        return y + childExtent.get(e);
    }

    /** How tall each laid-out expression's tree is, its root and children together. */
    private final java.util.IdentityHashMap<Expr, Integer> childExtent = new java.util.IdentityHashMap<>();

    private Box expr(Expr e, int x, int y, Kind kind) {
        String label;
        List<Expr> kids = new ArrayList<>();
        switch (e) {
            case Binary b -> {
                label = b.op();
                kids.add(b.left());
                kids.add(b.right());
            }
            case Logic l -> {
                label = l.op();
                kids.add(l.left());
                kids.add(l.right());
            }
            case Unary u -> {
                label = u.op();
                kids.add(u.operand());
            }
            case Call c -> {
                label = leafy(c.fn()) ? span(c.fn().at()) + "()" : "call";
                if (!leafy(c.fn()))
                    kids.add(c.fn());
                kids.addAll(c.args());
            }
            case MethodCall m -> {
                label = leafy(m.object()) ? span(m.object().at()) + "." + m.name() + "()" : "." + m.name() + "()";
                if (!leafy(m.object()))
                    kids.add(m.object());
                kids.addAll(m.args());
            }
            default -> label = span(e.at());
        }
        Box self = box(x, y, label, e.at(), kind);
        int cy = y, cx = x + self.w() + GAP;
        for (Expr k : kids) {
            wire(self, expr(k, cx, cy, Kind.EXPR));
            cy += Math.max(BOX_H, childExtent.getOrDefault(k, 0)) + ROW_GAP;
        }
        childExtent.put(e, kids.isEmpty() ? BOX_H : cy - y - ROW_GAP);
        return self;
    }

    /** Whether an expression reads as one name in a node label ({@code tank}, {@code self.clock}). */
    private static boolean leafy(Expr e) {
        return e instanceof Name || e instanceof Field f && leafy(f.object());
    }

    private int textBlock(At at, int x, int y) {
        String[] lines = span(at).split("\n", -1);
        int w = 8;
        for (String l : lines)
            w = Math.max(w, font.width(l) + 8);
        int h = lines.length * LINE_H + 4;
        add(new Box(x, y, w, h, String.join("\n", lines), at.start(), Math.min(source.length(), at.end()), Kind.TEXT));
        return y + h;
    }

    private Box box(int x, int y, String label, At at, Kind kind) {
        String shown = font.width(label) > LEAF_MAX ? font.plainSubstrByWidth(label, LEAF_MAX - 6) + "..." : label;
        return add(new Box(x, y, font.width(shown) + 8, BOX_H, shown, at.start(), Math.min(source.length(), at.end()), kind));
    }

    private Box add(Box b) {
        boxes.add(b);
        contentW = Math.max(contentW, b.x() + b.w() + 4);
        return b;
    }

    private void wire(Box from, Box to) {
        wires.add(new Wire(from.x() + from.w(), from.y() + BOX_H / 2, to.x(), to.y() + BOX_H / 2));
    }

    private String span(At at) {
        int s = Math.max(0, Math.min(source.length(), at.start())), t = Math.max(s, Math.min(source.length(), at.end()));
        return source.substring(s, t).replace('\t', ' ');
    }

    // --- drawing and input -----------------------------------------------------------------

    private int areaW, areaH;

    private int viewH() {
        return Math.max(LINE_H, areaH - top - LINE_H - 4);
    }

    public void render(Ui ui, int mx, int my, boolean editable) {
        GuiSkin skin = ui.skin();
        areaW = ui.w();
        areaH = ui.h();
        int h = viewH();
        ui.inset(0, top - 2, areaW, h + 2);
        ui.clip(1, top - 1, areaW - 2, h);
        int ox = 1 - scrollX, oy = top - scrollY;
        for (Wire w : wires) {
            int mid = (w.x0() + w.x1()) / 2;
            ui.fill(ox + w.x0(), oy + w.y0(), mid - w.x0(), 1, skin.dim());
            ui.fill(ox + mid, oy + Math.min(w.y0(), w.y1()), 1, Math.abs(w.y1() - w.y0()) + 1, skin.dim());
            ui.fill(ox + mid, oy + w.y1(), w.x1() - mid, 1, skin.dim());
        }
        Box over = editable ? at(mx, my) : null;
        for (Box b : boxes) {
            int bx = ox + b.x(), by = oy + b.y();
            if (by > top + h || by + b.h() < top)
                continue;
            if (b.kind() == Kind.HEADER)
                ui.plaque(bx, by, b.w(), b.h());
            else
                ui.inset(bx, by, b.w(), b.h());
            int colour = b == over ? skin.accent() : b.kind() == Kind.HEADER ? skin.accent() : b.kind() == Kind.TEXT ? skin.dim() : skin.ink();
            if (b.kind() == Kind.TEXT) {
                String[] lines = b.label().split("\n", -1);
                for (int i = 0; i < lines.length; i++)
                    ui.text(bx + 4, by + 3 + i * LINE_H, lines[i], b == over ? skin.accent() : skin.ink());
            } else
                ui.text(bx + 4, by + 2, b.label(), colour);
            if (b == over)
                ui.fill(bx + 2, by + b.h() - 2, b.w() - 4, 1, skin.accent());
        }
        ui.unclip();
        ui.scrollbar(areaW - 4, top - 2, h + 2, contentH, h, scrollY);
        Component line = firstError != null
                ? Component.literal(firstError.line() + ":" + firstError.col() + " ")
                        .append(Component.translatable(firstError.langKey(), firstError.arg()))
                : Component.translatable(editable ? "gui.feedback.feedtape.nodes_hint" : "gui.feedback.feedtape.nodes_view");
        ui.clipped(2, top + h + 3, areaW - 6, line.getString(), firstError != null ? skin.warn() : skin.dim());
    }

    /** The node under a pane-local point, or null. */
    @Nullable
    public Box at(double lx, double ly) {
        if (ly < top - 1 || ly > top + viewH())
            return null;
        double gx = lx - 1 + scrollX, gy = ly - top + scrollY;
        Box hit = null;
        for (Box b : boxes)
            if (gx >= b.x() && gx < b.x() + b.w() && gy >= b.y() && gy < b.y() + b.h())
                hit = b;
        return hit;
    }

    public boolean mouseScrolled(double wheel, boolean sideways) {
        if (sideways)
            scrollX = Math.max(0, Math.min(Math.max(0, contentW - areaW + 8), scrollX - (int) Math.signum(wheel) * 24));
        else
            scrollY = Math.max(0, Math.min(Math.max(0, contentH - viewH()), scrollY - (int) Math.signum(wheel) * 24));
        return true;
    }

    /** Dragging the empty graph pans it. */
    public boolean mouseDragged(double dx, double dy) {
        scrollX = Math.max(0, Math.min(Math.max(0, contentW - areaW + 8), scrollX - (int) dx));
        scrollY = Math.max(0, Math.min(Math.max(0, contentH - viewH()), scrollY - (int) dy));
        return true;
    }
}

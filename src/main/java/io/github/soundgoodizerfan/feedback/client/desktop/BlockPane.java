// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks.Block;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks.Body;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks.Kind;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks.Shape;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lib;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.TerminalLook;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The block view of a Feedtape program: the same text drawn as stacks of blocks (statements stack, control blocks wrap their bodies, values
 * nest in the inputs of the block that reads them), never its own source. The text is parsed into {@link Blocks} whenever it changes and
 * laid out top to bottom in one pass; drawing is pure pixel fills and text in screen coordinates inside the rectangle {@link #viewport}
 * gives it.
 *
 * <p>Editing: every edit changes the {@link Blocks} model, prints it and hands the text to {@code onText}, so the text stays the truth. A
 * drag picks a statement up with the substack below it (Alt: only that block) or a reporter out of its input, and drops it on the nearest
 * insertion line (statements) or the input under the pointer (reporters, shape-checked); a drop on the left strip deletes, a drop in the
 * open leaves a loose stack (kept in memory; they are not part of the program). A click on a literal or an empty input types into it.
 * Hit testing reads the boxes the last drawing pass recorded ({@link #stmts}, {@link #slots}, {@link #inserts}); Ctrl+Z / Ctrl+Y undo and
 * redo (64 snapshots of the text and the loose stacks), Ctrl+C / Ctrl+V copy and paste source, Delete removes the picked block.
 */
public final class BlockPane {

    private static final int RH = 12, SH = 18, PAD = 4, GAP = 3, BAR = 8, FOOT = 6, SLOT_EMPTY = 12, LINE = 9, MIN_MOUTH = 8, HAT_W = 64;
    private static final double MIN_ZOOM = 0.5, MAX_ZOOM = 2;
    private static final int TRASH_W = 44, SNAP = 20, DRAG_AT = 4, MAX_HISTORY = 64;

    private static final int GREY = 0xFF68727E, CONTROL = 0xFFD9A21B, VARIABLE = 0xFFE8742A, FUNCTION = 0xFF8E5BD0, DEVICE = 0xFF3E8EDE,
            OPERATOR = 0xFF3FAE5A, VALUE = 0xFF2BA6A0, LIBRARY = 0xFFC85A9E, FIELD = 0xFFEAF0F4, FIELD_TEXT = 0xFF1B2127;

    private final Font font = Minecraft.getInstance().font;
    private final GuiSkin skin;
    private final int background, comment, shown;

    private int vx, vy, vw, vh;
    @Nullable
    private Blocks blocks;
    @Nullable
    private String source;
    private boolean framed;
    private double panX, panY, zoom = 1;
    private boolean dragging;
    private double lastX, lastY;
    /** Sizes found once per load: {@code {w, h}} of a reporter or of a statement with its bodies, of a body's stack. */
    private final Map<Object, int[]> sizes = new IdentityHashMap<>();
    private final Consumer<String> onText;
    private boolean readOnly;

    /** A statement's place in the last drawing, with the body it stacks in: what a press picks up. */
    private record StmtBox(Block block, Body body, int index, int x, int y, int w, int h) {
    }

    /** An input in the last drawing: of {@code owner} at {@code idx}, or a loose reporter ({@code owner} null). */
    private record SlotBox(@Nullable Block owner, int idx, @Nullable Loose loose, int x, int y, int w, int h) {
        @Nullable
        Block occupant() {
            return owner != null ? owner.in.get(idx) : loose.reporter;
        }
    }

    /** Where a dragged stack can go: before statement {@code index} of {@code body} (or after the last). */
    private record Insert(Body body, int index, int x, int y) {
    }

    /** What was pulled out of the program and left lying on the canvas: a stack of statements or one reporter, kept in memory only. */
    private static final class Loose {
        double x, y;
        @Nullable
        Body stack;
        @Nullable
        Block reporter;

        Loose(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    private record LooseSnap(double x, double y, @Nullable String stack, @Nullable String reporter) {
    }

    private record Snap(String text, List<LooseSnap> loose) {
    }

    private final List<StmtBox> stmts = new ArrayList<>();
    private final List<SlotBox> slots = new ArrayList<>();
    private final List<Insert> inserts = new ArrayList<>();
    private boolean record;
    private final List<Loose> loose = new ArrayList<>();
    /** What a reporter dropped on a literal pushed out, so dragging it out again puts the literal back. */
    private final Map<Block, Block> displaced = new IdentityHashMap<>();
    private final Deque<Snap> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    @Nullable
    private Block selected;

    // a press that has not yet become a drag or a click
    private enum Press { NONE, PAN, SLOT, STMT }

    private Press press = Press.NONE;
    @Nullable
    private SlotBox pressSlot;
    @Nullable
    private StmtBox pressStmt;
    private double pressX, pressY;
    // what is held while dragging, and where it was grabbed (canvas units from its top left)
    @Nullable
    private List<Block> heldStack;
    @Nullable
    private Block heldReporter;
    private double grabX, grabY, mouseX, mouseY;
    @Nullable
    private Snap before;
    // inline typing into an input
    @Nullable
    private Block editOwner;
    private int editIdx, caret;
    private String typed = "";
    private long refusedUntil;

    public BlockPane(GuiSkin skin, Consumer<String> onText) {
        this.skin = skin;
        this.onText = onText;
        if (skin == GuiSkin.CONSOLE) {
            background = 0xFF15191E;
            comment = 0xFF7F8B97;
            shown = 0xFFE6EDF3;
        } else {
            background = TerminalLook.shade(skin.ink(), 0.04f);
            comment = skin.dim();
            shown = skin.ink();
        }
    }

    public void viewport(int x, int y, int w, int h) {
        vx = x;
        vy = y;
        vw = w;
        vh = h;
    }

    /** Shows {@code program}; a no-op while the text is the one already shown. */
    public void load(String program, boolean locked) {
        readOnly = locked;
        // the text pane may normalise trailing space, so a change that is only that is not a new program
        if (source != null && program.strip().equals(source.strip()))
            return;
        source = program;
        blocks = Blocks.parse(program);
        sizes.clear();
        framed = false;
        loose.clear();
        selected = null;
        editOwner = null;
        heldStack = null;
        heldReporter = null;
        press = Press.NONE;
    }

    // --- what a block says ----------------------------------------------------------------------

    /** A segment of a block's face: a word, or an input (a nested block, or null for an empty one). */
    private record Seg(@Nullable String word, @Nullable Block owner, int idx) {
        static Seg word(String w) {
            return new Seg(w, null, 0);
        }

        static Seg slot(Block owner, int idx) {
            return new Seg(null, owner, idx);
        }

        boolean slot() {
            return owner != null;
        }

        @Nullable
        Block input() {
            return owner == null ? null : owner.in.get(idx);
        }
    }

    private static boolean literal(Block b) {
        return switch (b.kind) {
            case NUM, STR, NAME, BOOL, NONE, RAW -> true;
            default -> false;
        };
    }

    private String shorten(String s) {
        int nl = s.indexOf('\n');
        String one = nl >= 0 ? s.substring(0, nl) + " ..." : s;
        return one.length() > 40 ? one.substring(0, 38) + "..." : one;
    }

    private static void args(List<Seg> out, String fn, Block b, int from) {
        for (int i = from; i < b.in.size(); i++) {
            String label = io.github.soundgoodizerfan.feedback.control.feedtape.NodeGraph.argLabel(fn, i - from);
            if (!label.startsWith("arg "))
                out.add(Seg.word(label));
            out.add(Seg.slot(b, i));
        }
    }

    /** The face of a block's header line. */
    private List<Seg> face(Block b) {
        List<Seg> s = new ArrayList<>();
        switch (b.kind) {
            case NUM, STR, NAME, BOOL, NONE, RAW -> s.add(Seg.word(shorten(b.name)));
            case FIELD -> {
                s.add(Seg.slot(b, 0));
                s.add(Seg.word("." + b.name));
            }
            case INDEX -> {
                s.add(Seg.slot(b, 0));
                s.add(Seg.word("["));
                s.add(Seg.slot(b, 1));
                s.add(Seg.word("]"));
            }
            case CALL -> {
                if (b.name.isEmpty()) {
                    s.add(Seg.word("call"));
                    s.add(Seg.slot(b, 0));
                    args(s, "", b, 1);
                } else {
                    s.add(Seg.word(b.name));
                    args(s, b.name, b, 0);
                }
            }
            case METHOD -> {
                s.add(Seg.slot(b, 0));
                s.add(Seg.word("." + b.name));
                args(s, "." + b.name, b, 1);
            }
            case BINARY, LOGIC -> {
                s.add(Seg.slot(b, 0));
                s.add(Seg.word(b.name));
                s.add(Seg.slot(b, 1));
            }
            case UNARY -> {
                s.add(Seg.word(b.name));
                s.add(Seg.slot(b, 0));
            }
            case IFEXPR -> {
                s.add(Seg.word("if"));
                s.add(Seg.slot(b, 0));
                s.add(Seg.word("then"));
                s.add(Seg.slot(b, 1));
                s.add(Seg.word("else"));
                s.add(Seg.slot(b, 2));
            }
            case SET -> {
                s.add(Seg.word("set"));
                s.add(Seg.slot(b, 0));
                s.add(Seg.word(b.name));
                s.add(Seg.slot(b, 1));
            }
            case CONST -> {
                s.add(Seg.word("const " + b.name + " ="));
                s.add(Seg.slot(b, 0));
            }
            case GLOBAL -> s.add(Seg.word("global " + b.name));
            case DO -> {
                Block e = b.in.get(0);
                if (e != null && (e.kind == Kind.CALL || e.kind == Kind.METHOD))
                    s.addAll(face(e));
                else {
                    s.add(Seg.word("do"));
                    s.add(Seg.slot(b, 0));
                }
            }
            case IF -> {
                s.add(Seg.word("if"));
                s.add(Seg.slot(b, 0));
                s.add(Seg.word("then"));
            }
            case WHILE -> {
                s.add(Seg.word("while"));
                s.add(Seg.slot(b, 0));
            }
            case WHEN -> {
                s.add(Seg.word("when"));
                s.add(Seg.slot(b, 0));
            }
            case FOR -> {
                s.add(Seg.word("for " + b.name + " from"));
                s.add(Seg.slot(b, 0));
                s.add(Seg.word("to"));
                s.add(Seg.slot(b, 1));
                if (b.in.get(2) != null) {
                    s.add(Seg.word("step"));
                    s.add(Seg.slot(b, 2));
                }
            }
            case EACH -> {
                s.add(Seg.word("for each " + b.name + " in"));
                s.add(Seg.slot(b, 0));
            }
            case FUNCTION -> s.add(Seg.word((b.exported ? "global function " : "function ") + b.name));
            case MATCH -> {
                s.add(Seg.word("match"));
                s.add(Seg.slot(b, 0));
            }
            case RETURN -> {
                s.add(Seg.word("return"));
                if (b.in.get(0) != null)
                    s.add(Seg.slot(b, 0));
            }
            case BREAK -> s.add(Seg.word("break"));
            case CONTINUE -> s.add(Seg.word("continue"));
        }
        return s;
    }

    /** The face of a later header of a C block: {@code else if cond then}, {@code case x} or {@code else}. */
    private List<Seg> sub(Block b, int i) {
        List<Seg> s = new ArrayList<>();
        String label = b.bodies.get(i).label;
        if (b.kind == Kind.MATCH && label.equals("case")) {
            s.add(Seg.word("case " + shorten(b.in.get(i + 1).name)));
        } else if (b.kind == Kind.IF && !label.equals("else")) {
            s.add(Seg.word("else if"));
            s.add(Seg.slot(b, i));
            s.add(Seg.word("then"));
        } else
            s.add(Seg.word(label));
        return s;
    }

    private static int colour(Block b) {
        return switch (b.kind) {
            case IF, WHILE, WHEN, FOR, EACH, MATCH, BREAK, CONTINUE -> CONTROL;
            case SET, CONST, GLOBAL, NAME -> VARIABLE;
            case FUNCTION, RETURN -> FUNCTION;
            case FIELD, METHOD -> DEVICE;
            case BINARY, LOGIC, UNARY, IFEXPR -> OPERATOR;
            case NUM, STR, BOOL, NONE -> VALUE;
            case INDEX, RAW -> GREY;
            case CALL -> b.name.isEmpty() || b.name.contains(".") || !Lib.names().contains(b.name) ? FUNCTION : LIBRARY;
            case DO -> b.in.get(0) == null ? GREY : colour(b.in.get(0));
        };
    }

    // --- sizes ----------------------------------------------------------------------------------

    private int wordW(String w) {
        return font.width(w);
    }

    private boolean editing(@Nullable Block owner, int idx) {
        return owner != null && owner == editOwner && idx == editIdx;
    }

    /** Width and height of a row of segments, padded for a block of height at least {@code min} with {@code pad} each side. */
    private int[] row(List<Seg> segs, int min, int pad) {
        int w = PAD * 2, h = 0;
        boolean first = true;
        for (Seg s : segs) {
            if (!first)
                w += GAP;
            first = false;
            if (s.slot()) {
                int[] c = slotSize(s);
                w += c[0];
                h = Math.max(h, c[1]);
            } else
                w += wordW(s.word());
        }
        return new int[] { w, Math.max(min, h + 2 * pad) };
    }

    private int[] slotSize(Seg s) {
        if (editing(s.owner(), s.idx()))
            return new int[] { Math.max(SLOT_EMPTY, wordW(typed) + 10), 10 };
        return slotSize(s.input());
    }

    private int[] slotSize(@Nullable Block b) {
        if (b == null)
            return new int[] { SLOT_EMPTY, 10 };
        return reporter(b);
    }

    /** A reporter nested in an input: a literal is a light pill, anything else a block of its own. */
    private int[] reporter(Block b) {
        int[] hit = sizes.get(b);
        if (hit != null)
            return hit;
        int[] out;
        if (literal(b))
            out = new int[] { wordW(shorten(b.name)) + 8, 10 };
        else {
            out = row(face(b), RH, 2);
            if (b.shape() == Shape.BOOLEAN)
                out[0] += 6;
        }
        // a block being typed into changes size with every key, so only a settled one is remembered
        if (editOwner == null)
            sizes.put(b, out);
        return out;
    }

    private int leadH(Block b) {
        if (b.lead.isEmpty())
            return 0;
        return (b.lead.split("\n", -1).length - 1) * LINE + 2;
    }

    /** A statement with its bodies and its lead comments: width and height. */
    private int[] statement(Block b) {
        int[] hit = sizes.get(b);
        if (hit != null)
            return hit;
        int[] head = row(face(b), SH, 3);
        int w = head[0], h = head[1];
        if (b.shape() == Shape.C) {
            for (int i = 0; i < b.bodies.size(); i++) {
                if (i > 0) {
                    int[] s = row(sub(b, i), 14, 2);
                    w = Math.max(w, s[0]);
                    h += s[1];
                }
                int[] body = stack(b.bodies.get(i));
                w = Math.max(w, BAR + body[0] + 4);
                h += Math.max(MIN_MOUTH, body[1]);
            }
            h += FOOT;
        }
        int[] out = { w, h + leadH(b) };
        if (editOwner == null)
            sizes.put(b, out);
        return out;
    }

    private int[] stack(Body body) {
        int[] hit = sizes.get(body);
        if (hit != null)
            return hit;
        int w = 0, h = 0;
        for (Block b : body.stmts) {
            int[] s = statement(b);
            w = Math.max(w, s[0]);
            h += s[1];
        }
        h += tailH(body);
        int[] out = { w, h };
        if (editOwner == null)
            sizes.put(body, out);
        return out;
    }

    private static int tailH(Body body) {
        return body.tail.isEmpty() ? 0 : (body.tail.split("\n", -1).length - 1) * LINE;
    }

    // --- drawing --------------------------------------------------------------------------------

    private static int darker(int c) {
        return TerminalLook.shade(c, 0.6f);
    }

    /** Fills a rounded or pointed shape row by row: the corners of a block, the ends of a pill or a pointed truth value. */
    private static void shape(GuiGraphics g, Shape shape, int x, int y, int w, int h, int colour) {
        for (int r = 0; r < h; r++) {
            int d = Math.min(r, h - 1 - r), inset = switch (shape) {
                case REPORTER -> d == 0 ? 2 : d < 3 ? 1 : 0;
                case BOOLEAN -> Math.max(0, h / 2 - 1 - d);
                default -> d == 0 ? 1 : 0;
            };
            g.fill(x + inset, y + r, x + w - inset, y + r + 1, colour);
        }
    }

    private void block(GuiGraphics g, Shape s, int x, int y, int w, int h, int colour) {
        shape(g, s, x, y, w, h, darker(colour));
        shape(g, s, x + 1, y + 1, w - 2, h - 2, colour);
    }

    private void text(GuiGraphics g, String t, int x, int y, int rowH, int colour) {
        g.drawString(font, t, x, y + (rowH - 8) / 2, colour, false);
    }

    private void outline(GuiGraphics g, int x, int y, int w, int h, int colour) {
        g.renderOutline(x - 1, y - 1, w + 2, h + 2, colour);
    }

    /** Paints a row of segments left to right inside a block at ({@code x}, {@code y}) of height {@code h}. */
    private void paintRow(GuiGraphics g, List<Seg> segs, int x, int y, int h) {
        int cx = x + PAD;
        boolean first = true;
        for (Seg s : segs) {
            if (!first)
                cx += GAP;
            first = false;
            if (s.slot()) {
                int[] c = slotSize(s);
                paintSlot(g, s.owner(), s.idx(), null, cx, y + (h - c[1]) / 2, c);
                cx += c[0];
            } else {
                text(g, s.word(), cx, y, h, 0xFFFFFFFF);
                cx += wordW(s.word());
            }
        }
    }

    /** Paints what stands in an input (or a loose reporter when {@code owner} is null), and records the input's box. */
    private void paintSlot(GuiGraphics g, @Nullable Block owner, int idx, @Nullable Loose lost, int x, int y, int[] size) {
        Block b = owner != null ? owner.in.get(idx) : lost.reporter;
        if (record)
            slots.add(new SlotBox(owner, idx, lost, x, y, size[0], size[1]));
        if (editing(owner, idx)) {
            shape(g, Shape.REPORTER, x, y, size[0], size[1], FIELD);
            outline(g, x, y, size[0], size[1], skin.accent());
            text(g, typed, x + 5, y, size[1], FIELD_TEXT);
            int cx = x + 5 + wordW(typed.substring(0, Math.min(caret, typed.length())));
            if ((net.minecraft.Util.getMillis() / 400) % 2 == 0)
                g.fill(cx, y + 1, cx + 1, y + size[1] - 1, FIELD_TEXT);
            return;
        }
        if (b == null) {
            shape(g, Shape.REPORTER, x, y, size[0], size[1], 0x60000000);
            return;
        }
        if (literal(b)) {
            shape(g, Shape.REPORTER, x, y, size[0], size[1], FIELD);
            text(g, shorten(b.name), x + 4, y, size[1], FIELD_TEXT);
        } else {
            Shape sh = b.shape();
            block(g, sh, x, y, size[0], size[1], colour(b));
            paintRow(g, face(b), x + (sh == Shape.BOOLEAN ? 3 : 0), y, size[1]);
        }
        if (b == selected)
            outline(g, x, y, size[0], size[1], skin.accent());
    }

    private int paintBody(GuiGraphics g, Body body, int x, int y) {
        for (int i = 0; i < body.stmts.size(); i++) {
            if (record)
                inserts.add(new Insert(body, i, x, y));
            y += paintStatement(g, body.stmts.get(i), body, i, x, y);
        }
        if (record)
            inserts.add(new Insert(body, body.stmts.size(), x, y));
        String[] tail = body.tail.isEmpty() ? new String[0] : body.tail.split("\n", -1);
        for (int i = 0; i < tail.length - 1; i++, y += LINE)
            text(g, tail[i], x + 2, y, LINE, comment);
        return y;
    }

    /** Paints one statement at ({@code x}, {@code y}) and returns its height. */
    private int paintStatement(GuiGraphics g, Block b, @Nullable Body in, int index, int x, int y) {
        int[] size = statement(b);
        int top = y;
        if (!b.lead.isEmpty()) {
            String[] lines = b.lead.split("\n", -1);
            for (int i = 0; i < lines.length - 1; i++, y += LINE)
                text(g, lines[i], x + 2, y, LINE, comment);
            y += 2;
        }
        int colour = colour(b), headH = row(face(b), SH, 3)[1];
        Shape sh = b.shape();
        int w = size[0], h = size[1] - (y - top);
        if (record && in != null)
            stmts.add(new StmtBox(b, in, index, x, y, w, h));
        if (sh != Shape.C) {
            block(g, sh, x, y, w, headH, colour);
            // the notch every stacked block has
            g.fill(x + 8, y, x + 14, y + 1, darker(colour));
            paintRow(g, face(b), x, y, headH);
            if (!b.note.isEmpty())
                text(g, b.note, x + w + 6, y, headH, comment);
            if (b == selected)
                outline(g, x, y, w, h, skin.accent());
            return y + headH - top;
        }
        int cy = y;
        block(g, Shape.STATEMENT, x, y, w, headH, colour);
        g.fill(x + 8, y, x + 14, y + 1, darker(colour));
        paintRow(g, face(b), x, y, headH);
        cy += headH;
        for (int i = 0; i < b.bodies.size(); i++) {
            if (i > 0) {
                int subH = row(sub(b, i), 14, 2)[1];
                block(g, Shape.STATEMENT, x, cy, w, subH, colour);
                paintRow(g, sub(b, i), x, cy, subH);
                cy += subH;
            }
            int[] body = stack(b.bodies.get(i));
            int mouth = Math.max(MIN_MOUTH, body[1]);
            // the bar down the side the body hangs from
            g.fill(x, cy, x + BAR, cy + mouth, darker(colour));
            g.fill(x + 1, cy, x + BAR, cy + mouth, colour);
            paintBody(g, b.bodies.get(i), x + BAR, cy);
            cy += mouth;
        }
        block(g, Shape.STATEMENT, x, cy, w, FOOT, colour);
        if (!b.note.isEmpty())
            text(g, b.note, x + w + 6, cy - 3, FOOT + 6, comment);
        if (b == selected)
            outline(g, x, y, w, h, skin.accent());
        return y + h - top;
    }

    public void render(GuiGraphics g, int mx, int my) {
        mouseX = mx;
        mouseY = my;
        g.fill(vx, vy, vx + vw, vy + vh, background);
        if (blocks == null) {
            int y = vy + 8;
            for (var line : font.split(Component.translatable("gui.feedback.feedtape.blocks_broken"), vw - 16)) {
                g.drawString(font, line, vx + 8, y, 0xFFFF6B6B, false);
                y += 10;
            }
            return;
        }
        if (!framed && vw > 0) {
            framed = true;
            panX = panY = 0;
            zoom = 1;
        }
        stmts.clear();
        slots.clear();
        inserts.clear();
        record = true;
        g.enableScissor(vx, vy, vx + vw, vy + vh);
        g.pose().pushPose();
        g.pose().translate(vx + 8 + panX, vy + 8 + panY, 0);
        g.pose().scale((float) zoom, (float) zoom, 1f);
        // the program's hat, then its stack
        block(g, Shape.STATEMENT, 0, 0, HAT_W, 14, GREY);
        text(g, Component.translatable("gui.feedback.feedtape.blocks_program").getString(), PAD, 0, 14, 0xFFFFFFFF);
        paintBody(g, blocks.program, 0, 14);
        for (Loose l : loose) {
            if (l.stack != null)
                paintBody(g, l.stack, (int) l.x, (int) l.y);
            else if (l.reporter != null)
                paintSlot(g, null, 0, l, (int) l.x, (int) l.y, slotSize(l.reporter));
        }
        record = false;
        if (heldStack != null || heldReporter != null)
            paintHeld(g);
        g.pose().popPose();
        g.disableScissor();
        if (heldStack != null || heldReporter != null)
            paintTrash(g);
        boolean refused = net.minecraft.Util.getMillis() < refusedUntil;
        Component hint = Component.translatable(refused ? "gui.feedback.feedtape.blocks_refused" : readOnly ? "gui.feedback.feedtape.blocks_view" : "gui.feedback.feedtape.blocks_hint");
        g.drawString(font, font.plainSubstrByWidth(hint.getString(), vw - 12), vx + 6, vy + vh - 11, refused ? 0xFFFF6B6B : comment, false);
    }

    private double canvasX(double sx) {
        return (sx - vx - 8 - panX) / zoom;
    }

    private double canvasY(double sy) {
        return (sy - vy - 8 - panY) / zoom;
    }

    /** The held stack or reporter under the pointer, and what it would land on. */
    private void paintHeld(GuiGraphics g) {
        double hx = canvasX(mouseX) - grabX, hy = canvasY(mouseY) - grabY;
        if (heldStack != null) {
            Insert at = snapFor(hx, hy);
            if (at != null)
                g.fill(at.x(), at.y() - 1, at.x() + 72, at.y() + 1, skin.accent());
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            int y = (int) hy;
            for (Block b : heldStack)
                y += paintStatement(g, b, null, 0, (int) hx, y);
            g.pose().popPose();
        } else {
            SlotBox to = slotFor(heldReporter);
            if (to != null)
                outline(g, to.x(), to.y(), to.w(), to.h(), skin.accent());
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            Loose tmp = new Loose(hx, hy);
            tmp.reporter = heldReporter;
            paintSlot(g, null, 0, tmp, (int) hx, (int) hy, slotSize(heldReporter));
            g.pose().popPose();
        }
    }

    private void paintTrash(GuiGraphics g) {
        boolean over = mouseX < vx + TRASH_W;
        g.fill(vx, vy, vx + TRASH_W, vy + vh, over ? 0x90B03030 : 0x50602020);
        String t = Component.translatable("gui.feedback.feedtape.blocks_delete").getString();
        int y = vy + 8;
        for (var line : font.split(Component.literal(t), TRASH_W - 8)) {
            g.drawString(font, line, vx + 4, y, 0xFFFFFFFF, false);
            y += 10;
        }
    }

    // --- picking and dropping ---------------------------------------------------------------------

    /** The insertion line nearest the held stack's top left within reach that the stack may go on, or null. */
    @Nullable
    private Insert snapFor(double hx, double hy) {
        if (heldStack == null || heldStack.isEmpty())
            return null;
        boolean ends = heldStack.get(heldStack.size() - 1).shape() == Shape.CAP;
        Insert best = null;
        double bestD = SNAP;
        for (Insert i : inserts) {
            // nothing follows a return, break or continue
            if (i.index() > 0 && i.body().stmts.get(i.index() - 1).shape() == Shape.CAP)
                continue;
            if (ends && i.index() < i.body().stmts.size())
                continue;
            double d = Math.hypot(hx - i.x(), hy - i.y());
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    private static boolean boolSlot(Block owner, int idx) {
        return switch (owner.kind) {
            case IF, WHILE, WHEN -> true;
            case IFEXPR -> idx == 0;
            case LOGIC -> !owner.name.equals("??");
            case UNARY -> owner.name.equals("not");
            default -> false;
        };
    }

    /** Whether {@code held} fits input {@code idx} of {@code owner}: a condition takes a truth value or anything that may be one, a target takes a name. */
    private static boolean accepts(Block owner, int idx, Block held) {
        if (owner.kind == Kind.SET && idx == 0)
            return held.kind == Kind.NAME || held.kind == Kind.FIELD || held.kind == Kind.INDEX;
        if (boolSlot(owner, idx))
            return held.shape() == Shape.BOOLEAN || switch (held.kind) {
                case NAME, FIELD, INDEX, CALL, METHOD, IFEXPR, RAW, LOGIC -> true;
                default -> false;
            };
        return true;
    }

    /** The smallest input under the pointer that takes {@code held}, or null. */
    @Nullable
    private SlotBox slotFor(@Nullable Block held) {
        if (held == null)
            return null;
        double cx = canvasX(mouseX), cy = canvasY(mouseY);
        SlotBox best = null;
        for (SlotBox s : slots)
            if (s.owner() != null && cx >= s.x() && cx < s.x() + s.w() && cy >= s.y() && cy < s.y() + s.h() && accepts(s.owner(), s.idx(), held)
                    && (best == null || s.w() * s.h() < best.w() * best.h()))
                best = s;
        return best;
    }

    private Snap snap() {
        List<LooseSnap> l = new ArrayList<>();
        for (Loose x : loose)
            l.add(new LooseSnap(x.x, x.y, x.stack == null ? null : Blocks.print(x.stack.stmts), x.reporter == null ? null : Blocks.expr(x.reporter, 0)));
        return new Snap(blocks == null ? "" : blocks.print(), l);
    }

    private void restore(Snap s) {
        Blocks b = Blocks.parse(s.text());
        if (b == null)
            return;
        blocks = b;
        loose.clear();
        for (LooseSnap l : s.loose()) {
            Loose x = new Loose(l.x(), l.y());
            if (l.stack() != null) {
                List<Block> st = Blocks.parseStack(l.stack());
                if (st == null)
                    continue;
                x.stack = new Body("loose");
                x.stack.stmts.addAll(st);
            } else if (l.reporter() != null) {
                x.reporter = Blocks.expression(l.reporter());
                if (x.reporter == null)
                    continue;
            }
            loose.add(x);
        }
        selected = null;
        editOwner = null;
        sizes.clear();
        push(s.text());
    }

    private void keep(Snap s) {
        undo.addFirst(s);
        while (undo.size() > MAX_HISTORY)
            undo.removeLast();
        redo.clear();
    }

    /** Writes the model to the text and hands it on; the loose stacks that emptied go. */
    private void commit() {
        loose.removeIf(l -> l.stack != null && l.stack.stmts.isEmpty());
        sizes.clear();
        if (blocks != null)
            push(blocks.print());
    }

    private void push(String text) {
        if (!text.equals(source)) {
            source = text;
            onText.accept(text);
        }
    }

    private static String describe(@Nullable Block b) {
        return b == null ? "empty" : b.kind + (b.name.isEmpty() ? "" : "(" + b.name + ")");
    }

    private void pickUp(double mx, double my) {
        double cx = canvasX(pressX), cy = canvasY(pressY);
        before = snap();
        if (press == Press.SLOT && pressSlot != null) {
            SlotBox s = pressSlot;
            Block r = s.occupant();
            if (r == null)
                return;
            if (s.owner() != null)
                s.owner().in.set(s.idx(), displaced.remove(r));
            else
                loose.remove(s.loose());
            heldReporter = r;
            grabX = cx - s.x();
            grabY = cy - s.y();
            Feedback.LOGGER.debug("Block pick up reporter {} from {}[{}]", describe(r), s.owner() == null ? "loose" : describe(s.owner()), s.idx());
        } else if (press == Press.STMT && pressStmt != null) {
            StmtBox s = pressStmt;
            int from = s.index(), to = Screen.hasAltDown() ? from + 1 : s.body().stmts.size();
            heldStack = new ArrayList<>(s.body().stmts.subList(from, to));
            s.body().stmts.subList(from, to).clear();
            grabX = cx - s.x();
            grabY = cy - s.y();
            Feedback.LOGGER.debug("Block pick up {} statement(s) from {}[{}], first {}", heldStack.size(), s.body().label, from, describe(s.block()));
        }
        selected = null;
        sizes.clear();
        press = Press.NONE;
        pressStmt = null;
        pressSlot = null;
    }

    private void drop() {
        double hx = canvasX(mouseX) - grabX, hy = canvasY(mouseY) - grabY;
        boolean trash = mouseX < vx + TRASH_W;
        if (heldStack != null) {
            Insert at = trash ? null : snapFor(hx, hy);
            if (trash)
                Feedback.LOGGER.debug("Block drop: {} statement(s) deleted on the left strip", heldStack.size());
            else if (at != null) {
                at.body().stmts.addAll(at.index(), heldStack);
                Feedback.LOGGER.debug("Block drop: {} statement(s) into {}[{}] at ({}, {})", heldStack.size(), at.body().label, at.index(), at.x(), at.y());
            } else {
                Loose l = new Loose(hx, hy);
                l.stack = new Body("loose");
                l.stack.stmts.addAll(heldStack);
                loose.add(l);
                Feedback.LOGGER.debug("Block drop: {} statement(s) left loose at ({}, {}); nearest line was out of reach", heldStack.size(), (int) hx, (int) hy);
            }
        } else if (heldReporter != null) {
            SlotBox to = trash ? null : slotFor(heldReporter);
            if (trash) {
                displaced.remove(heldReporter);
                Feedback.LOGGER.debug("Block drop: reporter {} deleted on the left strip", describe(heldReporter));
            } else if (to != null) {
                Block old = to.owner().in.get(to.idx());
                if (old != null) {
                    if (literal(old))
                        displaced.put(heldReporter, old);
                    else {
                        Loose l = new Loose(to.x() + 8, to.y() + 8);
                        l.reporter = old;
                        loose.add(l);
                    }
                }
                to.owner().in.set(to.idx(), heldReporter);
                Feedback.LOGGER.debug("Block drop: reporter {} into {}[{}] (was {})", describe(heldReporter), describe(to.owner()), to.idx(), describe(old));
            } else {
                Loose l = new Loose(hx, hy);
                l.reporter = heldReporter;
                loose.add(l);
                Feedback.LOGGER.debug("Block drop: reporter {} left loose at ({}, {}); no input under the pointer takes it", describe(heldReporter), (int) hx, (int) hy);
            }
        }
        heldStack = null;
        heldReporter = null;
        if (before != null)
            keep(before);
        before = null;
        commit();
    }

    // --- typing into an input ---------------------------------------------------------------------

    private void startEdit(Block owner, int idx) {
        Block b = owner.in.get(idx);
        editOwner = owner;
        editIdx = idx;
        typed = b == null ? "" : b.name;
        caret = typed.length();
        selected = null;
        sizes.clear();
        Feedback.LOGGER.debug("Block edit input {}[{}] = '{}'", describe(owner), idx, typed);
    }

    private void endEdit(boolean apply) {
        Block owner = editOwner;
        if (owner == null)
            return;
        if (apply) {
            String text = typed.strip();
            Block now = owner.in.get(editIdx);
            Block next = null;
            if (!text.isEmpty()) {
                next = Blocks.expression(text);
                if (next == null) {
                    refusedUntil = net.minecraft.Util.getMillis() + 3000;
                    Feedback.LOGGER.debug("Block edit refused: '{}' does not parse as a value", text);
                    return;
                }
            }
            if (!(now == null && next == null) && !(now != null && next != null && Blocks.expr(now, 0).equals(Blocks.expr(next, 0)))) {
                Snap was = snap();
                owner.in.set(editIdx, next);
                displaced.remove(now);
                keep(was);
                Feedback.LOGGER.debug("Block edit input {}[{}]: {} -> {}", describe(owner), editIdx, describe(now), describe(next));
            }
        }
        editOwner = null;
        commit();
    }

    // --- input ----------------------------------------------------------------------------------

    private boolean inside(double mx, double my) {
        return mx >= vx && my >= vy && mx < vx + vw && my < vy + vh;
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (!inside(mx, my))
            return false;
        if (editOwner != null)
            endEdit(true);
        mouseX = mx;
        mouseY = my;
        pressX = mx;
        pressY = my;
        press = Press.PAN;
        pressSlot = null;
        pressStmt = null;
        if (button != 0 || blocks == null)
            return true;
        double cx = canvasX(mx), cy = canvasY(my);
        for (SlotBox s : slots)
            if (cx >= s.x() && cx < s.x() + s.w() && cy >= s.y() && cy < s.y() + s.h() && (pressSlot == null || s.w() * s.h() < pressSlot.w() * pressSlot.h()))
                pressSlot = s;
        if (pressSlot != null) {
            press = Press.SLOT;
            return true;
        }
        for (StmtBox s : stmts)
            if (cx >= s.x() && cx < s.x() + s.w() && cy >= s.y() && cy < s.y() + s.h() && (pressStmt == null || s.w() * s.h() < pressStmt.w() * pressStmt.h()))
                pressStmt = s;
        if (pressStmt != null)
            press = Press.STMT;
        return true;
    }

    public boolean mouseDragged(double mx, double my) {
        mouseX = mx;
        mouseY = my;
        if (heldStack != null || heldReporter != null)
            return true;
        if (press == Press.PAN) {
            panX += mx - pressX;
            panY += my - pressY;
            pressX = mx;
            pressY = my;
            return true;
        }
        if ((press == Press.SLOT || press == Press.STMT) && !readOnly && Math.hypot(mx - pressX, my - pressY) >= DRAG_AT) {
            pickUp(mx, my);
            return true;
        }
        return press != Press.NONE;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        mouseX = mx;
        mouseY = my;
        if (heldStack != null || heldReporter != null) {
            drop();
            press = Press.NONE;
            return true;
        }
        Press was = press;
        press = Press.NONE;
        if (was == Press.SLOT && pressSlot != null) {
            Block occ = pressSlot.occupant();
            if (!readOnly && pressSlot.owner() != null && (occ == null || literal(occ)))
                startEdit(pressSlot.owner(), pressSlot.idx());
            else
                selected = occ;
        } else if (was == Press.STMT && pressStmt != null)
            selected = pressStmt.block();
        else if (was == Press.PAN)
            selected = null;
        pressSlot = null;
        pressStmt = null;
        return was != Press.NONE;
    }

    public boolean mouseScrolled(double mx, double my, double wheel) {
        if (!inside(mx, my))
            return false;
        if (Screen.hasControlDown()) {
            double old = zoom;
            zoom = Mth.clamp(zoom * Math.pow(1.15, wheel), MIN_ZOOM, MAX_ZOOM);
            // zoom about the pointer
            double px = mx - vx - 8, py = my - vy - 8;
            panX = px - (px - panX) * zoom / old;
            panY = py - (py - panY) * zoom / old;
        } else
            panY += wheel * 24;
        return true;
    }

    public boolean typing() {
        return editOwner != null;
    }

    /** Takes {@code target} out of the program (and the loose pieces); with {@code below} the statements after it go too. */
    private boolean remove(Block target, boolean below) {
        if (blocks != null && removeFrom(blocks.program, target, below))
            return true;
        for (Loose l : new ArrayList<>(loose)) {
            if (l.reporter == target) {
                loose.remove(l);
                return true;
            }
            if (l.stack != null && removeFrom(l.stack, target, below))
                return true;
        }
        return false;
    }

    private boolean removeFrom(Body body, Block t, boolean below) {
        for (int i = 0; i < body.stmts.size(); i++) {
            Block b = body.stmts.get(i);
            if (b == t) {
                if (below)
                    body.stmts.subList(i, body.stmts.size()).clear();
                else
                    body.stmts.remove(i);
                return true;
            }
            if (removeReporter(b, t))
                return true;
            for (Body inner : b.bodies)
                if (removeFrom(inner, t, below))
                    return true;
        }
        return false;
    }

    private boolean removeReporter(Block owner, Block t) {
        for (int j = 0; j < owner.in.size(); j++) {
            Block r = owner.in.get(j);
            if (r == t) {
                owner.in.set(j, displaced.remove(t));
                return true;
            }
            if (r != null && removeReporter(r, t))
                return true;
        }
        return false;
    }

    @Nullable
    private StmtBox boxOf(Block b) {
        for (StmtBox s : stmts)
            if (s.block() == b)
                return s;
        return null;
    }

    private void edited(Runnable change) {
        Snap was = snap();
        change.run();
        keep(was);
        commit();
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (editOwner != null) {
            switch (key) {
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> endEdit(true);
                case GLFW.GLFW_KEY_ESCAPE -> endEdit(false);
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (caret > 0) {
                        typed = typed.substring(0, caret - 1) + typed.substring(caret);
                        caret--;
                    }
                }
                case GLFW.GLFW_KEY_DELETE -> {
                    if (caret < typed.length())
                        typed = typed.substring(0, caret) + typed.substring(caret + 1);
                }
                case GLFW.GLFW_KEY_LEFT -> caret = Math.max(0, caret - 1);
                case GLFW.GLFW_KEY_RIGHT -> caret = Math.min(typed.length(), caret + 1);
                case GLFW.GLFW_KEY_HOME -> caret = 0;
                case GLFW.GLFW_KEY_END -> caret = typed.length();
                default -> {
                    if (Screen.isPaste(key)) {
                        String clip = Minecraft.getInstance().keyboardHandler.getClipboard().replace("\n", " ");
                        typed = typed.substring(0, caret) + clip + typed.substring(caret);
                        caret += clip.length();
                    }
                }
            }
            sizes.clear();
            return true;
        }
        if (key == GLFW.GLFW_KEY_HOME) {
            panX = panY = 0;
            zoom = 1;
            return true;
        }
        if (readOnly || blocks == null)
            return false;
        boolean ctrl = Screen.hasControlDown();
        if (ctrl && key == GLFW.GLFW_KEY_Z && !Screen.hasShiftDown()) {
            step(undo, redo);
            return true;
        }
        if (ctrl && (key == GLFW.GLFW_KEY_Y || key == GLFW.GLFW_KEY_Z && Screen.hasShiftDown())) {
            step(redo, undo);
            return true;
        }
        if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
            Block t = selected;
            if (t == null)
                return false;
            boolean below = Screen.hasShiftDown();
            edited(() -> remove(t, below));
            Feedback.LOGGER.debug("Block delete {}{}", describe(t), below ? " and the statements below" : "");
            selected = null;
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_C && selected != null) {
            Minecraft.getInstance().keyboardHandler.setClipboard(selected.kind.statement() ? Blocks.print(List.of(selected)) : Blocks.expr(selected, 0));
            return true;
        }
        if (ctrl && key == GLFW.GLFW_KEY_V) {
            paste(Minecraft.getInstance().keyboardHandler.getClipboard());
            return true;
        }
        return false;
    }

    private void step(Deque<Snap> take, Deque<Snap> give) {
        if (take.isEmpty())
            return;
        give.addFirst(snap());
        restore(take.removeFirst());
        Feedback.LOGGER.debug("Block undo/redo: {} back, {} forward", undo.size(), redo.size());
    }

    /** Pastes source: statements go under the picked statement (or at the end of the program), a lone value is left loose. */
    private void paste(String text) {
        List<Block> st = Blocks.parseStack(text);
        if (st != null && !st.isEmpty()) {
            StmtBox at = selected == null ? null : boxOf(selected);
            edited(() -> {
                if (at != null)
                    at.body().stmts.addAll(at.index() + 1, st);
                else
                    blocks.program.stmts.addAll(st);
            });
            Feedback.LOGGER.debug("Block paste {} statement(s) {}", st.size(), at == null ? "at the end" : "under " + describe(at.block()));
            return;
        }
        Block r = Blocks.expression(text.strip());
        if (r == null) {
            refusedUntil = net.minecraft.Util.getMillis() + 3000;
            return;
        }
        Loose l = new Loose(-canvasX(vx) + 20, -canvasY(vy) + 20);
        l.reporter = r;
        edited(() -> loose.add(l));
    }

    public boolean charTyped(char c) {
        if (editOwner == null || c < 32 || c == 127)
            return false;
        typed = typed.substring(0, caret) + c + typed.substring(caret);
        caret++;
        sizes.clear();
        return true;
    }
}

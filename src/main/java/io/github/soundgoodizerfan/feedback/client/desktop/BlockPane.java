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
import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks.Block;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks.Body;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks.Kind;
import io.github.soundgoodizerfan.feedback.control.feedtape.Blocks.Shape;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lib;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.TerminalLook;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;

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
    private static final int PALETTE_W = 100, SNAP = 20, DRAG_AT = 4, MAX_HISTORY = 64, CHIP = 14, ENTRY_H = 15, DROP_ROWS = 8, DROP_H = 11;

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

    /** A block's own name in the last drawing (a variable, field or function name): a click types into it. */
    private record NameBox(Block owner, int x, int y, int w, int h) {
    }

    private final List<NameBox> names = new ArrayList<>();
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
    private enum Press { NONE, PAN, SLOT, STMT, PALETTE }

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
    // the suggestions under a box being typed into: what matches, the row picked with the arrows, and where it was drawn
    private List<String> options = List.of();
    private int pick = -1, dropX, dropY, dropW;
    private boolean dropShown;
    // the palette: the category showing and how far its list is scrolled, and the entry a press began on
    private int palTab, palScroll;
    @Nullable
    private Entry pressEntry;
    @Nullable
    private NameBox pressName;
    // layout persistence: set once the stored layout was read, and whether anything changed since it was last saved
    private boolean seeded, layoutDirty;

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
    public void load(String program, boolean locked, String stored) {
        readOnly = locked;
        if (!seeded) {
            seeded = true;
            applyLayout(stored);
        }
        // the text pane may normalise trailing space, so a change that is only that is not a new program
        if (source != null && program.strip().equals(source.strip()))
            return;
        source = program;
        blocks = Blocks.parse(program);
        sizes.clear();
        selected = null;
        editOwner = null;
        heldStack = null;
        heldReporter = null;
        press = Press.NONE;
    }

    // --- the stored layout ------------------------------------------------------------------------

    /** The layout to keep with the program, as a string: scroll, zoom and the loose pieces; null before the view has been opened. */
    @Nullable
    public String layout() {
        if (!seeded)
            return null;
        JsonObject o = new JsonObject();
        o.addProperty("v", 1);
        o.addProperty("zoom", zoom);
        o.addProperty("x", panX);
        o.addProperty("y", panY);
        JsonArray list = new JsonArray();
        for (Loose l : loose) {
            JsonObject j = new JsonObject();
            j.addProperty("x", l.x);
            j.addProperty("y", l.y);
            if (l.stack != null)
                j.addProperty("stack", Blocks.print(l.stack.stmts));
            else if (l.reporter != null)
                j.addProperty("value", Blocks.expr(l.reporter, 0));
            list.add(j);
        }
        o.add("loose", list);
        String out = o.toString();
        // too long to keep: the loose pieces go before the program does
        if (out.length() > io.github.soundgoodizerfan.feedback.control.ControlTuning.FILE_TEXT_MAX * 2) {
            o.add("loose", new JsonArray());
            out = o.toString();
        }
        return out;
    }

    /** Reads a stored layout; anything that is not one (an empty string, or the layout of an older editor) is ignored. */
    private void applyLayout(String stored) {
        if (stored == null || stored.isEmpty())
            return;
        try {
            JsonObject o = JsonParser.parseString(stored).getAsJsonObject();
            if (o.get("v").getAsInt() != 1)
                return;
            zoom = Mth.clamp(o.get("zoom").getAsDouble(), MIN_ZOOM, MAX_ZOOM);
            panX = o.get("x").getAsDouble();
            panY = o.get("y").getAsDouble();
            loose.clear();
            for (var e : o.getAsJsonArray("loose")) {
                JsonObject j = e.getAsJsonObject();
                Loose l = new Loose(j.get("x").getAsDouble(), j.get("y").getAsDouble());
                if (j.has("stack")) {
                    List<Block> st = Blocks.parseStack(j.get("stack").getAsString());
                    if (st == null || st.isEmpty())
                        continue;
                    l.stack = new Body("loose");
                    l.stack.stmts.addAll(st);
                } else {
                    l.reporter = Blocks.expression(j.get("value").getAsString());
                    if (l.reporter == null)
                        continue;
                }
                loose.add(l);
            }
            Feedback.LOGGER.debug("Block layout restored: {} loose piece(s), zoom {}", loose.size(), zoom);
        } catch (RuntimeException e) {
            Feedback.LOGGER.debug("Block layout ignored: {}", e.toString());
        }
    }

    public boolean layoutDirty() {
        return layoutDirty;
    }

    public void saved() {
        layoutDirty = false;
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

        /** A block's own name (a variable, field, function) shown after {@code prefix}, typed into where it stands. */
        static Seg name(Block owner, String prefix) {
            return new Seg(prefix, owner, -1);
        }

        boolean slot() {
            return owner != null && idx >= 0;
        }

        boolean name() {
            return owner != null && idx < 0;
        }

        @Nullable
        Block input() {
            return owner == null || idx < 0 ? null : owner.in.get(idx);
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
            String label = Blocks.argLabel(fn, i - from);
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
                s.add(Seg.name(b, "."));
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
                    s.add(Seg.name(b, ""));
                    args(s, b.name, b, 0);
                }
            }
            case METHOD -> {
                s.add(Seg.slot(b, 0));
                s.add(Seg.name(b, "."));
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
                s.add(Seg.word("const"));
                s.add(Seg.name(b, ""));
                s.add(Seg.word("="));
                s.add(Seg.slot(b, 0));
            }
            case GLOBAL -> {
                s.add(Seg.word("global"));
                s.add(Seg.name(b, ""));
            }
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
                s.add(Seg.word("for"));
                s.add(Seg.name(b, ""));
                s.add(Seg.word("from"));
                s.add(Seg.slot(b, 0));
                s.add(Seg.word("to"));
                s.add(Seg.slot(b, 1));
                if (b.in.get(2) != null) {
                    s.add(Seg.word("step"));
                    s.add(Seg.slot(b, 2));
                }
            }
            case EACH -> {
                s.add(Seg.word("for each"));
                s.add(Seg.name(b, ""));
                s.add(Seg.word("in"));
                s.add(Seg.slot(b, 0));
            }
            case FUNCTION -> {
                s.add(Seg.word(b.exported ? "global function" : "function"));
                s.add(Seg.name(b, ""));
            }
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
            } else if (s.name()) {
                w += nameW(s);
                h = Math.max(h, 10);
            } else
                w += wordW(s.word());
        }
        return new int[] { w, Math.max(min, h + 2 * pad) };
    }

    private int nameW(Seg s) {
        return editing(s.owner(), s.idx()) ? wordW(s.word() + typed) + 10 : wordW(s.word() + s.owner().name) + 8;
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
            } else if (s.name()) {
                int w = nameW(s), top = y + (h - 10) / 2;
                if (record)
                    names.add(new NameBox(s.owner(), cx, top, w, 10));
                if (editing(s.owner(), -1)) {
                    shape(g, Shape.REPORTER, cx, top, w, 10, FIELD);
                    outline(g, cx, top, w, 10, skin.accent());
                    text(g, s.word() + typed, cx + 4, top, 10, FIELD_TEXT);
                    caretAt(g, cx + 4 + wordW(s.word() + typed.substring(0, Math.min(caret, typed.length()))), top + 1, top + 9);
                    dropAt(cx, top + 10);
                } else {
                    shape(g, Shape.REPORTER, cx, top, w, 10, 0x40FFFFFF);
                    text(g, s.word() + s.owner().name, cx + 4, top, 10, 0xFFFFFFFF);
                }
                cx += w;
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
            caretAt(g, x + 5 + wordW(typed.substring(0, Math.min(caret, typed.length()))), y + 1, y + size[1] - 1);
            dropAt(x, y + size[1]);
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
        stmts.clear();
        slots.clear();
        inserts.clear();
        names.clear();
        record = true;
        g.enableScissor(left(), vy, vx + vw, vy + vh);
        g.pose().pushPose();
        g.pose().translate(left() + 8 + panX, vy + 8 + panY, 0);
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
        if (dropShown && editOwner != null)
            paintDropdown(g);
        dropShown = false;
        g.pose().popPose();
        g.disableScissor();
        if (!readOnly)
            paintPalette(g, mx, my);
        if (heldStack != null || heldReporter != null) {
            // what is held shows over the palette too, which turns red to say a drop there deletes
            g.enableScissor(vx, vy, vx + vw, vy + vh);
            g.pose().pushPose();
            g.pose().translate(left() + 8 + panX, vy + 8 + panY, 0);
            g.pose().scale((float) zoom, (float) zoom, 1f);
            paintHeld(g);
            g.pose().popPose();
            g.disableScissor();
            paintTrash(g);
        }
        boolean refused = net.minecraft.Util.getMillis() < refusedUntil;
        Component hint = Component.translatable(refused ? "gui.feedback.feedtape.blocks_refused" : readOnly ? "gui.feedback.feedtape.blocks_view" : "gui.feedback.feedtape.blocks_hint");
        g.drawString(font, font.plainSubstrByWidth(hint.getString(), vw - 12), vx + 6, vy + vh - 11, refused ? 0xFFFF6B6B : comment, false);
    }

    /** The left edge of the canvas: the palette takes the strip before it. */
    private int left() {
        return vx + (readOnly ? 0 : PALETTE_W);
    }

    private double canvasX(double sx) {
        return (sx - left() - 8 - panX) / zoom;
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
        if (readOnly)
            return;
        boolean over = mouseX < vx + PALETTE_W;
        g.fill(vx, vy, vx + PALETTE_W, vy + vh, over ? 0xA0B03030 : 0x60602020);
        int y = vy + vh / 2 - 10;
        for (var line : font.split(Component.translatable("gui.feedback.feedtape.blocks_delete"), PALETTE_W - 12)) {
            g.drawString(font, line, vx + 6, y, 0xFFFFFFFF, false);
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
        layoutDirty = true;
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
        boolean trash = !readOnly && mouseX < vx + PALETTE_W;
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
        Block b = idx < 0 ? null : owner.in.get(idx);
        editOwner = owner;
        editIdx = idx;
        typed = idx < 0 ? owner.name : b == null ? "" : b.name;
        caret = typed.length();
        selected = null;
        sizes.clear();
        refreshOptions();
        Feedback.LOGGER.debug("Block edit {}{} = '{}'", describe(owner), idx < 0 ? " name" : "[" + idx + "]", typed);
    }

    private boolean validName(Block owner, String name) {
        String id = "[A-Za-z_][A-Za-z0-9_]*";
        return switch (owner.kind) {
            case FIELD, METHOD, FOR, CONST -> name.matches(id);
            case CALL -> name.matches(id + "(\\." + id + ")*");
            case EACH -> name.matches(id + "(, ?" + id + ")?");
            case GLOBAL -> name.matches(id + "(, ?" + id + ")*");
            case FUNCTION -> name.matches(id + "(\\." + id + ")*\\((" + id + "(, ?" + id + ")*)?\\)");
            default -> false;
        };
    }

    private void refuse(String why) {
        refusedUntil = net.minecraft.Util.getMillis() + 3000;
        Feedback.LOGGER.debug("Block edit refused: {}", why);
    }

    private void endEdit(boolean apply) {
        Block owner = editOwner;
        if (owner == null)
            return;
        if (apply && editIdx < 0) {
            String name = typed.strip();
            if (!name.equals(owner.name)) {
                String old = owner.name;
                Snap was = snap();
                owner.name = name;
                // a name that breaks the program is not taken: the whole program must still read
                if (!validName(owner, name) || blocks != null && Blocks.parse(blocks.print()) == null) {
                    owner.name = old;
                    refuse("'" + name + "' is not a name here");
                    return;
                }
                keep(was);
                Feedback.LOGGER.debug("Block rename {}: {} -> {}", describe(owner), old, name);
            }
        } else if (apply) {
            String text = typed.strip();
            Block now = owner.in.get(editIdx);
            Block next = null;
            if (!text.isEmpty()) {
                next = Blocks.expression(text);
                if (next == null) {
                    refuse("'" + text + "' does not parse as a value");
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
        options = List.of();
        commit();
    }

    // --- suggestions under a box being typed into ---------------------------------------------------

    private static final List<String> METHODS = List.of("on", "off", "set", "level", "pulse", "write", "print", "clear", "engaged", "present");

    /** Names a program already uses: what is assigned, declared or looped over, the functions it defines, and the link names it opens. */
    private void scope(java.util.Set<String> vars, java.util.Set<String> funcs, java.util.Set<String> links) {
        if (blocks != null)
            scan(blocks.program, vars, funcs, links);
        for (Loose l : loose) {
            if (l.stack != null)
                scan(l.stack, vars, funcs, links);
            if (l.reporter != null)
                scanValue(l.reporter, links);
        }
    }

    private void scan(Body body, java.util.Set<String> vars, java.util.Set<String> funcs, java.util.Set<String> links) {
        for (Block b : body.stmts) {
            switch (b.kind) {
                case SET -> {
                    if (b.in.get(0) != null && b.in.get(0).kind == Kind.NAME)
                        vars.add(b.in.get(0).name);
                }
                case CONST, FOR -> vars.add(b.name);
                case EACH, GLOBAL -> {
                    for (String n : b.name.split(",\\s*"))
                        vars.add(n);
                }
                case FUNCTION -> {
                    int paren = b.name.indexOf('(');
                    funcs.add(paren < 0 ? b.name : b.name.substring(0, paren));
                    if (paren >= 0)
                        for (String n : b.name.substring(paren + 1, b.name.length() - 1).split(",\\s*"))
                            if (!n.isEmpty())
                                vars.add(n);
                }
                default -> {
                }
            }
            for (Block in : b.in)
                scanValue(in, links);
            for (Body inner : b.bodies)
                scan(inner, vars, funcs, links);
        }
    }

    private void scanValue(@Nullable Block b, java.util.Set<String> links) {
        if (b == null)
            return;
        if (b.kind == Kind.CALL && b.name.equals("link") && b.in.size() > 0 && b.in.get(0) != null && b.in.get(0).kind == Kind.STR)
            links.add(b.in.get(0).name);
        for (Block in : b.in)
            scanValue(in, links);
    }

    private boolean linkContext() {
        return editOwner != null && editIdx == 0 && editOwner.kind == Kind.CALL && editOwner.name.equals("link");
    }

    /** What the box being typed into could say: link names for a link, channels for a field, device calls for a method, else names in scope. */
    private List<String> candidates() {
        java.util.Set<String> vars = new java.util.TreeSet<>(), funcs = new java.util.TreeSet<>(), links = new java.util.TreeSet<>();
        scope(vars, funcs, links);
        List<String> out = new ArrayList<>();
        if (linkContext()) {
            out.addAll(links);
            return out;
        }
        if (editIdx < 0) {
            switch (editOwner.kind) {
                case FIELD -> {
                    for (Quantity q : Quantity.values())
                        out.add(q.getSerializedName());
                    out.add("engaged");
                }
                case METHOD -> out.addAll(METHODS);
                case CALL -> {
                    out.addAll(Lib.names());
                    out.addAll(funcs);
                }
                case FOR, EACH, CONST, GLOBAL -> out.addAll(vars);
                default -> {
                }
            }
            return out;
        }
        out.addAll(vars);
        out.addAll(List.of("true", "false", "none"));
        out.addAll(Lib.names());
        out.addAll(funcs);
        return out;
    }

    private int prefixStart() {
        int start = Math.min(caret, typed.length());
        while (start > 0 && (Character.isLetterOrDigit(typed.charAt(start - 1)) || typed.charAt(start - 1) == '_'))
            start--;
        return start;
    }

    private void refreshOptions() {
        pick = -1;
        if (editOwner == null) {
            options = List.of();
            return;
        }
        String pre = linkContext() ? typed : typed.substring(prefixStart(), Math.min(caret, typed.length()));
        List<String> out = new ArrayList<>();
        for (String w : candidates())
            if (w.startsWith(pre) && !w.equals(pre) && !out.contains(w))
                out.add(w);
        options = out.size() > DROP_ROWS ? out.subList(0, DROP_ROWS) : out;
    }

    private void accept(String word) {
        if (linkContext()) {
            typed = word;
            caret = word.length();
        } else {
            int start = prefixStart();
            typed = typed.substring(0, start) + word + typed.substring(Math.min(caret, typed.length()));
            caret = start + word.length();
        }
        sizes.clear();
        refreshOptions();
        Feedback.LOGGER.debug("Block suggestion taken: {}", word);
    }

    private void caretAt(GuiGraphics g, int x, int y0, int y1) {
        if ((net.minecraft.Util.getMillis() / 400) % 2 == 0)
            g.fill(x, y0, x + 1, y1, FIELD_TEXT);
    }

    /** Remembers where the box being typed into ended, so the suggestions can hang under it once everything else is drawn. */
    private void dropAt(int x, int y) {
        dropX = x;
        dropY = y;
        dropShown = true;
    }

    private void paintDropdown(GuiGraphics g) {
        if (options.isEmpty())
            return;
        int w = 40;
        for (String o : options)
            w = Math.max(w, wordW(o) + 8);
        dropW = w;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(dropX, dropY, dropX + w, dropY + options.size() * DROP_H + 2, 0xFF10151A);
        for (int i = 0; i < options.size(); i++) {
            int y = dropY + 1 + i * DROP_H;
            if (i == pick)
                g.fill(dropX + 1, y, dropX + w - 1, y + DROP_H, skin.accent() & 0xFFFFFF | 0x80000000);
            text(g, options.get(i), dropX + 4, y, DROP_H, 0xFFE6EDF3);
        }
        g.pose().popPose();
    }

    /** The suggestion under canvas point ({@code cx}, {@code cy}), or -1. */
    private int optionAt(double cx, double cy) {
        if (editOwner == null || options.isEmpty() || cx < dropX || cx >= dropX + dropW || cy < dropY + 1)
            return -1;
        int row = (int) ((cy - dropY - 1) / DROP_H);
        return row < options.size() ? row : -1;
    }

    // --- the palette ------------------------------------------------------------------------------

    /** One palette row: what it says and what a drag out of it makes: a stack of statements, or one reporter. */
    private record Entry(String label, @Nullable Supplier<List<Block>> stack, @Nullable Supplier<Block> value) {
        Block sample() {
            return stack != null ? stack.get().get(0) : value.get();
        }
    }

    private record Category(String id, int colour, List<Entry> entries) {
    }

    private static Entry st(String label, Supplier<Block> make) {
        return new Entry(label, () -> List.of(make.get()), null);
    }

    private static Entry rep(String label, Supplier<Block> make) {
        return new Entry(label, null, make);
    }

    private static Block block(Kind k, String name, int ins, String... bodies) {
        Block b = new Block(k, name);
        for (int i = 0; i < ins; i++)
            b.in.add(null);
        for (String label : bodies)
            b.bodies.add(new Body(label));
        return b;
    }

    private static Block with(Block b, int idx, Block in) {
        b.in.set(idx, in);
        return b;
    }

    private static Block doing(Block call) {
        Block d = new Block(Kind.DO);
        d.in.add(call);
        return d;
    }

    private static Block var(String name) {
        return new Block(Kind.NAME, name);
    }

    private static Block method(String name, int args) {
        Block m = block(Kind.METHOD, name, 1 + args);
        m.in.set(0, var("d"));
        return m;
    }

    private static Entry library(String name) {
        int n = Lib.minArgs(name);
        StringBuilder label = new StringBuilder(name).append('(');
        for (int i = 0; i < n; i++) {
            String a = Blocks.argLabel(name, i);
            label.append(i > 0 ? ", " : "").append(a.startsWith("arg ") ? "..." : a);
        }
        label.append(')');
        Supplier<Block> make = () -> block(Kind.CALL, name, n);
        return Lib.statement(name) ? st(label.toString(), () -> doing(make.get())) : rep(label.toString(), make);
    }

    private static final List<Category> PALETTE = palette();

    private static List<Category> palette() {
        List<Category> out = new ArrayList<>();
        out.add(new Category("control", CONTROL, List.of(
                st("if", () -> block(Kind.IF, "", 1, "then")),
                st("if else", () -> {
                    Block b = block(Kind.IF, "", 1, "then", "else");
                    b.hasElse = true;
                    return b;
                }),
                st("while", () -> block(Kind.WHILE, "", 1, "do")),
                st("when", () -> block(Kind.WHEN, "", 1, "do")),
                st("for", () -> {
                    Block b = block(Kind.FOR, "i", 3, "do");
                    b.in.set(0, new Block(Kind.NUM, "1"));
                    b.in.set(1, new Block(Kind.NUM, "10"));
                    return b;
                }),
                st("for each", () -> block(Kind.EACH, "item", 1, "do")),
                st("match", () -> {
                    Block b = block(Kind.MATCH, "", 1, "case", "else");
                    b.in.add(new Block(Kind.RAW, "1"));
                    b.hasElse = true;
                    return b;
                }),
                st("break", () -> block(Kind.BREAK, "", 0)),
                st("continue", () -> block(Kind.CONTINUE, "", 0)))));
        out.add(new Category("variables", VARIABLE, List.of(
                st("set", () -> block(Kind.SET, "=", 2)),
                st("change (+=)", () -> block(Kind.SET, "+=", 2)),
                st("const", () -> block(Kind.CONST, "LIMIT", 1)),
                st("global", () -> block(Kind.GLOBAL, "x", 0)),
                rep("variable", () -> var("x")))));
        out.add(new Category("functions", FUNCTION, List.of(
                st("function", () -> block(Kind.FUNCTION, "f()", 0, "body")),
                st("return", () -> block(Kind.RETURN, "", 1)),
                st("do", () -> block(Kind.DO, "", 1)),
                st("do call", () -> doing(block(Kind.CALL, "f", 0))),
                rep("call", () -> block(Kind.CALL, "f", 0)))));
        List<Entry> devices = new ArrayList<>();
        devices.add(rep("link(name)", () -> with(block(Kind.CALL, "link", 1), 0, new Block(Kind.STR, "\"name\""))));
        devices.add(rep("d.reading", () -> {
            Block f = block(Kind.FIELD, "temperature", 1);
            f.in.set(0, var("d"));
            return f;
        }));
        for (String m : List.of("on", "off", "clear"))
            devices.add(st("d." + m + "()", () -> doing(method(m, 0))));
        devices.add(st("d.set(x)", () -> doing(method("set", 1))));
        devices.add(st("d.level(a, b)", () -> doing(method("level", 2))));
        devices.add(st("d.pulse(a, b)", () -> doing(method("pulse", 2))));
        devices.add(st("d.write(a, b)", () -> doing(method("write", 2))));
        devices.add(st("d.print(x)", () -> doing(method("print", 1))));
        devices.add(rep("d.engaged()", () -> method("engaged", 0)));
        devices.add(rep("d.present()", () -> method("present", 0)));
        out.add(new Category("devices", DEVICE, devices));
        List<Entry> ops = new ArrayList<>();
        for (String op : List.of("+", "-", "*", "/", "//", "%", "^", ".."))
            ops.add(rep("a " + op + " b", () -> block(Kind.BINARY, op, 2)));
        for (String op : List.of("<", ">", "<=", ">=", "==", "!="))
            ops.add(rep("a " + op + " b", () -> block(Kind.BINARY, op, 2)));
        for (String op : List.of("and", "or", "??"))
            ops.add(rep("a " + op + " b", () -> block(Kind.LOGIC, op, 2)));
        ops.add(rep("not a", () -> block(Kind.UNARY, "not", 1)));
        ops.add(rep("-a", () -> block(Kind.UNARY, "-", 1)));
        ops.add(rep("if a then b else c", () -> block(Kind.IFEXPR, "", 3)));
        out.add(new Category("operators", OPERATOR, ops));
        out.add(new Category("values", VALUE, List.of(
                rep("number", () -> new Block(Kind.NUM, "0")),
                rep("text", () -> new Block(Kind.STR, "\"\"")),
                rep("true", () -> new Block(Kind.BOOL, "true")),
                rep("false", () -> new Block(Kind.BOOL, "false")),
                rep("none", () -> new Block(Kind.NONE, "none")),
                rep("table {}", () -> new Block(Kind.RAW, "{}")),
                rep("a[key]", () -> block(Kind.INDEX, "", 2)))));
        List<Entry> lib = new ArrayList<>();
        for (String name : Lib.names())
            lib.add(library(name));
        out.add(new Category("library", LIBRARY, lib));
        return out;
    }

    private int listTop() {
        return vy + CHIP + 16;
    }

    private void paintPalette(GuiGraphics g, int mx, int my) {
        g.fill(vx, vy, vx + PALETTE_W, vy + vh, TerminalLook.shade(background, 1.6f));
        g.fill(vx + PALETTE_W - 1, vy, vx + PALETTE_W, vy + vh, darker(comment));
        for (int i = 0; i < PALETTE.size(); i++) {
            int x = vx + i * CHIP;
            g.fill(x + 1, vy + 1, x + CHIP - 1, vy + CHIP - 1, PALETTE.get(i).colour());
            if (i == palTab)
                outline(g, x + 1, vy + 1, CHIP - 2, CHIP - 2, 0xFFFFFFFF);
            else
                g.fill(x + 1, vy + 1, x + CHIP - 1, vy + CHIP - 1, 0x50000000);
        }
        Category cat = PALETTE.get(palTab);
        g.drawString(font, Component.translatable("gui.feedback.feedtape.blocks_cat." + cat.id()), vx + 4, vy + CHIP + 4, shown, false);
        g.enableScissor(vx, listTop(), vx + PALETTE_W - 1, vy + vh);
        int y = listTop() - palScroll;
        for (Entry e : cat.entries()) {
            Block sample = e.sample();
            Shape sh = e.stack() != null ? Shape.STATEMENT : sample.shape();
            int c = colour(sample);
            block(g, sh, vx + 4, y, PALETTE_W - 10, ENTRY_H - 3, c);
            g.drawString(font, font.plainSubstrByWidth(e.label(), PALETTE_W - 22), vx + 9, y + 2, 0xFFFFFFFF, false);
            y += ENTRY_H;
        }
        g.disableScissor();
    }

    private int paletteMax() {
        return Math.max(0, PALETTE.get(palTab).entries().size() * ENTRY_H - (vy + vh - listTop()) + 4);
    }

    @Nullable
    private Entry entryAt(double mx, double my) {
        if (my < listTop())
            return null;
        int i = (int) ((my - listTop() + palScroll) / ENTRY_H);
        List<Entry> list = PALETTE.get(palTab).entries();
        return i >= 0 && i < list.size() ? list.get(i) : null;
    }

    // --- input ----------------------------------------------------------------------------------

    private boolean inside(double mx, double my) {
        return mx >= vx && my >= vy && mx < vx + vw && my < vy + vh;
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (!inside(mx, my))
            return false;
        mouseX = mx;
        mouseY = my;
        // a suggestion under the box being typed into is taken before the click ends the typing
        if (editOwner != null && button == 0) {
            int row = optionAt(canvasX(mx), canvasY(my));
            if (row >= 0) {
                accept(options.get(row));
                return true;
            }
        }
        if (editOwner != null)
            endEdit(true);
        pressX = mx;
        pressY = my;
        press = Press.PAN;
        pressSlot = null;
        pressStmt = null;
        pressName = null;
        pressEntry = null;
        if (!readOnly && mx < vx + PALETTE_W) {
            if (button == 0 && my < vy + CHIP) {
                palTab = Mth.clamp((int) ((mx - vx) / CHIP), 0, PALETTE.size() - 1);
                palScroll = 0;
                press = Press.NONE;
            } else if (button == 0 && (pressEntry = entryAt(mx, my)) != null)
                press = Press.PALETTE;
            else
                press = Press.NONE;
            return true;
        }
        if (button != 0 || blocks == null)
            return true;
        double cx = canvasX(mx), cy = canvasY(my);
        for (SlotBox s : slots)
            if (cx >= s.x() && cx < s.x() + s.w() && cy >= s.y() && cy < s.y() + s.h() && (pressSlot == null || s.w() * s.h() < pressSlot.w() * pressSlot.h()))
                pressSlot = s;
        for (NameBox n : names)
            if (cx >= n.x() && cx < n.x() + n.w() && cy >= n.y() && cy < n.y() + n.h())
                pressName = n;
        if (pressSlot != null || pressName != null) {
            press = Press.SLOT;
            // a name inside a nested reporter is the smaller thing under the pointer: the click is the name's, a drag is the reporter's
            if (pressName != null && pressSlot != null && pressSlot.w() * pressSlot.h() < pressName.w() * pressName.h())
                pressName = null;
            if (pressSlot == null)
                press = Press.STMT;
        }
        if (press == Press.SLOT && pressSlot != null)
            return true;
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
        if (press == Press.PALETTE && pressEntry != null && Math.hypot(mx - pressX, my - pressY) >= DRAG_AT) {
            // a copy of the template comes out of the palette, held by its corner
            before = snap();
            if (pressEntry.stack() != null)
                heldStack = new ArrayList<>(pressEntry.stack().get());
            else
                heldReporter = pressEntry.value().get();
            grabX = 8;
            grabY = 6;
            Feedback.LOGGER.debug("Block palette: took '{}'", pressEntry.label());
            press = Press.NONE;
            pressEntry = null;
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
        if (was == Press.PAN && Math.hypot(mx - pressX, my - pressY) > 0) {
            layoutDirty = true;
        }
        if (was == Press.SLOT && pressName != null && !readOnly)
            startEdit(pressName.owner(), -1);
        else if (was == Press.STMT && pressName != null && !readOnly)
            startEdit(pressName.owner(), -1);
        else if (was == Press.SLOT && pressSlot != null) {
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
        pressName = null;
        pressEntry = null;
        return was != Press.NONE;
    }

    public boolean mouseScrolled(double mx, double my, double wheel) {
        if (!inside(mx, my))
            return false;
        if (!readOnly && mx < vx + PALETTE_W) {
            palScroll = Mth.clamp(palScroll - (int) (wheel * 20), 0, paletteMax());
            return true;
        }
        if (Screen.hasControlDown()) {
            layoutDirty = true;
            double old = zoom;
            zoom = Mth.clamp(zoom * Math.pow(1.15, wheel), MIN_ZOOM, MAX_ZOOM);
            // zoom about the pointer
            double px = mx - left() - 8, py = my - vy - 8;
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
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                    if (pick >= 0 && pick < options.size())
                        accept(options.get(pick));
                    endEdit(true);
                }
                case GLFW.GLFW_KEY_ESCAPE -> endEdit(false);
                case GLFW.GLFW_KEY_TAB -> {
                    if (!options.isEmpty())
                        accept(options.get(Math.max(pick, 0)));
                }
                case GLFW.GLFW_KEY_DOWN -> pick = Math.min(options.size() - 1, pick + 1);
                case GLFW.GLFW_KEY_UP -> pick = Math.max(-1, pick - 1);
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (caret > 0) {
                        typed = typed.substring(0, caret - 1) + typed.substring(caret);
                        caret--;
                    }
                    refreshOptions();
                }
                case GLFW.GLFW_KEY_DELETE -> {
                    if (caret < typed.length())
                        typed = typed.substring(0, caret) + typed.substring(caret + 1);
                    refreshOptions();
                }
                case GLFW.GLFW_KEY_LEFT -> {
                    caret = Math.max(0, caret - 1);
                    refreshOptions();
                }
                case GLFW.GLFW_KEY_RIGHT -> {
                    caret = Math.min(typed.length(), caret + 1);
                    refreshOptions();
                }
                case GLFW.GLFW_KEY_HOME -> {
                    caret = 0;
                    refreshOptions();
                }
                case GLFW.GLFW_KEY_END -> {
                    caret = typed.length();
                    refreshOptions();
                }
                default -> {
                    if (Screen.isPaste(key)) {
                        String clip = Minecraft.getInstance().keyboardHandler.getClipboard().replace("\n", " ");
                        typed = typed.substring(0, caret) + clip + typed.substring(caret);
                        caret += clip.length();
                        refreshOptions();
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
        Loose l = new Loose(canvasX(left()) + 20, canvasY(vy) + 20);
        l.reporter = r;
        edited(() -> loose.add(l));
    }

    public boolean charTyped(char c) {
        if (editOwner == null || c < 32 || c == 127)
            return false;
        typed = typed.substring(0, caret) + c + typed.substring(caret);
        caret++;
        sizes.clear();
        refreshOptions();
        return true;
    }
}

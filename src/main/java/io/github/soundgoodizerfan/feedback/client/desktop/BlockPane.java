// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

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
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The block view of a Feedtape program: the same text drawn as stacks of blocks (statements stack, control blocks wrap their bodies, values
 * nest in the inputs of the block that reads them), never its own source. The text is parsed into {@link Blocks} whenever it changes and
 * laid out top to bottom in one pass; drawing is pure pixel fills and text in screen coordinates inside the rectangle {@link #viewport}
 * gives it. This stage is read only: drag pans, the wheel scrolls, Ctrl+wheel zooms, Home frames the program.
 */
public final class BlockPane {

    private static final int RH = 12, SH = 18, PAD = 4, GAP = 3, BAR = 8, FOOT = 6, SLOT_EMPTY = 12, LINE = 9, MIN_MOUTH = 8, HAT_W = 64;
    private static final double MIN_ZOOM = 0.5, MAX_ZOOM = 2;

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

    public BlockPane(GuiSkin skin) {
        this.skin = skin;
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
    public void load(String program) {
        if (program.equals(source))
            return;
        source = program;
        blocks = Blocks.parse(program);
        sizes.clear();
        framed = false;
    }

    // --- what a block says ----------------------------------------------------------------------

    /** A segment of a block's face: a word, or an input (a nested block, or null for an empty one). */
    private record Seg(@Nullable String word, @Nullable Block input, boolean slot) {
        static Seg word(String w) {
            return new Seg(w, null, false);
        }

        static Seg slot(@Nullable Block b) {
            return new Seg(null, b, true);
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
            out.add(Seg.slot(b.in.get(i)));
        }
    }

    /** The face of a block's header line. */
    private List<Seg> face(Block b) {
        List<Seg> s = new ArrayList<>();
        switch (b.kind) {
            case NUM, STR, NAME, BOOL, NONE, RAW -> s.add(Seg.word(shorten(b.name)));
            case FIELD -> {
                s.add(Seg.slot(b.in.get(0)));
                s.add(Seg.word("." + b.name));
            }
            case INDEX -> {
                s.add(Seg.slot(b.in.get(0)));
                s.add(Seg.word("["));
                s.add(Seg.slot(b.in.get(1)));
                s.add(Seg.word("]"));
            }
            case CALL -> {
                if (b.name.isEmpty()) {
                    s.add(Seg.word("call"));
                    s.add(Seg.slot(b.in.get(0)));
                    args(s, "", b, 1);
                } else {
                    s.add(Seg.word(b.name));
                    args(s, b.name, b, 0);
                }
            }
            case METHOD -> {
                s.add(Seg.slot(b.in.get(0)));
                s.add(Seg.word("." + b.name));
                args(s, "." + b.name, b, 1);
            }
            case BINARY, LOGIC -> {
                s.add(Seg.slot(b.in.get(0)));
                s.add(Seg.word(b.name));
                s.add(Seg.slot(b.in.get(1)));
            }
            case UNARY -> {
                s.add(Seg.word(b.name));
                s.add(Seg.slot(b.in.get(0)));
            }
            case IFEXPR -> {
                s.add(Seg.word("if"));
                s.add(Seg.slot(b.in.get(0)));
                s.add(Seg.word("then"));
                s.add(Seg.slot(b.in.get(1)));
                s.add(Seg.word("else"));
                s.add(Seg.slot(b.in.get(2)));
            }
            case SET -> {
                s.add(Seg.word("set"));
                s.add(Seg.slot(b.in.get(0)));
                s.add(Seg.word(b.name));
                s.add(Seg.slot(b.in.get(1)));
            }
            case CONST -> {
                s.add(Seg.word("const " + b.name + " ="));
                s.add(Seg.slot(b.in.get(0)));
            }
            case GLOBAL -> s.add(Seg.word("global " + b.name));
            case DO -> {
                Block e = b.in.get(0);
                if (e != null && (e.kind == Kind.CALL || e.kind == Kind.METHOD))
                    s.addAll(face(e));
                else {
                    s.add(Seg.word("do"));
                    s.add(Seg.slot(e));
                }
            }
            case IF -> {
                s.add(Seg.word("if"));
                s.add(Seg.slot(b.in.get(0)));
                s.add(Seg.word("then"));
            }
            case WHILE -> {
                s.add(Seg.word("while"));
                s.add(Seg.slot(b.in.get(0)));
            }
            case WHEN -> {
                s.add(Seg.word("when"));
                s.add(Seg.slot(b.in.get(0)));
            }
            case FOR -> {
                s.add(Seg.word("for " + b.name + " from"));
                s.add(Seg.slot(b.in.get(0)));
                s.add(Seg.word("to"));
                s.add(Seg.slot(b.in.get(1)));
                if (b.in.get(2) != null) {
                    s.add(Seg.word("step"));
                    s.add(Seg.slot(b.in.get(2)));
                }
            }
            case EACH -> {
                s.add(Seg.word("for each " + b.name + " in"));
                s.add(Seg.slot(b.in.get(0)));
            }
            case FUNCTION -> s.add(Seg.word((b.exported ? "global function " : "function ") + b.name));
            case MATCH -> {
                s.add(Seg.word("match"));
                s.add(Seg.slot(b.in.get(0)));
            }
            case RETURN -> {
                s.add(Seg.word("return"));
                if (b.in.get(0) != null)
                    s.add(Seg.slot(b.in.get(0)));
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
            s.add(Seg.slot(b.in.get(i)));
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

    /** Width and height of a row of segments, padded for a block of height at least {@code min} with {@code pad} each side. */
    private int[] row(List<Seg> segs, int min, int pad) {
        int w = PAD * 2, h = 0;
        boolean first = true;
        for (Seg s : segs) {
            if (!first)
                w += GAP;
            first = false;
            if (s.slot()) {
                int[] c = slotSize(s.input());
                w += c[0];
                h = Math.max(h, c[1]);
            } else
                w += wordW(s.word());
        }
        return new int[] { w, Math.max(min, h + 2 * pad) };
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

    /** Paints a row of segments left to right inside a block at ({@code x}, {@code y}) of height {@code h}. */
    private void paintRow(GuiGraphics g, List<Seg> segs, int x, int y, int h) {
        int cx = x + PAD;
        boolean first = true;
        for (Seg s : segs) {
            if (!first)
                cx += GAP;
            first = false;
            if (s.slot()) {
                int[] c = slotSize(s.input());
                paintSlot(g, s.input(), cx, y + (h - c[1]) / 2, c);
                cx += c[0];
            } else {
                text(g, s.word(), cx, y, h, 0xFFFFFFFF);
                cx += wordW(s.word());
            }
        }
    }

    private void paintSlot(GuiGraphics g, @Nullable Block b, int x, int y, int[] size) {
        if (b == null) {
            shape(g, Shape.REPORTER, x, y, size[0], size[1], 0x60000000);
            return;
        }
        if (literal(b)) {
            shape(g, Shape.REPORTER, x, y, size[0], size[1], FIELD);
            text(g, shorten(b.name), x + 4, y, size[1], FIELD_TEXT);
            return;
        }
        Shape sh = b.shape();
        block(g, sh, x, y, size[0], size[1], colour(b));
        paintRow(g, face(b), x + (sh == Shape.BOOLEAN ? 3 : 0), y, size[1]);
    }

    private int paintBody(GuiGraphics g, Body body, int x, int y) {
        for (Block b : body.stmts)
            y += paintStatement(g, b, x, y);
        String[] tail = body.tail.isEmpty() ? new String[0] : body.tail.split("\n", -1);
        for (int i = 0; i < tail.length - 1; i++, y += LINE)
            text(g, tail[i], x + 2, y, LINE, comment);
        return y;
    }

    /** Paints one statement at ({@code x}, {@code y}) and returns its height. */
    private int paintStatement(GuiGraphics g, Block b, int x, int y) {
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
        int w = size[0];
        if (sh != Shape.C) {
            block(g, sh, x, y, w, headH, colour);
            // the notch every stacked block has
            g.fill(x + 8, y, x + 14, y + 1, darker(colour));
            paintRow(g, face(b), x, y, headH);
            if (!b.note.isEmpty())
                text(g, b.note, x + w + 6, y, headH, comment);
            return y + headH - top;
        }
        int h = size[1] - (y - top);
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
        return y + h - top;
    }

    public void render(GuiGraphics g, int mx, int my) {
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
        g.enableScissor(vx, vy, vx + vw, vy + vh);
        g.pose().pushPose();
        g.pose().translate(vx + 8 + panX, vy + 8 + panY, 0);
        g.pose().scale((float) zoom, (float) zoom, 1f);
        // the program's hat, then its stack
        block(g, Shape.STATEMENT, 0, 0, HAT_W, 14, GREY);
        text(g, Component.translatable("gui.feedback.feedtape.blocks_program").getString(), PAD, 0, 14, 0xFFFFFFFF);
        paintBody(g, blocks.program, 0, 14);
        g.pose().popPose();
        g.disableScissor();
        g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.feedback.feedtape.blocks_view").getString(), vw - 12), vx + 6, vy + vh - 11, comment, false);
    }

    // --- input ----------------------------------------------------------------------------------

    public boolean mouseClicked(double mx, double my, int button) {
        if (mx < vx || my < vy || mx >= vx + vw || my >= vy + vh)
            return false;
        dragging = true;
        lastX = mx;
        lastY = my;
        return true;
    }

    public boolean mouseDragged(double mx, double my) {
        if (!dragging)
            return false;
        panX += mx - lastX;
        panY += my - lastY;
        lastX = mx;
        lastY = my;
        return true;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        boolean was = dragging;
        dragging = false;
        return was;
    }

    public boolean mouseScrolled(double mx, double my, double wheel) {
        if (mx < vx || my < vy || mx >= vx + vw || my >= vy + vh)
            return false;
        if (net.minecraft.client.gui.screens.Screen.hasControlDown()) {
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
        return false;
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_HOME) {
            panX = panY = 0;
            zoom = 1;
            return true;
        }
        return false;
    }

    public boolean charTyped(char c) {
        return false;
    }
}

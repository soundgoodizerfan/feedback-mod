// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.TerminalLook;
import io.github.soundgoodizerfan.feedback.control.feedtape.Lib;
import io.github.soundgoodizerfan.feedback.control.feedtape.NodeGraph;
import io.github.soundgoodizerfan.feedback.control.feedtape.NodeGraph.Body;
import io.github.soundgoodizerfan.feedback.control.feedtape.NodeGraph.Node;
import io.github.soundgoodizerfan.feedback.control.feedtape.NodeGraph.Slot;
import io.github.soundgoodizerfan.feedback.control.feedtape.NodeGraph.Type;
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
 * The node view of a Feedtape program (spec §8): a canvas of linked cards over the same text, never its own source. Order wires
 * (white) run from a card to the one after it and into bodies; value wires (coloured by what they carry) run from a card into an
 * input, which is the call written inside another. Every edit changes the {@link NodeGraph} and writes the text back.
 * Draws in screen coordinates inside the rectangle {@link #viewport} gives it.
 */
public final class ProgramNodePane implements NodeGraph.Sizer {

    private static final int HEADER_H = 12, ROW_H = 12, PAD = 4, MIN_W = 80, MAX_W = 200, GRID_STEP = 32, MIN_GRID = 12;
    private static final int DRAG_THRESHOLD = 4, MAX_HISTORY = 64, PALETTE_W = 130, PALETTE_ROWS = 12, ROW = 13, PANEL_W = 100;
    private static final double MIN_ZOOM = 0.25, MAX_ZOOM = 3, ZOOM_STEP = 1.15;
    private static final int PIN_BORDER = 0xFF10151A, CUT = 0xFFFF6B6B, ORDER = 0xFFE6EDF3, NUMBER = 0xFF55CC55, BOOL = 0xFFCC5555,
            TEXT_VALUE = 0xFFFF8833, DEVICE = 0xFF55CCFF;

    private static final Set<String> COMPARE = Set.of("<", ">", "<=", ">=", "==", "!=");
    private static final List<List<String>> OP_RINGS = List.of(List.of("+", "-", "*", "/", "//", "%", "^"),
            List.of("<", ">", "<=", ">=", "==", "!="), List.of("and", "or", "??"));

    private enum Drag {
        NONE, PAN, CARDS, WIRE, BOX
    }

    private enum Side {
        VALUE_OUT, INPUT, ORDER_IN, ORDER_OUT
    }

    /** A pin: a card's value output, one of its inputs, its order input, or one of its order outputs ({@code index} -1 is "then"). */
    private record Pin(Node node, Side side, int index) {
    }

    private record Wire(Pin from, Pin to) {
    }

    private record Snapshot(String text, String layout) {
    }

    /** A palette row: what it says, its colour, and the source a pick adds. */
    private record Entry(String label, int colour, String snippet) {
    }

    private final Font font = Minecraft.getInstance().font;
    private final GuiSkin skin;
    private final Consumer<String> onText;
    private final int background, gridMinor, gridMajor, body, border, selected, text, muted, paletteFill, paletteHover;

    private int vx, vy, vw, vh;
    @Nullable
    private NodeGraph graph;
    private String source = "";
    private String layout = "";
    private boolean readOnly, layoutDirty, loaded, framed;
    private double cameraX, cameraY, zoom = 1;

    private final Set<Node> selection = new LinkedHashSet<>();
    private final Deque<Snapshot> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private List<String> clipboard = List.of();

    private Drag drag = Drag.NONE;
    private boolean moved;
    private double pressX, pressY, lastX, lastY, mouseX, mouseY, boxX, boxY;
    @Nullable
    private Pin wire;
    @Nullable
    private Runnable pressAction;

    /** The palette, open at a screen point; {@code from} is the pin a wire was dropped from. */
    private boolean paletteOpen;
    private double paletteX, paletteY;
    @Nullable
    private Pin from;
    private String search = "";
    private int paletteScroll;

    /** The card whose input ({@code editSlot >= 0}) or name ({@code -1}) is being typed. */
    @Nullable
    private Node editing;
    private int editSlot;
    private String typed = "";
    private int typedCaret;

    private Component status = Component.empty();
    private long statusUntil;

    public ProgramNodePane(GuiSkin skin, Consumer<String> onText) {
        this.skin = skin;
        this.onText = onText;
        if (skin == GuiSkin.CONSOLE) {
            background = 0xFF15191E;
            gridMinor = 0xFF1C2228;
            gridMajor = 0xFF28303A;
            body = 0xFF1C232B;
            border = 0xFF39434F;
            selected = 0xFF60A5FA;
            text = 0xFFE6EDF3;
            muted = 0xFFA7B2BD;
            paletteFill = 0xFF202833;
            paletteHover = 0xFF2E3947;
        } else {
            // a themed desktop: the canvas takes the skin's phosphor, the card headers keep their colours so a kind still reads
            background = TerminalLook.shade(skin.ink(), 0.04f);
            gridMinor = TerminalLook.shade(skin.ink(), 0.1f);
            gridMajor = TerminalLook.shade(skin.ink(), 0.2f);
            body = TerminalLook.shade(skin.ink(), 0.08f);
            border = TerminalLook.shade(skin.ink(), 0.45f);
            selected = skin.accent();
            text = skin.ink();
            muted = skin.dim();
            paletteFill = TerminalLook.shade(skin.ink(), 0.12f);
            paletteHover = TerminalLook.shade(skin.ink(), 0.25f);
        }
    }

    // --- state ----------------------------------------------------------------------------------

    public void viewport(int x, int y, int w, int h) {
        vx = x;
        vy = y;
        vw = w;
        vh = h;
    }

    /** Shows {@code program} with its stored layout; a no-op while the text is the one already shown. */
    public void load(String program, String stored, boolean locked) {
        readOnly = locked;
        if (loaded && program.equals(source))
            return;
        loaded = true;
        undo.clear();
        redo.clear();
        show(program, stored);
        layoutDirty = false;
        framed = false;
    }

    private void show(String program, String stored) {
        source = program;
        layout = stored;
        selection.clear();
        editing = null;
        paletteOpen = false;
        drag = Drag.NONE;
        graph = NodeGraph.parse(program);
        if (graph != null)
            graph.restore(stored, this);
    }

    /** The stored form of the card positions, or null before the node view has been opened. */
    @Nullable
    public String layout() {
        return loaded ? layout : null;
    }

    public boolean layoutDirty() {
        return layoutDirty;
    }

    public void saved() {
        layoutDirty = false;
    }

    private Snapshot snapshot() {
        return new Snapshot(source, graph.layout());
    }

    private void keep(Snapshot s) {
        undo.push(s);
        while (undo.size() > MAX_HISTORY)
            undo.removeLast();
        redo.clear();
    }

    /** Writes the cards back as text. An edit that would not read as a program is taken back. */
    private boolean write(Snapshot before) {
        String next = graph.print();
        if (NodeGraph.parse(next) == null) {
            show(before.text(), before.layout());
            say(Component.translatable("gui.feedback.feedtape.nodes_refused"));
            return false;
        }
        source = next;
        layout = graph.layout();
        layoutDirty = true;
        onText.accept(next);
        return true;
    }

    private void edit(Runnable change) {
        if (readOnly || graph == null)
            return;
        Snapshot before = snapshot();
        change.run();
        if (write(before))
            keep(before);
    }

    private void step(Deque<Snapshot> take, Deque<Snapshot> give) {
        if (take.isEmpty() || graph == null)
            return;
        give.push(snapshot());
        Snapshot s = take.pop();
        show(s.text(), s.layout());
        layoutDirty = true;
        onText.accept(s.text());
    }

    private void say(Component message) {
        status = message;
        statusUntil = net.minecraft.Util.getMillis() + 4000;
    }

    // --- cards ----------------------------------------------------------------------------------

    private static String title(Node n) {
        return switch (n.type) {
            case START -> "start";
            case CALL -> n.name.isEmpty() ? "call" : n.name;
            case ASSIGN -> n.name + " " + n.op;
            case CONST -> "const " + n.name;
            case GLOBAL -> "global " + n.name;
            case IF -> "if";
            case WHILE -> "while";
            case WHEN -> "when";
            case FOR, EACH -> "for " + n.name;
            case MATCH -> "match";
            case FUNCTION -> (n.exported ? "global " : "") + "function " + n.name;
            case RETURN -> "return";
            case BREAK -> "break";
            case CONTINUE -> "continue";
            case OP, UNARY -> n.name;
            case VALUE -> "value";
            case CODE -> "code";
        };
    }

    private static int colour(Node n) {
        return switch (n.type) {
            case START -> 0xFF4B5563;
            case CALL -> n.name.contains(".") ? 0xFF2F68B8 : 0xFFB8612F;
            case ASSIGN, CONST, GLOBAL -> 0xFF8F2F6E;
            case IF, WHILE, FOR, EACH, MATCH, BREAK, CONTINUE -> 0xFF7449B8;
            case WHEN -> 0xFF8F7A2F;
            case FUNCTION, RETURN -> 0xFF2F8F8F;
            case OP, UNARY -> 0xFF3E8F5A;
            case VALUE, CODE -> 0xFF4B6B72;
        };
    }

    /** The buttons on a card's last row, for adding inputs and branches. */
    private static List<String> buttons(Node n) {
        return switch (n.type) {
            case IF -> n.hasElse ? List.of("+ else if") : List.of("+ else if", "+ else");
            case CALL -> List.of("+ input", "- input");
            case MATCH -> n.hasElse ? List.of("+ case") : List.of("+ case", "+ else");
            default -> List.of();
        };
    }

    private static int rows(Node n) {
        int values = n.type == Type.VALUE || n.type == Type.CODE ? lines(n).length : n.slots.size();
        return Math.max(values, n.bodies.size()) + (buttons(n).isEmpty() ? 0 : 1);
    }

    private static String[] lines(Node n) {
        return n.name.split("\n", -1);
    }

    private static String slotText(Slot s) {
        return s.wired != null ? "" : s.text.isEmpty() ? "..." : s.text;
    }

    @Override
    public int width(Node n) {
        int w = font.width(title(n)) + 16;
        if (n.type == Type.VALUE || n.type == Type.CODE)
            for (String line : lines(n))
                w = Math.max(w, font.width(line) + 16);
        int bodyW = 0;
        for (Body b : n.bodies)
            bodyW = Math.max(bodyW, font.width(b.label) + 8);
        for (Slot s : n.slots)
            w = Math.max(w, font.width(s.label) + font.width(slotText(s)) + 24 + bodyW);
        int bw = 8;
        for (String b : buttons(n))
            bw += font.width(b) + 8;
        return Mth.clamp(Math.max(Math.max(w, bw), bodyW + 24), MIN_W, MAX_W);
    }

    @Override
    public int height(Node n) {
        return HEADER_H + rows(n) * ROW_H + PAD;
    }

    private static int rowY(int row) {
        return HEADER_H + 2 + row * ROW_H;
    }

    private Set<Node> wiredValues() {
        Set<Node> out = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (Node n : graph.nodes())
            for (Slot s : n.slots)
                if (s.wired != null)
                    out.add(s.wired);
        return out;
    }

    /** Where a pin sits on the canvas. */
    private double[] at(Pin p) {
        Node n = p.node();
        return switch (p.side()) {
            case VALUE_OUT -> new double[] { n.x + width(n), n.y + HEADER_H / 2.0 };
            case INPUT -> new double[] { n.x, n.y + rowY(p.index()) + 4 };
            case ORDER_IN -> new double[] { n.x, n.y + HEADER_H / 2.0 };
            case ORDER_OUT -> p.index() < 0 ? new double[] { n.x + width(n) / 2.0, n.y + height(n) }
                    : new double[] { n.x + width(n), n.y + rowY(p.index()) + 4 };
        };
    }

    /** A card wired in as a value has no order pins; the start card has only its body. */
    private List<Pin> pins(Node n, Set<Node> asValue) {
        List<Pin> out = new ArrayList<>();
        if (n.type.value)
            out.add(new Pin(n, Side.VALUE_OUT, 0));
        if (n.type.statement && !asValue.contains(n)) {
            out.add(new Pin(n, Side.ORDER_IN, 0));
            out.add(new Pin(n, Side.ORDER_OUT, -1));
        }
        for (int i = 0; i < n.bodies.size(); i++)
            out.add(new Pin(n, Side.ORDER_OUT, i));
        for (int i = 0; i < n.slots.size(); i++)
            out.add(new Pin(n, Side.INPUT, i));
        return out;
    }

    private List<Wire> wires() {
        List<Wire> out = new ArrayList<>();
        for (Node n : graph.nodes()) {
            if (n.next != null)
                out.add(new Wire(new Pin(n, Side.ORDER_OUT, -1), new Pin(n.next, Side.ORDER_IN, 0)));
            for (int i = 0; i < n.bodies.size(); i++)
                if (n.bodies.get(i).head != null)
                    out.add(new Wire(new Pin(n, Side.ORDER_OUT, i), new Pin(n.bodies.get(i).head, Side.ORDER_IN, 0)));
            for (int i = 0; i < n.slots.size(); i++)
                if (n.slots.get(i).wired != null)
                    out.add(new Wire(new Pin(n.slots.get(i).wired, Side.VALUE_OUT, 0), new Pin(n, Side.INPUT, i)));
        }
        return out;
    }

    private static int valueColour(Node n) {
        return switch (n.type) {
            case OP -> n.name.equals("..") ? TEXT_VALUE : COMPARE.contains(n.name) || n.name.equals("and") || n.name.equals("or") ? BOOL : NUMBER;
            case UNARY -> n.name.equals("not") ? BOOL : NUMBER;
            case CALL -> n.name.equals("link") ? DEVICE : n.name.equals("text") || n.name.equals("upper") || n.name.equals("lower") ? TEXT_VALUE : NUMBER;
            case VALUE, CODE -> n.name.startsWith("\"") ? TEXT_VALUE : n.name.equals("true") || n.name.equals("false") ? BOOL : NUMBER;
            default -> NUMBER;
        };
    }

    // --- camera ---------------------------------------------------------------------------------

    private double screenX(double x) {
        return (x - cameraX) * zoom + vx + vw / 2.0;
    }

    private double screenY(double y) {
        return (y - cameraY) * zoom + vy + vh / 2.0;
    }

    private double canvasX(double x) {
        return (x - vx - vw / 2.0) / zoom + cameraX;
    }

    private double canvasY(double y) {
        return (y - vy - vh / 2.0) / zoom + cameraY;
    }

    private void frameAll() {
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (Node n : graph.nodes()) {
            minX = Math.min(minX, n.x);
            minY = Math.min(minY, n.y);
            maxX = Math.max(maxX, n.x + width(n));
            maxY = Math.max(maxY, n.y + height(n));
        }
        cameraX = (minX + maxX) / 2;
        cameraY = (minY + maxY) / 2;
        zoom = Mth.clamp(Math.min(vw / (maxX - minX + 60), vh / (maxY - minY + 60)), 0.6, 1.25);
        // a long program opens at its top, not its middle
        if ((maxY - minY) * zoom > vh)
            cameraY = minY + (vh / 2.0 - 16) / zoom;
        if ((maxX - minX) * zoom > vw)
            cameraX = minX + (vw / 2.0 - 16) / zoom;
    }

    // --- hit testing ----------------------------------------------------------------------------

    @Nullable
    private Node cardAt(double mx, double my) {
        double x = canvasX(mx), y = canvasY(my);
        List<Node> all = graph.nodes();
        for (int i = all.size() - 1; i >= 0; i--) {
            Node n = all.get(i);
            if (x >= n.x && x <= n.x + width(n) && y >= n.y && y <= n.y + height(n))
                return n;
        }
        return null;
    }

    @Nullable
    private Pin pinAt(double mx, double my) {
        double radius = Math.max(5, 4 * zoom);
        Set<Node> asValue = wiredValues();
        List<Node> all = graph.nodes();
        for (int i = all.size() - 1; i >= 0; i--)
            for (Pin p : pins(all.get(i), asValue)) {
                double[] a = at(p);
                if (Math.abs(mx - screenX(a[0])) <= radius && Math.abs(my - screenY(a[1])) <= radius)
                    return p;
            }
        return null;
    }

    /** A point on a wire: "then" leaves a card downward, every other wire leaves and arrives sideways. */
    private double[] bezier(@Nullable Pin start, double x0, double y0, double x1, double y1, double t) {
        boolean down = start != null && start.side() == Side.ORDER_OUT && start.index() < 0;
        double reach = Math.max(12 * zoom, down ? Math.abs(y1 - y0) / 2 : Math.abs(x1 - x0) / 2);
        double cx0 = down ? x0 : x0 + reach, cy0 = down ? y0 + reach : y0, cx1 = x1 - (down ? 20 * zoom : reach);
        double u = 1 - t;
        return new double[] {
                u * u * u * x0 + 3 * u * u * t * cx0 + 3 * u * t * t * cx1 + t * t * t * x1,
                u * u * u * y0 + 3 * u * u * t * cy0 + 3 * u * t * t * y1 + t * t * t * y1 };
    }

    @Nullable
    private Wire wireAt(double mx, double my) {
        for (Wire w : wires()) {
            double[] a = at(w.from()), b = at(w.to());
            for (int i = 0; i <= 48; i++) {
                double[] p = bezier(w.from(), screenX(a[0]), screenY(a[1]), screenX(b[0]), screenY(b[1]), i / 48.0);
                if (Math.hypot(mx - p[0], my - p[1]) <= 4)
                    return w;
            }
        }
        return null;
    }

    // --- drawing --------------------------------------------------------------------------------

    public void render(GuiGraphics g, int mx, int my) {
        mouseX = mx;
        mouseY = my;
        g.fill(vx, vy, vx + vw, vy + vh, background);
        if (graph == null) {
            int y = vy + 8;
            for (var line : font.split(Component.translatable("gui.feedback.feedtape.nodes_broken"), vw - 16)) {
                g.drawString(font, line, vx + 8, y, CUT, false);
                y += 10;
            }
            return;
        }
        if (!framed && vw > 0) {
            framed = true;
            frameAll();
        }
        g.enableScissor(vx, vy, vx + vw, vy + vh);
        grid(g);
        Wire hovered = drag == Drag.NONE && !paletteOpen && Screen.hasAltDown() && pinAt(mx, my) == null ? wireAt(mx, my) : null;
        for (Wire w : wires()) {
            double[] a = at(w.from()), b = at(w.to());
            dots(g, w.from(), screenX(a[0]), screenY(a[1]), screenX(b[0]), screenY(b[1]),
                    w.equals(hovered) ? CUT : w.from().side() == Side.ORDER_OUT ? ORDER : valueColour(w.from().node()));
        }
        if (drag == Drag.WIRE && wire != null)
            drawLoose(g, mx, my);
        Set<Node> asValue = wiredValues();
        for (Node n : graph.nodes())
            drawCard(g, n, asValue);
        if (drag == Drag.BOX && moved) {
            int x0 = (int) Math.min(screenX(boxX), mx), x1 = (int) Math.max(screenX(boxX), mx);
            int y0 = (int) Math.min(screenY(boxY), my), y1 = (int) Math.max(screenY(boxY), my);
            g.fill(x0, y0, x1, y1, 0x30000000 | selected & 0xFFFFFF);
            g.renderOutline(x0, y0, x1 - x0, y1 - y0, selected);
        }
        g.disableScissor();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        variables(g, mx, my);
        boolean saying = net.minecraft.Util.getMillis() < statusUntil;
        Component hint = saying ? status : Component.translatable(readOnly ? "gui.feedback.feedtape.nodes_view" : "gui.feedback.feedtape.nodes_hint");
        g.drawString(font, font.plainSubstrByWidth(hint.getString(), vw - 12), vx + 6, vy + vh - 11, saying ? CUT : muted, false);
        if (paletteOpen)
            palette(g, mx, my);
        g.pose().popPose();
    }

    private void grid(GuiGraphics g) {
        double step = GRID_STEP;
        while (step * zoom < MIN_GRID)
            step *= 2;
        while (step * zoom >= MIN_GRID * 4)
            step /= 2;
        for (int i = Mth.floor(canvasX(vx) / step); i <= Mth.ceil(canvasX(vx + vw) / step); i++) {
            int x = (int) Math.round(screenX(i * step));
            g.fill(x, vy, x + 1, vy + vh, Math.floorMod(i, 5) == 0 ? gridMajor : gridMinor);
        }
        for (int i = Mth.floor(canvasY(vy) / step); i <= Mth.ceil(canvasY(vy + vh) / step); i++) {
            int y = (int) Math.round(screenY(i * step));
            g.fill(vx, y, vx + vw, y + 1, Math.floorMod(i, 5) == 0 ? gridMajor : gridMinor);
        }
    }

    private void dots(GuiGraphics g, @Nullable Pin start, double x0, double y0, double x1, double y1, int colour) {
        int steps = (int) Mth.clamp((Math.abs(x1 - x0) + Math.abs(y1 - y0)) / 2, 16, 200);
        int thick = Math.max(1, (int) Math.round(2 * zoom));
        for (int i = 0; i <= steps; i++) {
            double[] p = bezier(start, x0, y0, x1, y1, (double) i / steps);
            int x = (int) Math.round(p[0]) - thick / 2, y = (int) Math.round(p[1]) - thick / 2;
            g.fill(x, y, x + thick, y + thick, colour);
        }
    }

    private void drawLoose(GuiGraphics g, int mx, int my) {
        double[] a = at(wire);
        double x = screenX(a[0]), y = screenY(a[1]);
        if (wire.side() == Side.INPUT || wire.side() == Side.ORDER_IN)
            dots(g, null, mx, my, x, y, wire.side() == Side.INPUT ? muted : ORDER);
        else
            dots(g, wire, x, y, mx, my, wire.side() == Side.VALUE_OUT ? valueColour(wire.node()) : ORDER);
    }

    private void drawCard(GuiGraphics g, Node n, Set<Node> asValue) {
        int w = width(n), h = height(n);
        double sx = screenX(n.x), sy = screenY(n.y);
        if (sx > vx + vw || sy > vy + vh || sx + w * zoom < vx || sy + h * zoom < vy)
            return;
        g.pose().pushPose();
        g.pose().translate(sx, sy, 0);
        g.pose().scale((float) zoom, (float) zoom, 1);
        boolean picked = selection.contains(n);
        int edge = picked ? 2 : 1;
        g.fill(-edge, -edge, w + edge, h + edge, picked ? selected : border);
        g.fill(0, 0, w, HEADER_H, colour(n));
        g.fill(0, HEADER_H, w, h, body);
        boolean value = n.type == Type.VALUE || n.type == Type.CODE;
        g.drawString(font, editing == n && editSlot < 0 && !value ? typedShown() : font.plainSubstrByWidth(title(n), w - 12), 6, 2,
                0xFFFFFFFF, false);

        if (value) {
            if (editing == n)
                g.drawString(font, typedShown(), 6, rowY(0), text, false);
            else
                for (int i = 0; i < lines(n).length; i++)
                    g.drawString(font, font.plainSubstrByWidth(n.name.isEmpty() ? "..." : lines(n)[i], w - 10), 6, rowY(i),
                            n.name.isEmpty() ? muted : text, false);
        }
        for (int i = 0; i < n.slots.size(); i++) {
            Slot s = n.slots.get(i);
            int y = rowY(i), x = 6 + font.width(s.label) + 4;
            g.drawString(font, s.label, 6, y, muted, false);
            if (s.wired == null) {
                boolean typingHere = editing == n && editSlot == i;
                String shown = typingHere ? typedShown() : font.plainSubstrByWidth(slotText(s), Math.max(8, w - x - 8));
                g.fill(x - 2, y - 2, x + Math.max(14, font.width(shown) + 2), y + 9, gridMinor);
                g.drawString(font, shown, x, y, s.text.isEmpty() && !typingHere ? muted : text, false);
            }
        }
        for (int i = 0; i < n.bodies.size(); i++) {
            String label = n.bodies.get(i).label;
            g.drawString(font, label, w - 6 - font.width(label), rowY(i), muted, false);
        }
        int bx = 6;
        for (String b : buttons(n)) {
            g.drawString(font, b, bx, rowY(rows(n) - 1), readOnly ? border : selected, false);
            bx += font.width(b) + 8;
        }
        for (Pin p : pins(n, asValue)) {
            double[] a = at(p);
            int x = (int) (a[0] - n.x), y = (int) (a[1] - n.y);
            Node feeding = p.side() == Side.INPUT ? n.slots.get(p.index()).wired : null;
            int fill = p.side() == Side.ORDER_IN || p.side() == Side.ORDER_OUT ? ORDER
                    : p.side() == Side.VALUE_OUT ? valueColour(n) : feeding != null ? valueColour(feeding) : muted;
            if (drag == Drag.WIRE && wire != null && connects(wire, p))
                g.fill(x - 4, y - 4, x + 4, y + 4, selected);
            g.fill(x - 3, y - 3, x + 3, y + 3, PIN_BORDER);
            g.fill(x - 2, y - 2, x + 2, y + 2, fill);
        }
        g.pose().popPose();
    }

    private String typedShown() {
        return typed.substring(0, typedCaret) + "_" + typed.substring(typedCaret);
    }

    // --- variables panel ------------------------------------------------------------------------

    private List<String> variableNames() {
        Set<String> out = new LinkedHashSet<>();
        for (Node n : graph.nodes())
            if (n.type == Type.ASSIGN && n.name.matches("[A-Za-z_]\\w*") || n.type == Type.CONST)
                out.add(n.name);
        return new ArrayList<>(out);
    }

    private int panelRows() {
        return vw < 220 ? 0 : Math.min(variableNames().size(), 10);
    }

    private void variables(GuiGraphics g, int mx, int my) {
        int shown = panelRows();
        if (shown == 0)
            return;
        List<String> names = variableNames();
        int x = vx + vw - PANEL_W - 4, y = vy + 4;
        skin.plaque(g, x, y, PANEL_W, 18 + shown * 11);
        g.drawString(font, Component.translatable("gui.feedback.computer.variables"), x + 5, y + 4, skin.dim(), false);
        for (int i = 0; i < shown; i++) {
            int ry = y + 14 + i * 11;
            skin.row(g, x + 2, ry, PANEL_W - 4, 11, false, !readOnly && mx >= x && mx < x + PANEL_W && my >= ry && my < ry + 11);
            g.drawString(font, font.plainSubstrByWidth(names.get(i), PANEL_W - 12), x + 6, ry + 2, skin.ink(), false);
        }
    }

    // --- palette --------------------------------------------------------------------------------

    private static List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        int flow = 0xFF7449B8, variable = 0xFF8F2F6E, maths = 0xFF3E8F5A, call = 0xFFB8612F, device = 0xFF2F68B8;
        out.add(new Entry("when", 0xFF8F7A2F, "when __\nend\n"));
        out.add(new Entry("if", flow, "if __ then\nend\n"));
        out.add(new Entry("while", flow, "while __ do\nend\n"));
        out.add(new Entry("repeat (for)", flow, "for i = 1, 10 do\nend\n"));
        out.add(new Entry("for each", flow, "for key, value in __ do\nend\n"));
        out.add(new Entry("match", flow, "match __\ncase 1\nend\n"));
        out.add(new Entry("break", flow, "break\n"));
        out.add(new Entry("continue", flow, "continue\n"));
        out.add(new Entry("function", 0xFF2F8F8F, "function name()\nend\n"));
        out.add(new Entry("return", 0xFF2F8F8F, "return __\n"));
        out.add(new Entry("set variable", variable, "x = __\n"));
        out.add(new Entry("add to variable", variable, "x += __\n"));
        out.add(new Entry("constant", variable, "const LIMIT = 100\n"));
        out.add(new Entry("value", 0xFF4B6B72, "="));
        for (String name : Lib.names()) {
            int args = switch (name) {
                case "random", "find" -> 0;
                case "sub", "contains", "split", "add", "has", "avg", "delta" -> 2;
                case "clamp", "lerp" -> 3;
                case "map" -> 5;
                default -> 1;
            };
            out.add(new Entry(name, call, name + "(" + String.join(", ", java.util.Collections.nCopies(args, "__")) + ")\n"));
        }
        for (String op : List.of("+", "-", "*", "/", ">", "<", "==", "and", "or", "??"))
            out.add(new Entry("a " + op + " b", maths, "=__ " + op + " __"));
        out.add(new Entry("join text (a .. b)", maths, "=__ .. __"));
        out.add(new Entry("not", maths, "=not __"));
        out.add(new Entry("device: link", device, "d = link(\"name\")\n"));
        for (String m : List.of("on()", "off()", "set(__)", "level(0, __)", "pulse(0, true)", "engaged()", "present()", "print(__)",
                "write(0, __)", "clear()"))
            out.add(new Entry("device." + m.substring(0, m.indexOf('(')), device, "d." + m + "\n"));
        for (Quantity q : Quantity.values())
            out.add(new Entry("device." + q.getSerializedName(), device, "d." + q.getSerializedName() + "()\n"));
        return out;
    }

    /** Whether a card made from {@code e} could take the wire the palette was opened with. */
    private boolean fits(Entry e) {
        if (from == null)
            return true;
        Node n = NodeGraph.parse("").paste(e.snippet());
        if (n == null)
            return false;
        return switch (from.side()) {
            case VALUE_OUT -> !n.slots.isEmpty();
            case INPUT -> n.type.value;
            case ORDER_OUT, ORDER_IN -> n.type.statement;
        };
    }

    private List<Entry> shownEntries() {
        String want = search.toLowerCase(Locale.ROOT);
        return entries().stream().filter(e -> e.label().toLowerCase(Locale.ROOT).contains(want) && fits(e)).toList();
    }

    private int paletteLeft() {
        return (int) Math.max(vx, Math.min(paletteX, vx + vw - PALETTE_W - 2));
    }

    private int paletteRows(List<Entry> list) {
        return Math.max(1, Math.min(Math.min(PALETTE_ROWS, (vh - 20) / ROW), list.size()));
    }

    private int paletteTop(List<Entry> list) {
        return (int) Math.max(vy, Math.min(paletteY, vy + vh - 18 - paletteRows(list) * ROW));
    }

    private void palette(GuiGraphics g, int mx, int my) {
        List<Entry> list = shownEntries();
        int x = paletteLeft(), y = paletteTop(list), rows = paletteRows(list), h = 16 + rows * ROW;
        paletteScroll = Mth.clamp(paletteScroll, 0, Math.max(0, list.size() - rows));
        g.fill(x - 1, y - 1, x + PALETTE_W + 1, y + h + 1, border);
        g.fill(x, y, x + PALETTE_W, y + h, paletteFill);
        g.drawString(font, search.isEmpty() ? Component.translatable("gui.feedback.feedtape.add_card").getString() : search + "_",
                x + 6, y + 4, search.isEmpty() ? muted : text, false);
        for (int i = 0; i < rows && i + paletteScroll < list.size(); i++) {
            Entry e = list.get(i + paletteScroll);
            int ry = y + 14 + i * ROW;
            if (mx >= x && mx < x + PALETTE_W && my >= ry && my < ry + ROW)
                g.fill(x, ry, x + PALETTE_W, ry + ROW, paletteHover);
            g.fill(x + 6, ry + 3, x + 12, ry + 9, e.colour());
            g.drawString(font, font.plainSubstrByWidth(e.label(), PALETTE_W - 20), x + 17, ry + 2, text, false);
        }
    }

    private void openPalette(double mx, double my, @Nullable Pin pin) {
        paletteOpen = true;
        paletteX = mx;
        paletteY = my;
        from = pin;
        search = "";
        paletteScroll = 0;
    }

    /** Adds the picked card where the palette was opened, wired to the pin it was opened from. */
    private void add(Entry e) {
        Pin pin = from;
        double x = canvasX(paletteX), y = canvasY(paletteY);
        paletteOpen = false;
        edit(() -> {
            Node n = graph.paste(e.snippet());
            if (n == null)
                return;
            n.x = (float) (pin != null && pin.side() == Side.INPUT ? x - width(n) : x);
            n.y = (float) y;
            if (pin != null)
                connect(pin, switch (pin.side()) {
                    case VALUE_OUT -> new Pin(n, Side.INPUT, 0);
                    case INPUT -> new Pin(n, Side.VALUE_OUT, 0);
                    case ORDER_OUT -> new Pin(n, Side.ORDER_IN, 0);
                    case ORDER_IN -> new Pin(n, Side.ORDER_OUT, -1);
                });
            selection.clear();
            selection.add(n);
        });
    }

    // --- linking --------------------------------------------------------------------------------

    private static boolean connects(Pin a, Pin b) {
        if (a.node() == b.node())
            return false;
        return switch (a.side()) {
            case VALUE_OUT -> b.side() == Side.INPUT;
            case INPUT -> b.side() == Side.VALUE_OUT;
            case ORDER_OUT -> b.side() == Side.ORDER_IN;
            case ORDER_IN -> b.side() == Side.ORDER_OUT;
        };
    }

    private void connect(Pin a, Pin b) {
        Pin out = a.side() == Side.VALUE_OUT || a.side() == Side.ORDER_OUT ? a : b;
        Pin in = out == a ? b : a;
        boolean done = out.side() == Side.VALUE_OUT
                ? graph.linkValue(out.node(), in.node(), in.index())
                : graph.linkOrder(out.node(), out.index(), in.node());
        if (!done)
            say(Component.translatable("gui.feedback.feedtape.nodes_loop"));
    }

    /** A wire let go over a card rather than a pin: the pin there that fits, the row under the pointer or an empty input first. */
    @Nullable
    private Pin fitting(Pin a, Node target, double y) {
        if (target == a.node())
            return null;
        if (a.side() == Side.ORDER_OUT)
            return target.type.statement ? new Pin(target, Side.ORDER_IN, 0) : null;
        List<Pin> options = pins(target, wiredValues()).stream().filter(p -> connects(a, p)).toList();
        if (a.side() == Side.VALUE_OUT) {
            for (Pin p : options)
                if (Math.abs(at(p)[1] - y) <= ROW_H / 2.0)
                    return p;
            for (Pin p : options)
                if (target.slots.get(p.index()).empty())
                    return p;
        }
        return options.isEmpty() ? null : options.get(0);
    }

    private void cut(Pin p) {
        for (Wire w : wires())
            if (w.from().equals(p) || w.to().equals(p)) {
                Node loose = w.from().side() == Side.ORDER_OUT ? w.to().node() : w.from().node();
                edit(() -> graph.unlink(loose));
                return;
            }
    }

    // --- typing ---------------------------------------------------------------------------------

    private void startTyping(Node n, int slot) {
        editing = n;
        editSlot = slot;
        typed = slot >= 0 ? n.slots.get(slot).text : n.name;
        typedCaret = typed.length();
    }

    private void commitTyping() {
        Node n = editing;
        if (n == null)
            return;
        editing = null;
        String value = typed.strip();
        if (editSlot < 0) {
            if (!value.equals(n.name) && !value.isEmpty())
                edit(() -> n.name = value);
            return;
        }
        Slot s = n.slots.get(editSlot);
        if (value.equals(s.text))
            return;
        edit(() -> {
            // more than a plain figure or name becomes its own cards, wired in
            Node made = value.isEmpty() ? null : NodeGraph.expression(value);
            if (made == null)
                s.text = value;
            else {
                s.text = "";
                s.wired = made;
                made.x = n.x - width(made) - 24;
                made.y = n.y;
            }
        });
    }

    private static boolean nameable(Node n) {
        return switch (n.type) {
            case CALL, ASSIGN, CONST, GLOBAL, FOR, EACH, FUNCTION -> true;
            default -> false;
        };
    }

    /** What a click that did not become a drag does at {@code x, y} on a card, or null for a plain drag handle. */
    @Nullable
    private Runnable control(Node n, double x, double y) {
        if (y < HEADER_H) {
            if (n.type == Type.OP) {
                for (List<String> ring : OP_RINGS)
                    if (ring.contains(n.name))
                        return () -> edit(() -> n.name = ring.get((ring.indexOf(n.name) + 1) % ring.size()));
                return null;
            }
            return nameable(n) ? () -> startTyping(n, -1) : null;
        }
        if (n.type == Type.VALUE || n.type == Type.CODE)
            return n.name.contains("\n") ? null : () -> startTyping(n, -1);
        int row = (int) ((y - HEADER_H) / ROW_H);
        List<String> buttons = buttons(n);
        if (!buttons.isEmpty() && row == rows(n) - 1) {
            int bx = 6;
            for (String b : buttons) {
                if (x >= bx && x < bx + font.width(b))
                    return () -> edit(() -> press(n, b));
                bx += font.width(b) + 8;
            }
            return null;
        }
        return row >= 0 && row < n.slots.size() && n.slots.get(row).wired == null ? () -> startTyping(n, row) : null;
    }

    private void press(Node n, String button) {
        // a new branch is taken from a parsed statement, so it arrives exactly as the reader builds one
        int branch = n.hasElse ? n.bodies.size() - 1 : n.bodies.size();
        switch (button) {
            case "+ input" -> n.slot(NodeGraph.argLabel(n.name, n.slots.size()));
            case "- input" -> {
                if (!n.slots.isEmpty()) {
                    Slot last = n.slots.remove(n.slots.size() - 1);
                    if (last.wired != null)
                        graph.loose.add(last.wired);
                }
            }
            case "+ else if" -> {
                Node made = NodeGraph.parse("if a then\nelse if b then\nend\n").start.bodies.get(0).head;
                made.slots.get(1).text = "";
                made.bodies.get(1).label = "then " + (n.slots.size() + 1);
                n.slots.add(made.slots.get(1));
                n.bodies.add(branch, made.bodies.get(1));
            }
            case "+ case" -> {
                Node made = NodeGraph.parse("match a\ncase 1\nend\n").start.bodies.get(0).head;
                made.bodies.get(0).label = "case " + n.slots.size();
                n.slots.add(made.slots.get(1));
                n.bodies.add(branch, made.bodies.get(0));
            }
            case "+ else" -> {
                n.body("else");
                n.hasElse = true;
            }
            default -> {
            }
        }
    }

    // --- input ----------------------------------------------------------------------------------

    public boolean mouseClicked(double mx, double my, int button) {
        if (graph == null)
            return true;
        if (paletteOpen) {
            List<Entry> list = shownEntries();
            int x = paletteLeft(), y = paletteTop(list);
            int row = (int) Math.floor((my - y - 14) / ROW);
            if (button == 0 && mx >= x && mx < x + PALETTE_W && row >= 0 && row < paletteRows(list) && row + paletteScroll < list.size())
                add(list.get(row + paletteScroll));
            paletteOpen = false;
            return true;
        }
        commitTyping();
        pressX = lastX = mx;
        pressY = lastY = my;
        moved = false;
        pressAction = null;
        int panel = panelRows(), px = vx + vw - PANEL_W - 4, py = vy + 18;
        if (panel > 0 && mx >= px && mx < px + PANEL_W && my >= vy + 4 && my < py + panel * 11) {
            int row = (int) Math.floor((my - py) / 11);
            if (row >= 0 && row < panel) {
                String name = variableNames().get(row);
                edit(() -> {
                    Node n = graph.paste("=" + name);
                    n.x = (float) cameraX;
                    n.y = (float) cameraY;
                });
            }
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            drag = Drag.PAN;
            return true;
        }
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT)
            return true;
        Pin pin = pinAt(mx, my);
        if (pin != null) {
            if (readOnly)
                return true;
            if (Screen.hasAltDown())
                cut(pin);
            else {
                drag = Drag.WIRE;
                wire = pin;
            }
            return true;
        }
        Node n = cardAt(mx, my);
        if (n == null) {
            Wire w = !readOnly && Screen.hasAltDown() ? wireAt(mx, my) : null;
            if (w != null) {
                cut(w.to());
                return true;
            }
            drag = Drag.BOX;
            boxX = canvasX(mx);
            boxY = canvasY(my);
            if (!Screen.hasShiftDown())
                selection.clear();
            return true;
        }
        boolean additive = Screen.hasShiftDown() || Screen.hasControlDown();
        if (additive) {
            if (!selection.remove(n))
                selection.add(n);
        } else if (!selection.contains(n)) {
            selection.clear();
            selection.add(n);
        }
        pressAction = additive || readOnly ? null : control(n, canvasX(mx) - n.x, canvasY(my) - n.y);
        drag = Drag.CARDS;
        return true;
    }

    /** The picked cards and every value card feeding them, which move together. */
    private Set<Node> moving() {
        Set<Node> out = new LinkedHashSet<>();
        Deque<Node> open = new ArrayDeque<>(selection);
        while (!open.isEmpty()) {
            Node n = open.pop();
            if (out.add(n))
                for (Slot s : n.slots)
                    if (s.wired != null)
                        open.push(s.wired);
        }
        return out;
    }

    public boolean mouseDragged(double mx, double my) {
        if (drag == Drag.NONE || graph == null)
            return false;
        if (!moved && Math.abs(mx - pressX) + Math.abs(my - pressY) > DRAG_THRESHOLD) {
            moved = true;
            pressAction = null;
            if (drag == Drag.CARDS && !readOnly)
                keep(snapshot());
        }
        if (!moved)
            return true;
        double dx = (mx - lastX) / zoom, dy = (my - lastY) / zoom;
        lastX = mx;
        lastY = my;
        if (drag == Drag.PAN) {
            cameraX -= dx;
            cameraY -= dy;
        } else if (drag == Drag.CARDS) {
            for (Node n : moving()) {
                n.x += (float) dx;
                n.y += (float) dy;
            }
        }
        return true;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        Drag was = drag;
        drag = Drag.NONE;
        if (graph == null)
            return false;
        switch (was) {
            case PAN -> {
                if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && !moved && !readOnly)
                    openPalette(mx, my, null);
            }
            case CARDS -> {
                if (moved && !readOnly) {
                    layout = graph.layout();
                    layoutDirty = true;
                } else if (pressAction != null)
                    pressAction.run();
                pressAction = null;
            }
            case WIRE -> finishWire(mx, my);
            case BOX -> {
                if (moved) {
                    double x0 = Math.min(boxX, canvasX(mx)), x1 = Math.max(boxX, canvasX(mx));
                    double y0 = Math.min(boxY, canvasY(my)), y1 = Math.max(boxY, canvasY(my));
                    for (Node n : graph.nodes())
                        if (n.x < x1 && n.x + width(n) > x0 && n.y < y1 && n.y + height(n) > y0)
                            selection.add(n);
                }
            }
            case NONE -> {
                return false;
            }
        }
        return true;
    }

    private void finishWire(double mx, double my) {
        Pin a = wire;
        wire = null;
        if (a == null)
            return;
        Pin b = pinAt(mx, my);
        if (b == null || !connects(a, b)) {
            Node target = cardAt(mx, my);
            if (target == null) {
                if (moved)
                    openPalette(mx, my, a);
                return;
            }
            b = fitting(a, target, canvasY(my));
        }
        if (b != null) {
            Pin to = b;
            edit(() -> connect(a, to));
        }
    }

    public boolean mouseScrolled(double mx, double my, double wheel) {
        if (paletteOpen) {
            paletteScroll = Math.max(0, paletteScroll - (int) Math.signum(wheel));
            return true;
        }
        if (graph == null || wheel == 0)
            return false;
        double fx = canvasX(mx), fy = canvasY(my);
        zoom = Mth.clamp(zoom * Math.pow(ZOOM_STEP, wheel), MIN_ZOOM, MAX_ZOOM);
        cameraX = fx - (mx - vx - vw / 2.0) / zoom;
        cameraY = fy - (my - vy - vh / 2.0) / zoom;
        return true;
    }

    /** Whether every key belongs to the pane: a box or the palette's search is being typed into. */
    public boolean typing() {
        return editing != null || paletteOpen;
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (graph == null)
            return false;
        if (paletteOpen) {
            if (key == GLFW.GLFW_KEY_ESCAPE)
                paletteOpen = false;
            else if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty())
                search = search.substring(0, search.length() - 1);
            else if (key == GLFW.GLFW_KEY_ENTER && !shownEntries().isEmpty())
                add(shownEntries().get(0));
            return true;
        }
        if (editing != null) {
            switch (key) {
                case GLFW.GLFW_KEY_ESCAPE -> editing = null;
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> commitTyping();
                case GLFW.GLFW_KEY_LEFT -> typedCaret = Math.max(0, typedCaret - 1);
                case GLFW.GLFW_KEY_RIGHT -> typedCaret = Math.min(typed.length(), typedCaret + 1);
                case GLFW.GLFW_KEY_HOME -> typedCaret = 0;
                case GLFW.GLFW_KEY_END -> typedCaret = typed.length();
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (typedCaret > 0) {
                        typed = typed.substring(0, typedCaret - 1) + typed.substring(typedCaret);
                        typedCaret--;
                    }
                }
                case GLFW.GLFW_KEY_DELETE -> {
                    if (typedCaret < typed.length())
                        typed = typed.substring(0, typedCaret) + typed.substring(typedCaret + 1);
                }
                default -> {
                    if (Screen.isPaste(key))
                        type(Minecraft.getInstance().keyboardHandler.getClipboard().replace("\n", " "));
                }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_HOME) {
            frameAll();
            return true;
        }
        if (readOnly)
            return false;
        if (Screen.hasControlDown()) {
            if (key == GLFW.GLFW_KEY_Z) {
                if (Screen.hasShiftDown())
                    step(redo, undo);
                else
                    step(undo, redo);
                return true;
            }
            if (key == GLFW.GLFW_KEY_Y) {
                step(redo, undo);
                return true;
            }
            if (key == GLFW.GLFW_KEY_C) {
                Set<Node> inside = new LinkedHashSet<>();
                for (Node n : selection)
                    for (Slot s : n.slots)
                        if (s.wired != null)
                            inside.add(s.wired);
                clipboard = selection.stream().filter(n -> n != graph.start && !inside.contains(n)).map(NodeGraph::snippet).toList();
                return true;
            }
            if (key == GLFW.GLFW_KEY_V && !clipboard.isEmpty()) {
                edit(() -> {
                    selection.clear();
                    float y = (float) canvasY(mouseY);
                    for (String snippet : clipboard) {
                        Node n = graph.paste(snippet);
                        if (n == null)
                            continue;
                        n.x = (float) canvasX(mouseX);
                        n.y = y;
                        y += height(n) + 14;
                        selection.add(n);
                    }
                });
                return true;
            }
        }
        if ((key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) && !selection.isEmpty()) {
            edit(() -> {
                selection.forEach(graph::delete);
                selection.clear();
            });
            return true;
        }
        return false;
    }

    private void type(String s) {
        typed = typed.substring(0, typedCaret) + s + typed.substring(typedCaret);
        typedCaret += s.length();
    }

    public boolean charTyped(char c) {
        if (c < 32)
            return false;
        if (paletteOpen) {
            search += c;
            paletteScroll = 0;
            return true;
        }
        if (editing != null) {
            type(String.valueOf(c));
            return true;
        }
        return false;
    }
}

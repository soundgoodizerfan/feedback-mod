// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import io.github.soundgoodizerfan.feedback.item.ItemTuning;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.net.SolderFinishPayload;
import io.github.soundgoodizerfan.feedback.process.Board;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.process.Soldering;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Hand soldering by drag: the board's pad row, one pad per joint with a trace
 * between. Hold the button and drag the tip along it; pace is the skill. Each pad is drawn from the
 * same {@link Soldering.Pass} the server replays: untouched copper, dull (cold), shiny (wet, in the
 * window) or scorched (over). No bar, no target line: read the pad, and a thermometer on the iron
 * is the instrument for the numbers. One packet at the end (button let go past the last pad, or the
 * screen closed with the button down); closing with it up discards the drag and the board is kept,
 * so reheating the iron and coming back restarts from the first pad.
 *
 * <p>Cheap: nothing is allocated per frame, and state advances once a tick.
 */
public class SolderScreen extends Screen {

    private static final GuiSkin SKIN = GuiSkin.ENAMEL;
    private static final Component HINT = Component.translatable("gui.feedback.solder.hint");
    private static final Component LIFT_HINT = Component.translatable("gui.feedback.solder.lift_hint");
    /** Pad looks: untouched copper, dull (cold), shiny (wet), scorched. */
    private static final int[] LOOK = {0xFFB87333, 0xFF6E6A66, 0xFFE8EEF2, 0xFF3A2418};
    private static final Component[] LEGEND = {
            Component.translatable("gui.feedback.solder.legend.bare"), Component.translatable("gui.feedback.solder.legend.cold"),
            Component.translatable("gui.feedback.solder.legend.wet"), Component.translatable("gui.feedback.solder.legend.scorched"),
            Component.translatable("gui.feedback.solder.legend.bridged")};
    /** The board's substrate, a dark green. */
    private static final int BOARD = 0xFF1C3F2C, WICK = 0xFFB8A27A;
    private static final int MARGIN = 12, MAX_W = 420, MIN_W = 220;

    private final Opening opening = new Opening(SKIN);
    private final Soldering.Alloy alloy;
    private final Component alloyName;
    private final Soldering.Pass pass;
    private final int pads;
    private final int[] dwell, offset;
    private final float ironStart;
    /** Reworking a finished circuit: the same drag, and a part comes free when both its pads go wet. */
    private final boolean lift;
    /** The board's mounted parts, two pads each in order; drawn as body outlines over their pad pair when reworking. */
    private final java.util.List<Board.Part> parts;
    private boolean down, sent;
    /** Crouched as the iron was lifted: opening a screen releases the key, so the stance is read here, as the server reads it. */
    private final boolean braced = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isShiftKeyDown();
    private int mouseX, mouseY, pitch, x0, rowY, soundCooldown;
    /** The keyboard's hand: arrows move the tip along the pads and off the row, space or enter lays it down and lifts it. Once a key has been used the mouse no longer moves the tip. */
    private boolean kb;
    private int kbPad;
    private float kbOff;
    // Panel layout, computed once in init (panel-relative y unless named screen).
    private static final int PITCH_MAX = 36, HEADER = 22, SWATCH = 8, ROW_H = 12, PAD_BOTTOM = 10;
    private int px, py, pw, ph, boardY, boardH, hintY, padSize;
    private boolean moved, seen;
    private int prevX, prevY;
    private java.util.List<net.minecraft.util.FormattedCharSequence> hintLines = java.util.List.of();
    private final int[] legendX = new int[LEGEND.length], legendY = new int[LEGEND.length], legendW = new int[LEGEND.length];
    private int legendRows;

    private SolderScreen(Soldering.Alloy alloy, Component alloyName, int pads, float limit, float ironTu, boolean lift, java.util.List<Board.Part> parts) {
        super(Component.translatable(lift ? "gui.feedback.solder.lift_title" : "gui.feedback.solder.title"));
        this.lift = lift;
        this.parts = parts;
        this.alloy = alloy;
        this.alloyName = alloyName;
        this.pads = pads;
        this.ironStart = ironTu;
        this.pass = new Soldering.Pass(pads, ironTu, alloy, limit);
        this.dwell = new int[pads];
        this.offset = new int[pads];
    }

    /** Open on the client from the iron's use; does nothing if the board's solder is not a known alloy. Reads the synced table: a remote client has no server table. */
    public static void open(Board board, float ironTu, boolean lift) {
        Map<ResourceLocation, Material> materials = io.github.soundgoodizerfan.feedback.process.ClientMaterials.known();
        ResourceLocation id = board.solder().orElse(null);
        Material solder = id == null ? null : materials.get(id);
        Optional<Soldering.Alloy> alloy = solder == null ? Optional.empty() : Soldering.alloy(solder);
        if (alloy.isPresent())
            Minecraft.getInstance().setScreen(new SolderScreen(alloy.get(),
                    Component.translatable("material." + id.getNamespace() + "." + id.getPath()),
                    Soldering.pads(board), Soldering.limit(board, materials), ironTu, lift, board.parts()));
    }

    @Override
    protected void init() {
        opening.start();
        int maxW = Math.min(MAX_W, width - 8);
        pw = Math.max(Math.min(MIN_W, maxW), Math.min(maxW, pads * PITCH_MAX + 2 * MARGIN + 8));
        pitch = Math.max(4, Math.min(PITCH_MAX, (pw - 2 * MARGIN - 8) / pads));
        pw = Math.max(Math.min(MIN_W, maxW), Math.min(maxW, pads * pitch + 2 * MARGIN + 8));
        hintLines = font.split(lift ? LIFT_HINT : HINT, pw - 2 * MARGIN);
        // Legend: one row, wrapping to more when the panel is narrow. Widths do not depend on pitch.
        int avail = pw - 2 * MARGIN, x = 0, row = 0;
        for (int i = 0; i < LEGEND.length; i++) {
            legendW[i] = (i == 4 ? 2 * SWATCH - 2 : SWATCH) + 4 + font.width(LEGEND[i]);
            if (x > 0 && x + legendW[i] > avail) {
                x = 0;
                row++;
            }
            legendX[i] = x;
            legendY[i] = row;
            x += legendW[i] + 10;
        }
        legendRows = row + 1;
        // Shrink the board until the whole panel fits the window.
        while (true) {
            padSize = Math.max(4, pitch - 8);
            boardH = 2 * pitch + 8;
            hintY = HEADER + boardH + 8 + legendRows * ROW_H + 6;
            ph = hintY + hintLines.size() * 9 + PAD_BOTTOM;
            if (ph <= height - 4 || pitch <= 4)
                break;
            pitch--;
        }
        pw = Math.max(Math.min(MIN_W, maxW), Math.min(maxW, pads * pitch + 2 * MARGIN + 8));
        px = (width - pw) / 2;
        py = Math.max(0, (height - ph) / 2);
        boardY = py + HEADER;
        x0 = px + (pw - pads * pitch) / 2;
        rowY = boardY + boardH / 2;
        hintY += py;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && opening.settled())
            down = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && down) {
            down = false;
            if (dwell[pads - 1] > 0)
                send(false);
        }
        return true;
    }

    @Override
    public void tick() {
        if (kb) {
            mouseX = x0 + kbPad * pitch + pitch / 2;
            mouseY = Math.round(rowY + kbOff * pitch);
        }
        if (!down || sent || !opening.settled())
            return;
        int p = Mth.floor((double) (mouseX - x0) / pitch);
        float off = Math.abs(mouseY - rowY) / (float) pitch;
        if (p < 0 || p >= pads || off > 1.5f)
            return;
        pass.touch(p, 1);
        dwell[p]++;
        offset[p] = Math.max(offset[p], Math.round(off * 100f));
        if (off > io.github.soundgoodizerfan.feedback.combat.skill.Skills.solderTolerance(Minecraft.getInstance().player, braced))
            pass.bridge(p);
        if (--soundCooldown <= 0 && pass.ironTu() > alloy.liquidus()) {
            soundCooldown = 6;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.LAVA_EXTINGUISH, 1.6f, 0.25f));
        }
    }

    private void send(boolean held) {
        if (sent)
            return;
        sent = true;
        int n = 0;
        for (int d : dwell)
            if (d > 0)
                n++;
        java.util.List<Integer> ps = new java.util.ArrayList<>(n), ds = new java.util.ArrayList<>(n), os = new java.util.ArrayList<>(n);
        for (int p = 0; p < pads; p++)
            if (dwell[p] > 0) {
                ps.add(p);
                ds.add(Math.min(dwell[p], ItemTuning.SOLDER_PAD_MAX_DWELL_TICKS));
                os.add(offset[p]);
            }
        PacketDistributor.sendToServer(new SolderFinishPayload(ps, ds, os, held));
        opening.close();
    }

    @Override
    public void onClose() {
        // Closed with the button down on a started drag: lingering on the last pad until the server ends it.
        if (!sent && down)
            for (int d : dwell)
                if (d > 0) {
                    send(true);
                    return;
                }
        opening.close();
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!opening.closing() && opening.settled() && !sent) {
            switch (key) {
                case org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT, org.lwjgl.glfw.GLFW.GLFW_KEY_A -> {
                    useKeys();
                    kbPad = Math.max(0, kbPad - 1);
                    return true;
                }
                case org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, org.lwjgl.glfw.GLFW.GLFW_KEY_D -> {
                    useKeys();
                    kbPad = Math.min(pads - 1, kbPad + 1);
                    return true;
                }
                case org.lwjgl.glfw.GLFW.GLFW_KEY_UP, org.lwjgl.glfw.GLFW.GLFW_KEY_W -> {
                    useKeys();
                    kbOff = Math.max(-1.5f, kbOff - 0.25f);
                    return true;
                }
                case org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN, org.lwjgl.glfw.GLFW.GLFW_KEY_S -> {
                    useKeys();
                    kbOff = Math.min(1.5f, kbOff + 0.25f);
                    return true;
                }
                case org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE, org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER -> {
                    useKeys();
                    if (!down)
                        down = true;
                    else {
                        down = false;
                        if (dwell[pads - 1] > 0)
                            send(false);
                    }
                    return true;
                }
                default -> {
                }
            }
        }
        return opening.closing() || super.keyPressed(key, scan, modifiers);
    }

    private void useKeys() {
        kb = true;
    }

    /** The panel only; the world stays as it is. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
    }

    @Override
    public void removed() {
        // Closed with the button down on a started drag: lingering on the last pad until the server ends it.
        if (!sent && down) {
            for (int d : dwell)
                if (d > 0) {
                    send(true);
                    return;
                }
        }
        super.removed();
    }

    /** Index into {@link #LOOK}. */
    private int padLook(int p) {
        if (dwell[p] == 0)
            return 0;
        float tu = pass.padTu(p);
        if (tu < alloy.liquidus())
            return 1;
        return tu <= alloy.liquidus() + alloy.window() ? 2 : 3;
    }

    /** One pad centred on (cx, cy): dark rim, face, a glint on bare copper and wet solder. */
    private static void pad(GuiGraphics g, int cx, int cy, int size, int look) {
        int h = size / 2;
        g.fill(cx - h - 1, cy - h - 1, cx - h + size + 1, cy - h + size + 1, 0xFF0A0C0B);
        g.fill(cx - h, cy - h, cx - h + size, cy - h + size, LOOK[look]);
        // Bare copper is a ring round a drilled hole; solder (cold, wet or scorched) fills it.
        if (look == 0 && size >= 8)
            g.fill(cx - h + size / 3, cy - h + size / 3, cx - h + size - size / 3, cy - h + size - size / 3, BOARD);
        if (look == 0 || look == 2)
            g.fill(cx - h + 1, cy - h + 1, cx - h + Math.max(2, size / 2), cy - h + 2, 0x90FFFFFF);
        else if (look == 3)
            g.fill(cx - h + 1, cy - h + size - 2, cx - h + size - 1, cy - h + size - 1, 0xFF140C08);
    }

    /** A strip of braided wick, the thing soaking the solder up. */
    private static void wick(GuiGraphics g, int x, int y) {
        g.fill(x, y - 1, x + 14, y + 4, 0xFF0A0C0B);
        g.fill(x + 1, y, x + 13, y + 3, WICK);
        for (int i = 2; i < 13; i += 3)
            g.fill(x + i, y, x + i + 1, y + 3, 0xFF8A7650);
        g.fill(x + 10, y, x + 13, y + 3, 0xFFB8BCC0);
    }

    /** A part's body over its two pads, in the shape of its kind: a crystal diamond, relay box, coherer capsule, tube bulb; darkened once cooked. */
    private void partOutline(GuiGraphics g, int xa, int xb, Board.Part part) {
        int top = rowY - pitch - 1, bot = rowY - padSize / 2 - 2, h = bot - top;
        if (h < 4)
            return;
        int mid = (xa + xb) / 2, half = (xb - xa) / 2 - 2, cy = (top + bot) / 2;
        int col = part.dead() ? 0xFF4A3A30 : part.stressed() ? 0xFFC8A060 : 0xFFD8E0DC;
        g.fill(xa, bot, xa + 1, rowY - padSize / 2, col);
        g.fill(xb, bot, xb + 1, rowY - padSize / 2, col);
        switch (part.kind()) {
            case SWITCH -> {
                for (int dy = -h / 2; dy <= h / 2; dy++) {
                    int w = Math.max(1, (int) (half * (1f - Math.abs(dy) / (h / 2f + 0.01f))));
                    g.fill(mid - w, cy + dy, mid - w + 1, cy + dy + 1, col);
                    g.fill(mid + w, cy + dy, mid + w + 1, cy + dy + 1, col);
                }
            }
            case COHERER -> {
                g.fill(mid - half, cy - h / 4, mid + half, cy - h / 4 + 1, col);
                g.fill(mid - half, cy + h / 4, mid + half, cy + h / 4 + 1, col);
                for (int i = -half + 2; i < half - 1; i += 3)
                    g.fill(mid + i, cy, mid + i + 1, cy + 1, col);
            }
            case TUBE -> {
                int r = Math.min(half, h / 2);
                for (int dy = -r; dy <= r; dy++) {
                    int w = (int) Math.round(Math.sqrt((double) r * r - dy * dy));
                    g.fill(mid - w, cy + dy, mid - w + 1, cy + dy + 1, col);
                    g.fill(mid + w, cy + dy, mid + w + 1, cy + dy + 1, col);
                }
                g.fill(mid - r / 2, cy, mid + r / 2 + 1, cy + 1, col);
            }
            default -> {
                g.fill(mid - half, top, mid + half, top + 1, col);
                g.fill(mid - half, bot - 1, mid + half, bot, col);
                g.fill(mid - half, top, mid - half + 1, bot, col);
                g.fill(mid + half - 1, top, mid + half, bot, col);
                if (part.kind() == Board.Kind.RELAY)
                    g.fill(mid - half / 2, cy, mid + half / 2, cy + 1, col);
            }
        }
    }

    private static void blob(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y - 2, x + w, y + 3, 0xFF0A0C0B);
        g.fill(x, y - 1, x + w, y + 2, LOOK[2]);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (opening.shut()) {
            super.onClose();
            return;
        }
        if (!kb) {
            mouseX = mx;
            mouseY = my;
        }
        opening.render(g, width, height, px, py, pw, ph, 0f, () -> {
            SKIN.panel(g, px, py, pw, ph);
            g.drawString(font, title, px + MARGIN, py + 9, SKIN.ink(), false);
            g.drawString(font, alloyName, px + pw - MARGIN - font.width(alloyName), py + 9, SKIN.accent(), false);
            SKIN.inset(g, px + MARGIN - 2, boardY, pw - 2 * MARGIN + 4, boardH);
            g.fill(px + MARGIN - 1, boardY + 1, px + pw - MARGIN + 1, boardY + boardH - 1, BOARD);
            if (lift)
                wick(g, px + MARGIN + font.width(title) + 6, py + 11);
            // Copper trace under the pads, shadowed.
            g.fill(x0 + pitch / 2, rowY - 1, x0 + pads * pitch - pitch / 2, rowY + 2, 0xFF0A0C0B);
            g.fill(x0 + pitch / 2, rowY, x0 + pads * pitch - pitch / 2, rowY + 1, SKIN.dim());
            for (int p = 0; p < pads; p++) {
                int cx = x0 + p * pitch + pitch / 2;
                if (p + 1 < pads && pass.bridged(p))
                    blob(g, cx, rowY, pitch);
                pad(g, cx, rowY, padSize, padLook(p));
            }
            if (lift)
                for (int i = 0; i < parts.size() && 2 * i + 1 < pads; i++)
                    partOutline(g, x0 + 2 * i * pitch + pitch / 2, x0 + (2 * i + 1) * pitch + pitch / 2, parts.get(i));
            // Legend: the four pad looks, then a bridge; swatch, gap, label.
            int top = boardY + boardH + 8;
            for (int i = 0; i < LEGEND.length; i++) {
                int sx = px + MARGIN + legendX[i], sy = top + legendY[i] * ROW_H + ROW_H / 2;
                int tx;
                if (i < 4) {
                    pad(g, sx + SWATCH / 2, sy, SWATCH, i);
                    tx = sx + SWATCH + 4;
                } else {
                    blob(g, sx + SWATCH / 2, sy, SWATCH);
                    pad(g, sx + SWATCH / 2, sy, SWATCH - 2, 2);
                    pad(g, sx + SWATCH / 2 + SWATCH, sy, SWATCH - 2, 2);
                    tx = sx + 2 * SWATCH - 2 + 4;
                }
                g.drawString(font, LEGEND[i], tx, sy - 4, SKIN.dim(), false);
            }
            int hy = hintY;
            for (var l : hintLines) {
                g.drawString(font, l, px + MARGIN, hy, SKIN.dim(), false);
                hy += 9;
            }
        });
        // The tip glows with the iron's heat (a picture, not a number): a soft halo round a hot core.
        float heat = Mth.clamp(pass.ironTu() / Math.max(1f, ironStart), 0f, 1f);
        int r = 0xA0 + (int) (0x5F * heat), gr = (int) (0x70 * heat), b = (int) (0x30 * heat);
        int tip = 0xFF000000 | r << 16 | gr << 8 | b;
        if (seen && (mx != prevX || my != prevY))
            moved = true;
        seen = true;
        prevX = mx;
        prevY = my;
        // Until the mouse moves the tip waits just left of the first pad, not at a corner.
        int tx = moved ? mx : x0 - 8, ty = moved ? my : rowY;
        if (heat > 0.4f) {
            int halo = (int) (0x50 * (heat - 0.4f) / 0.6f) << 24 | 0xFF7020;
            g.fill(tx - 6, ty - 6, tx + 7, ty + 7, halo);
            g.fill(tx - 4, ty - 4, tx + 5, ty + 5, halo);
        }
        g.fill(tx - 3, ty - 3, tx + 4, ty + 4, tip);
        g.fill(tx - 1, ty - 1, tx + 2, ty + 2, down ? 0xFFFFFFFF : 0xFFC0C0C0);
    }
}

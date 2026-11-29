// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;
import io.github.soundgoodizerfan.feedback.client.gui.Specks;
import io.github.soundgoodizerfan.feedback.net.LapFinishPayload;
import io.github.soundgoodizerfan.feedback.process.Lapping;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Lapping a lens by hand: hold the button and sweep the tip round the lens in circles. The face is eight sectors; each shows how much it
 * has been worked as it brightens from rough grey to clear glass, so the picture of an even hand is eight equal glints and of a lopsided
 * one a few bright sectors and some dull. The grit's bite (its hardness against the lens, from the real materials) is how fast a sector
 * clears, so a hard lens or a soft grit asks for longer sweeps. No bar, no target: read the glints. The samples (ticks per sector) go once,
 * when the button is let go; the server grades them with {@link Lapping}, never this screen.
 *
 * <p>Cheap: nothing is allocated per frame, state advances once a tick. The sector squares and the rim are the subject of the screen, drawn
 * with their own colours.
 */
public class LapScreen extends Screen {

    private static final GuiSkin SKIN = GuiSkin.ENAMEL;
    private static final Component HINT = Component.translatable("gui.feedback.lap.hint");
    private static final int MARGIN = 12, RADIUS = 44, SQUARE = 12, W = 150, H = 150;
    private static final int[] RIM_DX = new int[48], RIM_DY = new int[48], SEC_DX = new int[Lapping.SECTORS], SEC_DY = new int[Lapping.SECTORS];

    /** The lens face as horizontal runs, each in one sector: row offset, from, to (offsets from the centre), sector. Built once. */
    private static final int[] RUN_Y, RUN_X0, RUN_X1, RUN_SEC;
    /** Three short scratch strokes per sector (offsets from the centre): x, y, length, drawn when a sector is overworked. */
    private static final int[][] SCRATCH = new int[Lapping.SECTORS][6];
    private static final int TRAIL = 20;

    static {
        java.util.List<int[]> runs = new java.util.ArrayList<>();
        for (int y = -RADIUS; y <= RADIUS; y++) {
            int from = Integer.MIN_VALUE, sec = -1;
            for (int x = -RADIUS; x <= RADIUS + 1; x++) {
                int here = x <= RADIUS && x * x + y * y <= RADIUS * RADIUS
                        ? Math.min(Lapping.SECTORS - 1, (int) (Math.floorMod(Math.round(Math.atan2(y, x) * 1000), 6283L) / 6283.0 * Lapping.SECTORS)) : -1;
                if (here != sec) {
                    if (sec >= 0)
                        runs.add(new int[]{y, from, x, sec});
                    from = x;
                    sec = here;
                }
            }
        }
        RUN_Y = new int[runs.size()];
        RUN_X0 = new int[runs.size()];
        RUN_X1 = new int[runs.size()];
        RUN_SEC = new int[runs.size()];
        for (int i = 0; i < runs.size(); i++) {
            RUN_Y[i] = runs.get(i)[0];
            RUN_X0[i] = runs.get(i)[1];
            RUN_X1[i] = runs.get(i)[2];
            RUN_SEC[i] = runs.get(i)[3];
        }
        for (int i = 0; i < Lapping.SECTORS; i++) {
            double a = (i + 0.5) * Math.PI * 2 / Lapping.SECTORS;
            for (int k = 0; k < 3; k++) {
                double r = RADIUS * (0.35 + 0.2 * k), da = (k - 1) * 0.18;
                SCRATCH[i][k * 2] = (int) Math.round(Math.cos(a + da) * r);
                SCRATCH[i][k * 2 + 1] = (int) Math.round(Math.sin(a + da) * r);
            }
        }
        for (int i = 0; i < RIM_DX.length; i++) {
            double a = i * Math.PI * 2 / RIM_DX.length;
            RIM_DX[i] = (int) Math.round(Math.cos(a) * RADIUS);
            RIM_DY[i] = (int) Math.round(Math.sin(a) * RADIUS);
        }
        for (int i = 0; i < Lapping.SECTORS; i++) {
            double a = (i + 0.5) * Math.PI * 2 / Lapping.SECTORS;
            SEC_DX[i] = (int) Math.round(Math.cos(a) * RADIUS * 0.62);
            SEC_DY[i] = (int) Math.round(Math.sin(a) * RADIUS * 0.62);
        }
    }

    private final Opening opening = new Opening(SKIN);
    private final float bite, startPolish;
    private final int[] dwell = new int[Lapping.SECTORS];
    private final Specks dust = new Specks(48);
    private final int[] trailX = new int[TRAIL], trailY = new int[TRAIL];
    private int trailAt, trailLen;
    private boolean down, sent;
    private int total, mouseX, mouseY, grind, px, py, cx, cy, age, flash = -1, flashBand;
    private float flashPolish;
    private java.util.List<net.minecraft.util.FormattedCharSequence> hintLines = java.util.List.of();

    private LapScreen(float bite, float polish) {
        super(Component.translatable("gui.feedback.lap.title"));
        this.bite = bite;
        this.startPolish = polish;
    }

    /** Open on the client from the lens's use. */
    public static void open(float bite, float polish) {
        Minecraft.getInstance().setScreen(new LapScreen(bite, polish));
    }

    @Override
    protected void init() {
        opening.start();
        hintLines = font.split(HINT, W - 2 * MARGIN);
        px = (width - W) / 2;
        py = Math.max(0, (height - H - hintLines.size() * 9) / 2);
        cx = px + W / 2;
        cy = py + 22 + RADIUS + 6;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && opening.settled() && !sent)
            down = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && down) {
            down = false;
            send();
        }
        return true;
    }

    @Override
    public void tick() {
        age++;
        dust.tick(0.08f);
        if (flash >= 0 && ++flash > 14) {
            flash = -1;
            opening.close();
        }
        if (down && !sent) {
            trailX[trailAt] = mouseX;
            trailY[trailAt] = mouseY;
            trailAt = (trailAt + 1) % TRAIL;
            trailLen = Math.min(TRAIL, trailLen + 1);
        } else if (trailLen > 0)
            trailLen--;
        if (!down || sent || !opening.settled() || total >= Lapping.MAX_TICKS)
            return;
        double dx = mouseX - cx, dy = mouseY - cy, r = Math.sqrt(dx * dx + dy * dy);
        if (r < RADIUS * 0.15 || r > RADIUS * 1.05)
            return;
        int sector = Mth.clamp((int) (Math.floorMod((long) Math.round(Math.atan2(dy, dx) * 1000), 6283L) / 6283.0 * Lapping.SECTORS), 0, Lapping.SECTORS - 1);
        dwell[sector]++;
        total++;
        // Grit flies off the tip: more of it and faster when the grit bites, paler as the sector clears.
        int n = 1 + Math.round(2 * bite);
        float worked = Math.min(1f, dwell[sector] / fullTicks());
        int c = 0xFF000000 | (0x90 + (int) (0x50 * worked)) << 16 | (0x88 + (int) (0x60 * worked)) << 8 | (0x7C + (int) (0x70 * worked));
        dust.burst(mouseX, mouseY, n, 0.6f + 1.2f * bite, 0.3f, c, 14, 1);
        // A grinding hiss: quicker with the bite, and smoother and higher as the face evens out, rough and low while it is lopsided.
        if (--grind <= 0) {
            grind = Math.max(3, Math.round(9 - 6 * bite));
            float even = total < 12 ? 0.5f : Lapping.evenness(dwell);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GRINDSTONE_USE, 0.8f + 0.5f * bite + 0.5f * even, 0.25f));
        }
    }

    /** Ticks of sweep that clear one sector fully. */
    private float fullTicks() {
        return Lapping.WORK_TICKS / Math.max(0.05f, bite) / Lapping.SECTORS;
    }

    private void send() {
        if (sent)
            return;
        sent = true;
        if (total > 0) {
            // The finish: a ring and a chime scaled by what the server will make of the same samples (the same pure function).
            flashPolish = Lapping.polish(startPolish, dwell, bite);
            flashBand = Math.min(3, (int) (flashPolish * 4f));
            flash = 0;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f + 0.8f * flashPolish, 0.5f));
            java.util.List<Integer> samples = new java.util.ArrayList<>(Lapping.SECTORS);
            for (int d : dwell)
                samples.add(d);
            PacketDistributor.sendToServer(new LapFinishPayload(samples));
        } else
            opening.close();
    }

    @Override
    public void onClose() {
        if (!sent && down)
            send();
        else
            opening.close();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (opening.shut()) {
            super.onClose();
            return;
        }
        mouseX = mx;
        mouseY = my;
        int ph = 22 + 2 * RADIUS + 12 + hintLines.size() * 9 + 8;
        opening.render(g, width, height, px, py, W, ph, () -> {
            SKIN.panel(g, px, py, W, ph);
            g.drawString(font, title, px + MARGIN, py + 9, SKIN.ink(), false);
            // The lens: a dark inset, the face as runs shaded by how worked each sector is (the subject of the screen, in its own colours).
            SKIN.inset(g, cx - RADIUS - 4, cy - RADIUS - 4, 2 * RADIUS + 8, 2 * RADIUS + 8);
            float full = fullTicks();
            float mean = total / (float) Lapping.SECTORS;
            for (int i = 0; i < RUN_Y.length; i++) {
                int sec = RUN_SEC[i];
                float worked = Mth.clamp(startPolish + (1f - startPolish) * Math.min(1f, dwell[sec] / full), 0f, 1f);
                // Rough: warm grey with haze; true: clear cool glass.
                int r = 0x62 + (int) (0x6A * worked), gr = 0x5E + (int) (0x88 * worked), b = 0x58 + (int) (0xA0 * worked);
                g.fill(cx + RUN_X0[i], cy + RUN_Y[i], cx + RUN_X1[i], cy + RUN_Y[i] + 1, 0xFF000000 | r << 16 | gr << 8 | Math.min(0xFF, b));
            }
            // Over-worked sectors (well past an even share) show fine scratches and a heat shimmer, before the hand lets go.
            if (total > 24)
                for (int sec = 0; sec < Lapping.SECTORS; sec++)
                    if (dwell[sec] > mean * 1.6f + 6) {
                        for (int k = 0; k < 3; k++) {
                            int sx = cx + SCRATCH[sec][k * 2], sy = cy + SCRATCH[sec][k * 2 + 1];
                            g.fill(sx - 3, sy, sx + 4, sy + 1, 0xC0301C14);
                        }
                        int shimmer = (age / 2 + sec) % 3;
                        g.fill(cx + SEC_DX[sec] - 3 + shimmer, cy + SEC_DY[sec] - 1, cx + SEC_DX[sec] + 1 + shimmer, cy + SEC_DY[sec] + 1, 0x90FF8A3C);
                    }
            // The rim, and a glint across the glass that brightens with how true the whole face is.
            for (int i = 0; i < RIM_DX.length; i++)
                g.fill(cx + RIM_DX[i], cy + RIM_DY[i], cx + RIM_DX[i] + 2, cy + RIM_DY[i] + 2, SKIN.dim());
            float overall = 0f;
            for (int i = 0; i < Lapping.SECTORS; i++)
                overall += Mth.clamp(startPolish + (1f - startPolish) * Math.min(1f, dwell[i] / full), 0f, 1f);
            overall /= Lapping.SECTORS;
            int glint = (int) (0xC0 * Mth.clamp((overall - 0.5f) * 2f, 0f, 1f)) << 24 | 0xFFFFFF;
            if ((glint >>> 24) > 0)
                for (int k = 0; k < 14; k++)
                    g.fill(cx - 22 + k * 2, cy + 18 - k * 3, cx - 20 + k * 2, cy + 20 - k * 3, glint);
            // The tip's sweep: a fading trail of the grit pad's path, brightest at the head.
            for (int k = 0; k < trailLen; k++) {
                int at = Math.floorMod(trailAt - 1 - k, TRAIL);
                int a = (int) (0x80 * (1f - k / (float) TRAIL));
                g.fill(trailX[at] - 2, trailY[at] - 2, trailX[at] + 3, trailY[at] + 3, a << 24 | 0xD8C8A0);
            }
            dust.draw(g, partial);
            // The finish: a ring spreading from the middle, warm when rough and clear when true.
            if (flash >= 0) {
                int rr = 8 + flash * 4, a = (int) (0xC0 * (1f - flash / 14f));
                int col = flashBand >= 3 ? 0xCFF2FF : flashBand == 2 ? 0xB8D8E4 : flashBand == 1 ? 0xC8B890 : 0xA07858;
                g.fill(cx - rr, cy - rr, cx + rr, cy - rr + 1, a << 24 | col);
                g.fill(cx - rr, cy + rr, cx + rr, cy + rr + 1, a << 24 | col);
                g.fill(cx - rr, cy - rr, cx - rr + 1, cy + rr, a << 24 | col);
                g.fill(cx + rr, cy - rr, cx + rr + 1, cy + rr, a << 24 | col);
            }
            int hy = cy + RADIUS + 10;
            for (var l : hintLines) {
                g.drawString(font, l, px + MARGIN, hy, SKIN.dim(), false);
                hy += 9;
            }
        });
        // The grit pad: a speckled tan square, pressed (darker, larger) while the button is down.
        int half = down ? 3 : 2;
        g.fill(mx - half, my - half, mx + half + 1, my + half + 1, down ? 0xFFB8A27A : 0xFFD8C8A0);
        g.fill(mx - 1, my - 1, mx + 1, my + 1, 0xFF6E6048);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.Opening;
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

    static {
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
    private boolean down, sent;
    private int total, mouseX, mouseY, grind, px, py, cx, cy;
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
        if (!down || sent || !opening.settled() || total >= Lapping.MAX_TICKS)
            return;
        double dx = mouseX - cx, dy = mouseY - cy, r = Math.sqrt(dx * dx + dy * dy);
        if (r < RADIUS * 0.15 || r > RADIUS * 1.05)
            return;
        int sector = Mth.clamp((int) (Math.floorMod((long) Math.round(Math.atan2(dy, dx) * 1000), 6283L) / 6283.0 * Lapping.SECTORS), 0, Lapping.SECTORS - 1);
        dwell[sector]++;
        total++;
        // A grinding hiss, higher and quicker the more the grit bites.
        if (--grind <= 0) {
            grind = Math.max(3, Math.round(9 - 6 * bite));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GRINDSTONE_USE, 1.2f + 0.6f * bite, 0.25f));
        }
    }

    private void send() {
        if (sent)
            return;
        sent = true;
        if (total > 0) {
            java.util.List<Integer> samples = new java.util.ArrayList<>(Lapping.SECTORS);
            for (int d : dwell)
                samples.add(d);
            PacketDistributor.sendToServer(new LapFinishPayload(samples));
        }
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
            // The lens: a dark disc with a rim.
            SKIN.inset(g, cx - RADIUS - 4, cy - RADIUS - 4, 2 * RADIUS + 8, 2 * RADIUS + 8);
            for (int i = 0; i < RIM_DX.length; i++)
                g.fill(cx + RIM_DX[i], cy + RIM_DY[i], cx + RIM_DX[i] + 2, cy + RIM_DY[i] + 2, SKIN.dim());
            // Each sector's glint: rough grey brightening to clear glass as it is worked, from where the lens began.
            float fullTicks = Lapping.WORK_TICKS / Math.max(0.05f, bite) / Lapping.SECTORS;
            for (int i = 0; i < Lapping.SECTORS; i++) {
                float worked = Mth.clamp(startPolish + (1f - startPolish) * Math.min(1f, dwell[i] / fullTicks), 0f, 1f);
                int c = 0x50 + (int) (0xAF * worked);
                g.fill(cx + SEC_DX[i] - SQUARE / 2, cy + SEC_DY[i] - SQUARE / 2, cx + SEC_DX[i] + SQUARE / 2, cy + SEC_DY[i] + SQUARE / 2,
                        0xFF000000 | c << 16 | c << 8 | Math.min(0xFF, c + 0x10));
            }
            int hy = cy + RADIUS + 10;
            for (var l : hintLines) {
                g.drawString(font, l, px + MARGIN, hy, SKIN.dim(), false);
                hy += 9;
            }
        });
        g.fill(mx - 2, my - 2, mx + 3, my + 3, down ? 0xFFFFFFFF : 0xFFC0C0C0);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepCounter;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepWork;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.net.PrepareBeginPayload;
import io.github.soundgoodizerfan.feedback.net.PrepareFinishPayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Prep Table's cut, played in place over the counter's board and container zone: the piece as a slab, a knife that follows the pointer.
 * Left-click lays a cut, right-click lifts the nearest. The food's own figures change the stroke: fibre pulls a cut toward the grain, fat lets
 * the blade slide on, water makes it squirt and squish ({@link PrepWork#land}, the function the server grades with). Pieces are drawn between
 * the cuts, so an uneven cut looks uneven; there is no target and no number, and the word names only how finely it is cut, never how evenly
 * (the grade stays hidden while the piece lies on the board, {@code docs/gui/gui_bench.md}). Done sends the one packet and a short
 * flourish plays: no cloth, no music, no grade. Esc, or anything else that ends the play before Done, tells the server to let go of the piece.
 */
final class PrepCutPanel implements PiecePanel {

    private static final int BAR_H = 20, ICON = 36, FLOURISH = 18, STROKE = 6, BTN_W = 70, BTN_H = 14;
    private enum Phase { NONE, PLAY, REVEAL }

    private final PrepCounterScreen host;
    private final SceneFx fx = new SceneFx();
    private Phase phase = Phase.NONE;
    private ItemStack food = ItemStack.EMPTY;
    private Material.Food figures;
    private int rgb;
    private PrepWork.Edge edge = PrepWork.Edge.PLAIN;
    /** Where each stroke was aimed (what the server is sent) and where it landed, in placing order; {@code sorted} is the landed ones in line order. */
    private final int[] aimed = new int[ModularTuning.CUT_MAX_MARKS], landed = new int[ModularTuning.CUT_MAX_MARKS], sorted = new int[ModularTuning.CUT_MAX_MARKS];
    private int count, stroke, flourish, ticks, piece;
    /** Cutting a slice again minces it. */
    private boolean mince;
    private int wordFor = -1;
    private Component word;
    private List<FormattedCharSequence> hint = List.of();
    private int hintWidth = -1;

    PrepCutPanel(PrepCounterScreen host) {
        this.host = host;
    }

    @Override
    public boolean busy() {
        return phase != Phase.NONE;
    }

    /** The cell being cut while the panel is up, else -1. */
    @Override
    public int piece() {
        return phase == Phase.NONE ? -1 : piece;
    }

    /** Begin the cut of the piece on board cell {@code cell} and tell the server; false if it is not a food that can be cut. */
    boolean start(int cell) {
        if (phase != Phase.NONE)
            return false;
        var menu = host.menu();
        ItemStack stack = menu.piece(cell).copyWithCount(1);
        Optional<Material.Located> what = Material.find(ClientMaterials.on(host.level()), FoodCut.whole(stack));
        if (what.isEmpty() || what.get().material().get(MaterialFacets.FOOD).isEmpty() || !menu.preparable(host.level(), PrepCounter.KIND_CUT, cell))
            return false;
        PacketDistributor.sendToServer(new PrepareBeginPayload(menu.containerId, PrepCounter.KIND_CUT, cell));
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("prep counter: cut begins on cell {}", cell);
        food = stack;
        piece = cell;
        figures = what.get().material().get(MaterialFacets.FOOD).get();
        rgb = MaterialColors.of(what.get().id());
        edge = PrepWork.Edge.of(menu.hammer());
        count = 0;
        stroke = 0;
        ticks = 0;
        mince = FoodCut.of(stack) != null;
        wordFor = -1;
        fx.clear();
        phase = Phase.PLAY;
        return true;
    }

    @Override
    public void close() {
        if (phase == Phase.PLAY) {
            PacketDistributor.sendToServer(new PrepareBeginPayload(host.menu().containerId, PrepCounter.CANCEL, piece));
            io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("prep counter: cut on cell {} cancelled", piece);
        }
        phase = Phase.NONE;
    }

    // --- geometry ----------------------------------------------------------------------------------

    private int sx() { return host.sceneX(); }
    private int sy() { return host.sceneY(); }
    private int sw() { return host.sceneW(); }
    private int sh() { return host.sceneH(); }
    private int barW() { return sw() - 40; }
    private int barX() { return sx() + (sw() - barW()) / 2; }
    private int barY() { return sy() + 46; }
    private int boardX() { return barX() - 8; }
    private int boardY() { return sy() + 2; }
    private int boardW() { return barW() + 16; }
    private int boardH() { return barY() + BAR_H + 8 - boardY(); }
    private int doneX() { return sx() + sw() - BTN_W - 10; }
    private int doneY() { return sy() + sh() - BTN_H - 4; }

    private boolean overBar(double x, double y) {
        return x >= barX() - 6 && x <= barX() + barW() + 6 && y >= barY() - 34 && y <= barY() + BAR_H + 8;
    }

    private boolean overDone(double x, double y) {
        return x >= doneX() && x < doneX() + BTN_W && y >= doneY() && y < doneY() + BTN_H;
    }

    private int aim(double x) {
        return Mth.clamp(Math.round((float) (x - barX()) * PrepWork.LINE / barW()), 0, PrepWork.LINE);
    }

    private int at(int line) {
        return barX() + line * barW() / PrepWork.LINE;
    }

    // --- play --------------------------------------------------------------------------------------

    @Override
    public boolean click(double x, double y, int button) {
        if (phase == Phase.NONE)
            return false;
        if (phase != Phase.PLAY)
            return true;
        if (button == 0 && overDone(x, y)) {
            finish();
            return true;
        }
        if (!overBar(x, y))
            return true;
        if (button == 0 && count < ModularTuning.CUT_MAX_MARKS) {
            aimed[count] = aim(x);
            landed[count] = PrepWork.land(aimed[count], figures, edge);
            count++;
            stroke = STROKE;
            resort();
            float wet = figures.moisture();
            int squirt = Math.round(3 + wet * 12);
            fx.burst(at(landed[count - 1]), barY() + 4, squirt, 1.4f + wet, -Mth.HALF_PI, Mth.HALF_PI, 0.12f, 22, 2, lerp(rgb, 0xBFE4FF, wet * 0.7f));
            // A wetter food squishes lower; a drier one snaps higher.
            GuiSkin.play(SoundEvents.AXE_STRIP, 1.5f - wet * 0.5f + count * 0.03f);
            if (wet > 0.5f)
                GuiSkin.play(SoundEvents.SLIME_BLOCK_STEP, 1.6f - wet * 0.6f);
        } else if (button == 1 && count > 0) {
            int near = 0, line = aim(x);
            for (int i = 1; i < count; i++)
                if (Math.abs(landed[i] - line) < Math.abs(landed[near] - line))
                    near = i;
            System.arraycopy(aimed, near + 1, aimed, near, count - near - 1);
            System.arraycopy(landed, near + 1, landed, near, count - near - 1);
            count--;
            resort();
            GuiSkin.play(host.skin.click(), 0.8f);
        }
        return true;
    }

    private static int lerp(int a, int b, float t) {
        return GuiSkin.lerp(0xFF000000 | a, 0xFF000000 | b, t) & 0xFFFFFF;
    }

    /** Keep the landed cuts in line order. */
    private void resort() {
        System.arraycopy(landed, 0, sorted, 0, count);
        java.util.Arrays.sort(sorted, 0, count);
    }

    @Override
    public void tick() {
        if (phase == Phase.NONE)
            return;
        ticks++;
        if (stroke > 0)
            stroke--;
        fx.tick();
        if (phase == Phase.REVEAL && --flourish <= 0)
            phase = Phase.NONE;
    }

    /** Done: the one packet goes now and a short flourish plays. Nothing is judged out loud here: the piece keeps its grade to itself. */
    private void finish() {
        List<Integer> marks = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            marks.add(aimed[i]);
        PacketDistributor.sendToServer(new PrepareFinishPayload(host.menu().containerId, PrepCounter.KIND_CUT, marks, 0));
        io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("prep counter: cut on cell {} finished with {} marks", piece, count);
        phase = Phase.REVEAL;
        flourish = FLOURISH;
        GuiSkin.play(SoundEvents.WOOD_PLACE, 1.1f);
    }

    /** Esc before Done discards the cut and lets go of the piece; the counter stays open. */
    @Override
    public boolean key(int key, int scan, int modifiers) {
        if (phase == Phase.NONE)
            return false;
        if (key == InputConstants.KEY_ESCAPE) {
            close();
            return true;
        }
        return true;
    }

    // --- drawing -----------------------------------------------------------------------------------

    /** The pieces' left edge shift: they spread apart as the cuts go in, and wobble apart a little more at the flourish. */
    private float shift(int piece, int pieces) {
        float spread = 1.5f + 3f * Math.min(flourish, FLOURISH) / FLOURISH;
        return (piece - (pieces - 1) / 2f) * spread;
    }

    private float wobble(int piece, float partial) {
        return flourish > 0 ? Mth.sin((flourish - partial) * 0.9f + piece * 1.7f) * 3f * Math.min(flourish, FLOURISH) / FLOURISH : 0f;
    }

    @Override
    public void overlay(GuiGraphics g) {
        if (phase == Phase.NONE)
            return;
        float partial = host.partial();
        var font = host.font();
        var skin = host.skin;
        int sx = sx(), sy = sy(), sw = sw(), sh = sh();
        host.worktop(g, true);
        slab(g, partial);
        if (count != wordFor) {
            wordFor = count;
            word = count == 0 ? Component.translatable(mince ? "prep.feedback.cut.level.1" : "prep.feedback.cut.whole")
                    : mince ? Component.translatable("prep.feedback.cut.level.2") : Component.translatable("gui.feedback.prep_cut.pieces", count + 1);
        }
        g.drawString(font, word, boardX() + boardW() - 6 - font.width(word), boardY() + 6, PrepCounterScreen.WOOD_ACCENT, false);
        fx.draw(g, partial);
        if (phase == Phase.PLAY) {
            if (hintWidth != sw) {
                hintWidth = sw;
                hint = font.split(Component.translatable("gui.feedback.prep_cut.hint"), doneX() - sx - 22);
            }
            int hy = barY() + BAR_H + 10;
            for (var l : hint) {
                g.drawString(font, l, sx + 12, hy, PrepCounterScreen.WOOD_INK, false);
                hy += 9;
            }
            skin.plaque(g, doneX(), doneY(), BTN_W, BTN_H);
            Component done = Component.translatable("gui.feedback.prep_cut.done");
            g.drawString(font, done, doneX() + (BTN_W - font.width(done)) / 2, doneY() + 3, skin.accent(), false);
            double[] m = pointer();
            if (overBar(m[0], m[1]))
                knife(g, (int) m[0], partial);
        }
    }

    /** The pointer in GUI pixels, read from the window (the panels follow the real pointer, not a coordinate handed to them). */
    static double[] pointer() {
        var mc = Minecraft.getInstance();
        double x = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        double y = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
        return new double[] {x, y};
    }

    /** The big icon and the bar, each cut into the pieces the cuts make. */
    private void slab(GuiGraphics g, float partial) {
        int pieces = count + 1, iconX = sx() + (sw() - ICON) / 2, iconY = sy() + 6, barY = barY();
        int body = 0xFF000000 | rgb, edgeC = 0xFF000000 | lerp(rgb, 0, 0.45f), shine = 0xFF000000 | lerp(rgb, 0xFFFFFF, 0.35f);
        if (figures.fibre() > 0.05f) {
            int grain = (int) (figures.fibre() * 0x50) << 24 | 0xFFFFFF;
            for (int l = ModularTuning.CUT_GRAIN; l < PrepWork.LINE; l += ModularTuning.CUT_GRAIN)
                g.fill(at(l), barY + 2, at(l) + 1, barY + BAR_H - 2, grain);
        }
        for (int i = 0; i < pieces; i++) {
            int a = i == 0 ? 0 : sorted[i - 1], b = i == count ? PrepWork.LINE : sorted[i];
            float dx = shift(i, pieces);
            int dy = Math.round(wobble(i, partial));
            int x0 = Math.round(at(a) + dx), x1 = Math.round(at(b) + dx) - 1;
            if (x1 > x0) {
                g.fill(x0, barY + dy, x1, barY + BAR_H + dy, edgeC);
                g.fill(x0 + 1, barY + 1 + dy, x1 - 1, barY + BAR_H - 1 + dy, body);
                g.fill(x0 + 1, barY + 1 + dy, x1 - 1, barY + 3 + dy, shine);
            }
            int i0 = Math.round(iconX + a * ICON / (float) PrepWork.LINE + dx), i1 = Math.round(iconX + b * ICON / (float) PrepWork.LINE + dx);
            g.enableScissor(i0, iconY - 8, Math.max(i0, i1), iconY + ICON + 8);
            g.pose().pushPose();
            g.pose().translate(Math.round(dx), dy, 0);
            g.pose().translate(iconX, iconY, 0);
            g.pose().scale(ICON / 16f, ICON / 16f, 1f);
            g.renderItem(PrepCounterScreen.clean(food), 0, 0);
            g.pose().popPose();
            g.disableScissor();
        }
        for (int i = 0; i < count; i++)
            g.fill(at(landed[i]), barY - 3, at(landed[i]) + 1, barY + BAR_H + 3, host.skin.accent());
    }

    /** The knife at the pointer: dropping on a stroke, with a ghost tick where this stroke would land. */
    private void knife(GuiGraphics g, int mouseX, float partial) {
        var skin = host.skin;
        int barY = barY();
        int x = Mth.clamp(mouseX, barX(), barX() + barW());
        if (count < ModularTuning.CUT_MAX_MARKS) {
            int ghost = at(PrepWork.land(aim(x), figures, edge));
            g.fill(ghost, barY - 1, ghost + 1, barY + BAR_H + 1, skin.dim());
        }
        float p = stroke > 0 ? Mth.sin(Mth.PI * (1f - (stroke - partial) / STROKE)) : 0f;
        int tip = barY - 20 + Math.round(p * 22f);
        g.fill(x - 1, tip - 22, x + 2, tip, skin.ink());
        g.fill(x - 1, tip - 22, x, tip, skin.accent());
        g.fill(x - 4, tip - 31, x + 5, tip - 22, skin.dim());
    }
}

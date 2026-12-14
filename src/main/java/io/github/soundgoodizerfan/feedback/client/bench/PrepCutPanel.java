// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepWork;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.net.PrepareBeginPayload;
import io.github.soundgoodizerfan.feedback.net.PrepareFinishPayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Prep Table's cut, played in place on the bench's work area (it was its own screen): the food as a slab on a board, a knife that
 * follows the pointer. Left-click lays a cut, right-click lifts the nearest. The food's own figures change the stroke: fibre pulls a cut toward
 * the grain, fat lets the blade slide on, water makes it squirt and squish ({@link PrepWork#land}, the function the server grades with). Pieces
 * are drawn between the cuts, so an uneven cut looks uneven; there is no target and no number. Done sends the one packet at once and the grade is
 * known, but the board is covered with a cloth while the music of that grade plays, then lifted with the fanfare (click or Esc skips); Esc
 * before Done discards the cut and leaves the bench as it was.
 */
final class PrepCutPanel implements WorkPanel {

    private static final int BAR_W = 240, BAR_H = 24, ICON = 44, FLOURISH = 18, REVEAL_HOLD = 40, STROKE = 6, BTN_W = 80, BTN_H = 14;
    private enum Phase { NONE, PLAY, JUDGE, REVEAL }

    /** The cloth over the board while it is judged (screen-local colours: the cloth is the subject). */
    private static final int CLOTH = 0xFFEADFC8, CLOTH_CHECK = 0x60B04040;

    private final BenchScreen host;
    private final SceneFx fx = new SceneFx();
    private Phase phase = Phase.NONE;
    private ItemStack food = ItemStack.EMPTY;
    private Material.Food figures;
    private int rgb;
    private PrepWork.Edge edge = PrepWork.Edge.PLAIN;
    /** Where each stroke was aimed (what the server is sent) and where it landed, in placing order; {@code sorted} is the landed ones in line order. */
    private final int[] aimed = new int[ModularTuning.CUT_MAX_MARKS], landed = new int[ModularTuning.CUT_MAX_MARKS], sorted = new int[ModularTuning.CUT_MAX_MARKS];
    private int count, stroke, flourish, judge, ticks, revealTicks;
    private SimpleSoundInstance bgm;
    private FoodCut cut = new FoodCut(0, FoodCut.EVEN);
    private FoodCut wordFor;
    private Component word;
    private List<FormattedCharSequence> hint = List.of();
    private int hintWidth = -1;

    PrepCutPanel(BenchScreen host) {
        this.host = host;
    }

    @Override
    public boolean busy() {
        return phase != Phase.NONE;
    }

    /** Begin the cut of the food in the work slot and tell the server; false if it is not a food that can be cut. */
    boolean start() {
        if (phase != Phase.NONE)
            return false;
        var menu = host.menu();
        ItemStack stack = menu.work().copyWithCount(1);
        Optional<Material.Located> what = Material.find(ClientMaterials.on(host.level()), stack);
        if (what.isEmpty() || what.get().material().food().isEmpty())
            return false;
        PacketDistributor.sendToServer(new PrepareBeginPayload(menu.containerId, 0, -1));
        food = stack;
        figures = what.get().material().food().get();
        rgb = MaterialColors.of(what.get().id());
        edge = PrepWork.Edge.of(menu.hammer());
        count = 0;
        stroke = 0;
        ticks = 0;
        revealTicks = 0;
        cut = new FoodCut(0, FoodCut.EVEN);
        wordFor = null;
        fx.clear();
        phase = Phase.PLAY;
        return true;
    }

    /** The bench is closing: stop the music. */
    void close() {
        stopMusic();
        phase = Phase.NONE;
    }

    // --- geometry ----------------------------------------------------------------------------------

    private int sx() { return host.sceneX(); }
    private int sy() { return host.sceneY(); }
    private int sw() { return host.sceneW(); }
    private int sh() { return host.sceneH(); }
    private int barX() { return sx() + (sw() - BAR_W) / 2; }
    private int barY() { return sy() + 68; }
    private int boardX() { return barX() - 8; }
    private int boardY() { return sy() + 6; }
    private int boardW() { return BAR_W + 16; }
    private int boardH() { return barY() + BAR_H + 8 - boardY(); }
    private int doneX() { return sx() + (sw() - BTN_W) / 2; }
    private int doneY() { return sy() + sh() - BTN_H - 6; }

    private boolean overBar(double x, double y) {
        return x >= barX() - 6 && x <= barX() + BAR_W + 6 && y >= barY() - 34 && y <= barY() + BAR_H + 8;
    }

    private boolean overDone(double x, double y) {
        return x >= doneX() && x < doneX() + BTN_W && y >= doneY() && y < doneY() + BTN_H;
    }

    private int aim(double x) {
        return Mth.clamp(Math.round((float) (x - barX()) * PrepWork.LINE / BAR_W), 0, PrepWork.LINE);
    }

    private int at(int line) {
        return barX() + line * BAR_W / PrepWork.LINE;
    }

    // --- play --------------------------------------------------------------------------------------

    @Override
    public boolean click(double x, double y, int button) {
        if (phase == Phase.NONE)
            return false;
        if (phase == Phase.JUDGE) {
            reveal();
            return true;
        }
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

    /** Keep the landed cuts in line order, and grade them the way the server will. */
    private void resort() {
        System.arraycopy(landed, 0, sorted, 0, count);
        java.util.Arrays.sort(sorted, 0, count);
        cut = PrepWork.cut(landed, count);
    }

    @Override
    public void tick() {
        if (phase == Phase.NONE)
            return;
        ticks++;
        if (stroke > 0)
            stroke--;
        fx.tick();
        if (phase == Phase.JUDGE && --judge <= 0)
            reveal();
        else if (phase == Phase.REVEAL) {
            revealTicks++;
            if (--flourish <= 0)
                phase = Phase.NONE;
        }
    }

    /**
     * Done: the one packet goes now and the grade is known, but the player is not told yet. The music of that grade plays while the board is
     * covered; a whole food (no cuts) has nothing to judge.
     */
    private void finish() {
        List<Integer> marks = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            marks.add(aimed[i]);
        PacketDistributor.sendToServer(new PrepareFinishPayload(host.menu().containerId, 0, marks, 0));
        if (cut.level() == 0) {
            phase = Phase.REVEAL;
            flourish = FLOURISH;
            GuiSkin.play(SoundEvents.WOOD_PLACE, 1.1f);
            return;
        }
        phase = Phase.JUDGE;
        judge = PrepWork.JUDGE_TICKS[cut.grade()];
        bgm = SimpleSoundInstance.forUI(cut.grade() == FoodCut.EVEN ? FSounds.COOKING_BGM_GREAT.get()
                : cut.grade() == FoodCut.MIXED ? FSounds.COOKING_BGM_SUCCESS.get() : FSounds.COOKING_BGM_FAIL.get(), 1f);
        Minecraft.getInstance().getSoundManager().play(bgm);
    }

    /** The cloth comes off: the fanfare and the pieces' wobble. */
    private void reveal() {
        if (phase != Phase.JUDGE)
            return;
        phase = Phase.REVEAL;
        flourish = REVEAL_HOLD;
        revealTicks = 0;
        stopMusic();
        GuiSkin.play(cut.grade() == FoodCut.RAGGED ? FSounds.COOKING_FANFARE_FAIL.get() : FSounds.COOKING_FANFARE_SUCCESS.get(), 1f);
        if (cut.grade() == FoodCut.EVEN) {
            GuiSkin.play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
            fx.burst(sx() + sw() / 2f, barY() - 20, 14, 2.4f, -Mth.HALF_PI, Mth.PI, 0.08f, 26, 2, 0xFFF0A0);
        } else if (cut.grade() == FoodCut.RAGGED) {
            GuiSkin.play(SoundEvents.WOOD_PLACE, 0.6f);
            GuiSkin.play(SoundEvents.SLIME_BLOCK_FALL, 0.7f);
        } else
            GuiSkin.play(SoundEvents.WOOD_PLACE, 1.1f);
    }

    private void stopMusic() {
        if (bgm != null)
            Minecraft.getInstance().getSoundManager().stop(bgm);
        bgm = null;
    }

    /** Esc while judging skips to the result, after the result it leaves, before Done it discards; always keeps the bench open. */
    @Override
    public boolean key(int key, int scan, int modifiers) {
        if (phase == Phase.NONE)
            return false;
        if (key == InputConstants.KEY_ESCAPE) {
            if (phase == Phase.JUDGE)
                reveal();
            else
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
        skin.inset(g, sx, sy, sw, sh);
        skin.inset(g, boardX(), boardY(), boardW(), boardH());
        slab(g, partial);
        if (cut != wordFor) {
            wordFor = cut;
            word = cut.level() == 0 ? Component.translatable("prep.feedback.cut.whole") : PartBenchMenu.cutName(cut);
        }
        if (phase != Phase.JUDGE)
            g.drawString(font, word, sx + sw - 8 - font.width(word), sy + 8, cut.level() > 0 && cut.grade() == FoodCut.RAGGED ? skin.warn() : skin.accent(), false);
        cloth(g, partial);
        plating(g, partial);
        fx.draw(g, partial);
        if (phase == Phase.PLAY) {
            if (hintWidth != sw) {
                hintWidth = sw;
                hint = font.split(Component.translatable("gui.feedback.prep_cut.hint"), sw - 24);
            }
            int hy = barY() + BAR_H + 14;
            for (var l : hint) {
                g.drawString(font, l, sx + 12, hy, skin.dim(), false);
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

    private static double[] pointer() {
        var mc = Minecraft.getInstance();
        double x = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        double y = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
        return new double[] {x, y};
    }

    /** The plating: when the cloth is off the room dims to one lamp over the board, warm and steady for a good cut, a flickering weak one for a ragged cut. */
    private void plating(GuiGraphics g, float partial) {
        if (phase != Phase.REVEAL || ClientSettings.reduceMotion())
            return;
        float ease = Mth.clamp((revealTicks + partial) / 8f, 0f, 1f);
        int bx = boardX(), by = boardY(), bw = boardW(), bh = boardH();
        float lamp = cut.grade() == FoodCut.RAGGED ? 0.45f + 0.25f * Mth.sin((ticks + partial) * 1.7f) : cut.grade() == FoodCut.EVEN ? 1f : 0.75f;
        int dark = (int) (0x70 * ease) << 24;
        int sx = sx(), sy = sy(), sw = sw(), sh = sh();
        g.fill(sx, sy, sx + sw, by, dark);
        g.fill(sx, by + bh, sx + sw, sy + sh, dark);
        g.fill(sx, by, bx, by + bh, dark);
        g.fill(bx + bw, by, sx + sw, by + bh, dark);
        g.fillGradient(bx, by, bx + bw, by + bh / 2, (int) (0x38 * ease * lamp) << 24 | 0xFFD890, 0x00FFD890);
    }

    /** The cloth over the board while it is judged, bulging with the music, then whipped off upward as the result is shown. */
    private void cloth(GuiGraphics g, float partial) {
        if (phase == Phase.PLAY)
            return;
        var font = host.font();
        int x0 = boardX(), y0 = boardY(), w = boardW(), h = boardH();
        int lift = phase == Phase.REVEAL ? (REVEAL_HOLD - flourish) * 8 : 0;
        if (lift >= h)
            return;
        int bulge = phase == Phase.JUDGE ? Math.round(Mth.sin((ticks + partial) * 0.7f) * (1f + (1f - judge / (float) PrepWork.JUDGE_TICKS[cut.grade()]) * 2f)) : 0;
        int top = y0 - lift;
        g.enableScissor(x0, y0, x0 + w, y0 + h);
        g.fill(x0 + bulge, top, x0 + w + bulge, top + h, CLOTH);
        for (int x = 0; x < w; x += 16)
            g.fill(x0 + bulge + x, top, x0 + bulge + x + 8, top + h, CLOTH_CHECK);
        for (int y = 0; y < h; y += 16)
            g.fill(x0 + bulge, top + y, x0 + bulge + w, top + y + 8, CLOTH_CHECK);
        if (phase == Phase.JUDGE) {
            Component wait = Component.translatable("gui.feedback.prep_pour.judging");
            g.fill(x0 + w / 2 - font.width(wait) / 2 - 4 + bulge, top + h / 2 - 7, x0 + w / 2 + font.width(wait) / 2 + 4 + bulge, top + h / 2 + 7, CLOTH);
            g.drawString(font, wait, x0 + w / 2 - font.width(wait) / 2 + bulge, top + h / 2 - 4, host.skin.ink(), false);
        }
        g.disableScissor();
    }

    /** The big icon and the bar, each cut into the pieces the cuts make. */
    private void slab(GuiGraphics g, float partial) {
        int pieces = count + 1, iconX = sx() + (sw() - ICON) / 2, iconY = sy() + 12, barY = barY();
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
            g.renderItem(food, 0, 0);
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
        int x = Mth.clamp(mouseX, barX(), barX() + BAR_W);
        if (count < ModularTuning.CUT_MAX_MARKS) {
            int ghost = at(PrepWork.land(aim(x), figures, edge));
            g.fill(ghost, barY - 1, ghost + 1, barY + BAR_H + 1, skin.dim());
        }
        float p = stroke > 0 ? Mth.sin(Mth.PI * (1f - (stroke - partial) / STROKE)) : 0f;
        int tip = barY - 26 + Math.round(p * 28f);
        g.fill(x - 1, tip - 22, x + 2, tip, skin.ink());
        g.fill(x - 1, tip - 22, x, tip, skin.accent());
        g.fill(x - 4, tip - 31, x + 5, tip - 22, skin.dim());
    }
}

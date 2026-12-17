// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Specks;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.prep.Kneading;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepCounter;
import io.github.soundgoodizerfan.feedback.modular.type.MaterialColors;
import io.github.soundgoodizerfan.feedback.net.PrepareBeginPayload;
import io.github.soundgoodizerfan.feedback.net.PrepareFinishPayload;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Prep Table's knead, played in place over the counter's board and container zone on a board piece ({@code docs/specs/feedback_food_spec.md}
 * 6, "pressure and rest"): the dough drawn big, a palm that follows the pointer. Hold the left button to press (lower is harder); pressing builds
 * gluten but tires the dough, and only rest lets it relax, so the game is when to push and when to wait. The dough's own figures set the feel
 * ({@link Kneading}, the server's own function): water makes it sticky (it lags the hand, oozes back, and gluten comes slowly), a drier dough
 * tears at a lower tension and bounces back quick, fibre tenses it faster and rests slower, fat slackens it. The picture is the only readout: the
 * dough smooths and glosses as gluten builds, reddens and shakes as it tenses, and cracks when it tears; there is no number. One packet of press
 * samples when Done is pressed, the time is up or the dough has been left alone ({@link ModularTuning#KNEAD_IDLE_TICKS}), then a short flourish:
 * no cloth, no music and no grade, because a piece on the board keeps its grade to itself until it goes back to the inventory or is served.
 * Esc, or anything else that ends the play before Done, tells the server to let go of the piece.
 */
final class KneadPanel implements PiecePanel {

    private static final int COLS = 44, RX = 44, RY = 26, FLOURISH = 18, BTN_W = 70, BTN_H = 14;
    private enum Phase { NONE, PLAY, REVEAL }

    /** Screen-local colours: the dough, the flour and the hand are the subject of this panel, not the skin's. */
    private static final int FLOUR = 0xF4EFE0, TENSE = 0xC8503C, SKIN_TONE = 0xFFE0B090;
    /** The dough's silhouette: height of each column as a share of its full height (an ellipse). */
    private static final float[] PROFILE = new float[COLS];
    /** Tear cracks as three points each, in shares of the dough's half width and height. */
    private static final float[][] CRACKS = {
            {-0.5f, -0.2f, -0.3f, 0.05f, -0.4f, 0.3f}, {0.3f, -0.4f, 0.45f, -0.1f, 0.3f, 0.2f}, {-0.1f, -0.5f, 0.05f, -0.25f, -0.05f, 0.0f},
            {0.6f, 0.1f, 0.4f, 0.3f, 0.5f, 0.45f}, {-0.7f, 0.15f, -0.55f, 0.35f, -0.35f, 0.45f}};
    /** Glossy highlights: where on the dough, and how wide a share of it. */
    private static final float[][] GLOSS = {{-0.45f, -0.5f, 0.35f}, {0.05f, -0.65f, 0.3f}, {0.45f, -0.3f, 0.25f}};
    /** Dry crumbs: where on the dough they sit. */
    private static final float[][] CRUMBS = {{-0.7f, 0f}, {-0.5f, -0.4f}, {-0.3f, 0.3f}, {-0.1f, -0.1f}, {0.1f, 0.4f}, {0.3f, -0.45f}, {0.5f, 0.1f},
            {0.7f, -0.1f}, {-0.6f, 0.4f}, {0.2f, 0.0f}, {-0.2f, -0.55f}, {0.6f, 0.35f}};

    static {
        for (int i = 0; i < COLS; i++) {
            float u = -1f + (i + 0.5f) * 2f / COLS;
            PROFILE[i] = (float) Math.sqrt(1f - u * u);
        }
    }

    private final PrepCounterScreen host;
    private Specks specks = new Specks(64);
    private final int[] tops = new int[COLS], bots = new int[COLS];
    /** One press sample per {@link ModularTuning#KNEAD_STEP_TICKS} ticks, the very ints the server is sent. */
    private final int[] samples = new int[ModularTuning.KNEAD_MAX_SAMPLES];
    private Phase phase = Phase.NONE;
    private Kneading run;
    private int rgb, piece, count, ticks, flourish, idle, squeakGap, wasTearing, mouseX, mouseY;
    private float stick, follow, spring, damp, depth, squash, squashV;
    private boolean pressing, tense, worked;
    private List<FormattedCharSequence> hint = List.of();
    private int hintWidth = -1;

    KneadPanel(PrepCounterScreen host) {
        this.host = host;
    }

    @Override
    public boolean busy() {
        return phase != Phase.NONE;
    }

    @Override
    public int piece() {
        return phase == Phase.NONE ? -1 : piece;
    }

    /** Begin kneading the piece on board cell {@code cell} and tell the server; false if it is not a dough that can be kneaded. */
    boolean start(int cell) {
        if (phase != Phase.NONE)
            return false;
        var menu = host.menu();
        ItemStack stack = menu.piece(cell).copyWithCount(1);
        Optional<Material.Located> what = Material.find(ClientMaterials.on(host.level()), stack);
        if (what.isEmpty() || what.get().material().get(MaterialFacets.FOOD).isEmpty() || !menu.preparable(host.level(), PrepCounter.KIND_KNEAD, cell))
            return false;
        Material.Food figures = what.get().material().get(MaterialFacets.FOOD).get();
        PacketDistributor.sendToServer(new PrepareBeginPayload(menu.containerId, PrepCounter.KIND_KNEAD, cell));
        Feedback.LOGGER.debug("prep counter: knead begins on cell {}", cell);
        piece = cell;
        rgb = MaterialColors.of(what.get().id());
        run = new Kneading(figures);
        stick = Mth.clamp(figures.moisture(), 0f, 1f);
        // A wet dough lags the hand and oozes back slowly (heavy damping); a dry one follows at once and bounces.
        follow = Kneading.follow(figures.moisture());
        spring = Mth.lerp(stick, 0.35f, 0.15f);
        damp = Mth.lerp(stick, 0.18f, 0.45f);
        count = 0;
        ticks = 0;
        idle = 0;
        depth = squash = squashV = 0f;
        pressing = tense = worked = false;
        squeakGap = wasTearing = 0;
        specks = new Specks(64);
        phase = Phase.PLAY;
        return true;
    }

    @Override
    public void close() {
        if (phase == Phase.PLAY) {
            PacketDistributor.sendToServer(new PrepareBeginPayload(host.menu().containerId, PrepCounter.CANCEL, piece));
            Feedback.LOGGER.debug("prep counter: knead on cell {} cancelled", piece);
        }
        pressing = false;
        phase = Phase.NONE;
    }

    // --- geometry ----------------------------------------------------------------------------------

    private int sx() { return host.sceneX(); }
    private int sy() { return host.sceneY(); }
    private int sw() { return host.sceneW(); }
    private int sh() { return host.sceneH(); }
    private int cx() { return sx() + sw() / 2; }
    private int cy() { return sy() + 62; }
    private int doneX() { return sx() + sw() - BTN_W - 10; }
    private int doneY() { return sy() + sh() - BTN_H - 4; }

    private boolean overDone(double x, double y) {
        return x >= doneX() && x < doneX() + BTN_W && y >= doneY() && y < doneY() + BTN_H;
    }

    private boolean overDough(double x, double y) {
        return x >= sx() + 4 && x <= sx() + sw() - 4 && y >= sy() + 4 && y <= doneY() - 2;
    }

    /** How hard the hand presses now: the pointer's height over the dough, light at the top to full at the bottom. */
    private float target() {
        return Mth.clamp((mouseY - (sy() + 14f)) / 60f, 0.15f, 1f);
    }

    // --- play --------------------------------------------------------------------------------------

    @Override
    public boolean click(double x, double y, int button) {
        if (phase == Phase.NONE)
            return false;
        if (phase != Phase.PLAY)
            return true;
        if (button == 0 && overDone(x, y)) {
            lock();
            return true;
        }
        if (button == 0 && overDough(x, y)) {
            pressing = true;
            if (depth < 0.15f)
                slap();
        }
        return true;
    }

    @Override
    public boolean release(double x, double y, int button) {
        if (button == 0 && pressing) {
            pressing = false;
            return true;
        }
        return false;
    }

    /** The palm lands: a slap pitched by how sticky the dough is (wet is low and wet-sounding), and flour thrown off a dry one. */
    private void slap() {
        GuiSkin.play(SoundEvents.SLIME_BLOCK_PLACE, 1.5f - stick * 0.8f);
        GuiSkin.play(SoundEvents.WOOL_PLACE, 1.2f - stick * 0.4f);
        int puff = Math.round(2 + (1f - stick) * 9f);
        specks.burst(Mth.clamp(mouseX, cx() - RX, cx() + RX), cy() - RY + 4, puff, 2.2f, 2.6f, FLOUR, 24, 2);
    }

    @Override
    public void tick() {
        if (phase == Phase.NONE)
            return;
        double[] m = PrepCutPanel.pointer();
        mouseX = (int) m[0];
        mouseY = (int) m[1];
        ticks++;
        boolean playing = phase == Phase.PLAY;
        float aim = playing && pressing ? target() : 0f;
        float before = depth;
        depth += (aim - depth) * follow;
        if (Math.abs(aim - depth) < 0.01f)
            depth = aim;
        squashV = (squashV + (depth - squash) * spring) * (1f - damp);
        squash += squashV;
        if (playing) {
            if ((ticks & 1) == 0 && count < samples.length) {
                samples[count] = Math.round(depth * 100f);
                run.push(samples[count++]);
            }
            if (depth > 0.5f && --squeakGap <= 0) {
                squeakGap = 7;
                GuiSkin.play(SoundEvents.SLIME_BLOCK_STEP, 1.3f - stick * 0.7f);
            }
            // A sticky dough peels away from the palm as it lets go.
            if (before > 0.4f && depth < before - 0.05f && stick > 0.45f)
                GuiSkin.play(SoundEvents.HONEY_BLOCK_SLIDE, 1.1f - stick * 0.5f);
            if (run.tearing()) {
                if (wasTearing++ % 8 == 0) {
                    GuiSkin.play(SoundEvents.SHEEP_SHEAR, 1.7f);
                    specks.burst(cx() + (ticks % 5 - 2) * 14, cy(), 3, 1.6f, 1.8f, rgb, 20, 2);
                }
            } else
                wasTearing = 0;
            // Rested again after being worked hard: a soft tone that it will take work.
            float ratio = run.tension() / run.tearAt();
            if (ratio > 0.6f)
                tense = true;
            else if (tense && run.tension() <= ModularTuning.KNEAD_RELAXED) {
                tense = false;
                GuiSkin.play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f);
            }
            // Hands off the dough for a while: it is finished, as if Done was pressed.
            worked |= pressing;
            idle = pressing || !worked ? 0 : idle + 1;
            if (count >= samples.length || idle >= ModularTuning.KNEAD_IDLE_TICKS)
                lock();
        }
        specks.tick(0.16f);
        if (phase == Phase.REVEAL && --flourish <= 0)
            phase = Phase.NONE;
    }

    /** Done: the one packet goes now and a short flourish plays. Nothing is judged out loud here: the dough keeps its grade to itself. */
    private void lock() {
        if (phase != Phase.PLAY || count < ModularTuning.KNEAD_MIN_SAMPLES)
            return;
        pressing = false;
        List<Integer> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            out.add(samples[i]);
        PacketDistributor.sendToServer(new PrepareFinishPayload(host.menu().containerId, PrepCounter.KIND_KNEAD, out, 0));
        Feedback.LOGGER.debug("prep counter: knead on cell {} finished with {} samples", piece, count);
        phase = Phase.REVEAL;
        flourish = FLOURISH;
        GuiSkin.play(SoundEvents.WOOL_PLACE, 1.1f);
    }

    /** Esc before Done discards the knead and lets go of the piece; the counter stays open. */
    @Override
    public boolean key(int key, int scan, int modifiers) {
        if (phase == Phase.NONE)
            return false;
        if (key == InputConstants.KEY_ESCAPE)
            close();
        return true;
    }

    // --- drawing -----------------------------------------------------------------------------------

    @Override
    public void overlay(GuiGraphics g) {
        if (phase == Phase.NONE)
            return;
        float partial = host.partial();
        var font = host.font();
        var skin = host.skin;
        int sx = sx(), sy = sy(), sw = sw(), sh = sh();
        host.worktop(g, true);
        dough(g, partial);
        if (phase == Phase.PLAY)
            palm(g);
        if (hintWidth != sw) {
            hintWidth = sw;
            hint = font.split(Component.translatable("gui.feedback.prep_knead.hint"), 76);
        }
        int hy = sy + 6;
        for (var l : hint) {
            g.drawString(font, l, sx + 8, hy, PrepCounterScreen.WOOD_INK, false);
            hy += 9;
        }
        Component word = Component.translatable("gui.feedback.prep_counter.work.kneaded");
        if (phase == Phase.REVEAL)
            g.drawString(font, word, sx + sw - 8 - font.width(word), sy + 6, PrepCounterScreen.WOOD_ACCENT, false);
        // The time left, as the one bar: the session has a length, the dough has no meter.
        skin.bar(g, sx + 8, doneY() + BTN_H / 2 - 2, doneX() - sx - 18, 4, count / (float) samples.length, -1f);
        if (phase == Phase.PLAY) {
            skin.plaque(g, doneX(), doneY(), BTN_W, BTN_H);
            Component done = Component.translatable("gui.feedback.prep_cut.done");
            boolean ready = count >= ModularTuning.KNEAD_MIN_SAMPLES;
            g.drawString(font, done, doneX() + (BTN_W - font.width(done)) / 2, doneY() + 3, ready ? skin.accent() : skin.dim(), false);
        }
        specks.draw(g, partial);
    }

    /** The dough as a row of columns: it squashes wide and low as it is pressed and rebounds on a spring, glosses with gluten, reddens and shakes with tension, and cracks when it tears. */
    private void dough(GuiGraphics g, float partial) {
        int cx = cx(), cy = cy();
        float sq = Mth.clamp(squash + squashV * partial, -0.3f, 1.3f);
        float r = RX * (1f + 0.35f * sq), h = RY * (1f - 0.5f * sq);
        float tear = run.tension() / run.tearAt();
        float shake = Math.max(0f, tear - 0.6f);
        int sx = Math.round(Mth.sin((ticks + partial) * 1.9f) * shake * 5f);
        float lift = stick * Math.max(0f, -squashV) * 40f;
        int body = 0xFF000000 | GuiSkin.lerp(0xFF000000 | rgb, 0xFF000000 | TENSE, Mth.clamp(tear * 0.55f, 0f, 0.6f)) & 0xFFFFFF;
        int dark = GuiSkin.lerp(body, 0xFF000000, 0.5f), shade = GuiSkin.lerp(body, 0xFF000000, 0.18f);
        for (int i = 0; i < COLS; i++) {
            float u = -1f + (i + 0.5f) * 2f / COLS;
            float bump = lift * (1f - Math.abs(u)) * (1f - Math.abs(u));
            tops[i] = cy - Math.round(h * PROFILE[i] + bump);
            bots[i] = cy + Math.round(h * PROFILE[i] * 0.6f);
        }
        for (int i = 0; i < COLS; i++)
            g.fill(cx + sx + Math.round((-1f + i * 2f / COLS) * r) - 1, tops[i] - 1, cx + sx + Math.round((-1f + (i + 1) * 2f / COLS) * r) + 1, bots[i] + 1, dark);
        for (int i = 0; i < COLS; i++) {
            int x0 = cx + sx + Math.round((-1f + i * 2f / COLS) * r), x1 = cx + sx + Math.round((-1f + (i + 1) * 2f / COLS) * r);
            g.fill(x0, tops[i], x1, bots[i], body);
            g.fill(x0, bots[i] - Math.max(2, (bots[i] - tops[i]) / 4), x1, bots[i], shade);
        }
        // Gloss rises with the gluten: a smooth dough shines.
        float gloss = Mth.clamp((run.gluten() - 0.3f) / 0.6f, 0f, 1f);
        if (gloss > 0f) {
            int hi = (int) (gloss * 150f) << 24 | 0xFFFFFF;
            for (float[] b : GLOSS) {
                int w = Math.max(3, Math.round(r * b[2])), bx = cx + sx + Math.round(b[0] * r), by = cy + Math.round(b[1] * h);
                g.fill(bx - w / 2, by, bx + w / 2, by + 2, hi);
                g.fill(bx - w / 3, by + 2, bx + w / 3, by + 3, hi);
            }
        }
        // A dry, unworked dough is flaky: crumbs sit on it until the gluten holds it together.
        int crumbs = Math.round(CRUMBS.length * Mth.clamp(1f - run.gluten() / 0.6f, 0f, 1f) * Mth.clamp(1.4f - stick, 0f, 1f));
        for (int i = 0; i < crumbs; i++)
            g.fill(cx + sx + Math.round(CRUMBS[i][0] * r), cy + Math.round(CRUMBS[i][1] * h), cx + sx + Math.round(CRUMBS[i][0] * r) + 2,
                    cy + Math.round(CRUMBS[i][1] * h) + 1, 0xC0000000 | FLOUR);
        // Cracks: fine ones as it nears its limit, more as it is overworked.
        int cracks = run.over() > 0f ? Math.min(CRACKS.length, 2 + (int) (run.over() / ModularTuning.KNEAD_TOUGH_OVER * 3f)) : tear > 0.8f ? 2 : 0;
        for (int i = 0; i < cracks; i++) {
            float[] c = CRACKS[i];
            int shade2 = i < 2 && run.over() <= 0f ? 0x80300A00 : 0xFF300A00;
            GuiStyle.line(g, cx + sx + Math.round(c[0] * r), cy + Math.round(c[1] * h), cx + sx + Math.round(c[2] * r), cy + Math.round(c[3] * h), shade2);
            GuiStyle.line(g, cx + sx + Math.round(c[2] * r), cy + Math.round(c[3] * h), cx + sx + Math.round(c[4] * r), cy + Math.round(c[5] * h), shade2);
        }
    }

    /** The hand: a palm over the dough that follows the pointer sideways and sinks as it presses. */
    private void palm(GuiGraphics g) {
        int cx = cx(), cy = cy();
        float sq = Mth.clamp(squash, -0.3f, 1.3f);
        float r = RX * (1f + 0.35f * sq), h = RY * (1f - 0.5f * sq);
        int x = Mth.clamp(mouseX, Math.round(cx - r * 0.8f), Math.round(cx + r * 0.8f));
        int col = Mth.clamp(Math.round((x - cx) / r * COLS / 2f + COLS / 2f), 0, COLS - 1);
        int onTop = cy - Math.round(h * PROFILE[col]) - 1, hover = cy - RY - 14;
        float press = Mth.clamp(depth * 5f, 0f, 1f);
        int bottom = Math.round(Mth.lerp(press, hover, onTop));
        g.fill(x - 15, bottom - 9, x + 15, bottom, host.skin.ink());
        g.fill(x - 14, bottom - 8, x + 14, bottom - 1, SKIN_TONE);
        for (int f = -3; f <= 3; f += 2)
            g.fill(x + f * 4 - 1, bottom - 13, x + f * 4 + 2, bottom - 9, SKIN_TONE);
    }
}

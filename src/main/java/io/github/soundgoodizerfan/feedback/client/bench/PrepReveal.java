// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepCounter;
import io.github.soundgoodizerfan.feedback.modular.prep.PrepWork;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FoodKnead;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The reveal played over the dish when it is served: a cloth over the container zone, one piece of music for how the work went, the fanfare as
 * the cloth comes off, then a word for every piece that was worked (what each said it was: the cut and the knead, grade and all). It is built
 * from a snapshot of the plated foods taken when the player pressed Serve (the plate is empty by the time the server answers), and a click or Esc
 * skips to the end. A dish with no worked piece has nothing to judge and gets no reveal.
 */
final class PrepReveal {

    private static final int HOLD = 70, LIFT = 28;
    /** The cloth (screen-local colours: the cloth is the subject). */
    private static final int CLOTH = 0xFFEADFC8, CLOTH_CHECK = 0x60B04040;

    private enum Phase { CLOTH, WORDS, DONE }

    private Phase phase = Phase.DONE;
    private int tier, judge, ticks, lampTicks, page, pages = 1;
    private boolean burstDue;
    private final SceneFx fx = new SceneFx();
    /** What each worked piece said: its name (null when the dish is the subject and the sheet names it) and its word. */
    private final List<Component[]> words = new ArrayList<>();
    private SimpleSoundInstance music;

    /** Whether this snapshot has anything worked in it, so a reveal is worth playing. */
    static boolean worth(List<ItemStack> plated) {
        for (ItemStack s : plated)
            if (PrepCounter.word(s) != null)
                return true;
        return false;
    }

    boolean active() {
        return phase != Phase.DONE;
    }

    /** Whether the cloth is still over the dish: nothing that names it may show yet. */
    boolean covered() {
        return phase == Phase.CLOTH;
    }

    /** How the work went, 0 best to 2 worst: the worst of every worked piece's cut and knead. */
    private static int tierOf(List<ItemStack> plated) {
        int worst = 0;
        for (ItemStack s : plated) {
            FoodCut cut = s.get(FDataComponents.FOOD_CUT.get());
            if (cut != null && cut.level() > 0)
                worst = Math.max(worst, cut.grade());
            FoodKnead knead = s.get(FDataComponents.FOOD_KNEAD.get());
            if (knead != null)
                worst = Math.max(worst, knead.grade() == FoodKnead.GLOSSY ? 0 : knead.grade() == FoodKnead.GOOD ? 1 : 2);
        }
        return worst;
    }

    void start(List<ItemStack> plated) {
        stop();
        words.clear();
        for (ItemStack s : plated) {
            Component word = PrepCounter.word(s);
            if (word != null)
                words.add(new Component[] { s.getHoverName(), word });
        }
        if (words.isEmpty())
            return;
        begin(tierOf(plated), PrepWork.JUDGE_TICKS[tierOf(plated)]);
        Feedback.LOGGER.debug("prep counter: reveal starts, {} worked pieces, tier {}", words.size(), tier);
    }

    /** The reveal of a finish: its one word under the cloth, the music and the fanfare of how the pour went ({@code pourClass}, {@link PrepWork#CLEAN} to {@link PrepWork#LIGHT}). */
    void startPour(int pourClass, Component word) {
        stop();
        words.clear();
        words.add(new Component[] { null, word });
        begin(Math.min(pourClass, 2), PrepWork.JUDGE_TICKS[pourClass]);
        Feedback.LOGGER.debug("prep counter: finish reveal starts, class {}, tier {}", pourClass, tier);
    }

    /** The cloth goes over the zone for {@code judgeTicks} with the music of {@code tier} (0 best to 2 worst). */
    private void begin(int tier, int judgeTicks) {
        this.tier = tier;
        ticks = 0;
        judge = judgeTicks;
        phase = Phase.CLOTH;
        music = SimpleSoundInstance.forUI(tier == 0 ? FSounds.COOKING_BGM_GREAT.get() : tier == 1 ? FSounds.COOKING_BGM_SUCCESS.get() : FSounds.COOKING_BGM_FAIL.get(), 1f);
        Minecraft.getInstance().getSoundManager().play(music);
    }

    void tick() {
        if (phase == Phase.DONE)
            return;
        ticks++;
        if (phase == Phase.WORDS) {
            lampTicks++;
            fx.tick();
        }
        if (phase == Phase.CLOTH && --judge <= 0)
            lift();
        else if (phase == Phase.WORDS && ticks > HOLD)
            nextPage();
    }

    /** The cloth comes off: the fanfare, and the words begin. */
    private void lift() {
        stopMusic();
        phase = Phase.WORDS;
        page = 0;
        pages = 1;
        ticks = 0;
        lampTicks = 0;
        burstDue = tier == 0;
        fx.clear();
        // What the old cut said when the cloth came off, by how it went: a good one chimes (above), a middling one sets down, a ragged one thuds.
        if (tier == 1)
            GuiSkin.play(SoundEvents.WOOD_PLACE, 1.1f);
        else if (tier == 2) {
            GuiSkin.play(SoundEvents.WOOD_PLACE, 0.6f);
            GuiSkin.play(SoundEvents.SLIME_BLOCK_FALL, 0.7f);
        }
        GuiSkin.play(tier == 2 ? FSounds.COOKING_FANFARE_FAIL.get() : FSounds.COOKING_FANFARE_SUCCESS.get(), 1f);
        if (tier == 0)
            GuiSkin.play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
    }

    /** A click or Esc: the cloth comes off at once, and a second one ends it. */
    void skip() {
        if (phase == Phase.CLOTH)
            lift();
        else if (phase == Phase.WORDS)
            nextPage();
    }

    /** The next page of words, or the end after the last. */
    private void nextPage() {
        if (page + 1 < pages) {
            page++;
            ticks = 0;
        } else
            end();
    }

    private void end() {
        stop();
    }

    /** Stop the music and drop the reveal (the screen is closing, or it is over). */
    void stop() {
        if (phase != Phase.DONE)
            Feedback.LOGGER.debug("prep counter: reveal stops");
        stopMusic();
        fx.clear();
        phase = Phase.DONE;
    }

    private void stopMusic() {
        if (music != null)
            Minecraft.getInstance().getSoundManager().stop(music);
        music = null;
    }

    /** Draw over the container zone {@code (x, y, w, h)}: the cloth, then the words. */
    void draw(GuiGraphics g, GuiSkin skin, Font font, int x, int y, int w, int h, float partial, int sx, int sy, int sw, int sh) {
        if (phase == Phase.DONE)
            return;
        boolean calm = ClientSettings.reduceMotion();
        if (phase == Phase.CLOTH) {
            int bulge = calm ? 0 : Math.round(Mth.sin((ticks + partial) * 0.7f) * (1f + (1f - judge / (float) PrepWork.JUDGE_TICKS[tier]) * 2f));
            cloth(g, x, y, w, h, 0);
            Component wait = Component.translatable("gui.feedback.prep_pour.judging");
            int tw = font.width(wait);
            g.fill(x + (w - tw) / 2 - 4 + bulge, y + h / 2 - 7, x + (w + tw) / 2 + 4 + bulge, y + h / 2 + 7, CLOTH);
            g.drawString(font, wait, x + (w - tw) / 2 + bulge, y + h / 2 - 4, PrepCounterScreen.WOOD_INK, false);
            return;
        }
        // The cloth whips off upward, then the words come in line by line, a page at a time when they do not all fit.
        int lift = calm || page > 0 ? h : Math.min(h, Math.round((ticks + partial) / LIFT * h));
        skin.inset(g, x, y, w, h);
        if (!calm)
            lamp(g, x, y, w, h, sx, sy, sw, sh, partial);
        if (burstDue) {
            burstDue = false;
            fx.burst(x + w / 2f, y + 24, 14, 2.4f, -Mth.HALF_PI, Mth.PI, 0.08f, 26, 2, 0xFFF0A0);
        }
        int wordColour = tier == 2 ? skin.warn() : skin.accent();
        int cap = Math.max(1, (h - 8 - 14) / 10);
        List<List<Object[]>> book = new ArrayList<>();
        List<Object[]> cur = new ArrayList<>();
        for (Component[] entry : words) {
            List<Object[]> lines = new ArrayList<>();
            if (entry[0] != null)
                for (net.minecraft.util.FormattedCharSequence l : font.split(entry[0], w - 10))
                    lines.add(new Object[] { l, skin.dim() });
            for (net.minecraft.util.FormattedCharSequence l : font.split(entry[1], w - 10))
                lines.add(new Object[] { l, wordColour });
            if (!cur.isEmpty() && cur.size() + lines.size() > cap) {
                book.add(cur);
                cur = new ArrayList<>();
            }
            while (lines.size() > cap) {
                book.add(new ArrayList<>(lines.subList(0, cap)));
                lines = new ArrayList<>(lines.subList(cap, lines.size()));
            }
            cur.addAll(lines);
        }
        if (!cur.isEmpty())
            book.add(cur);
        pages = Math.max(1, book.size());
        if (!book.isEmpty()) {
            List<Object[]> shownPage = book.get(Math.min(page, book.size() - 1));
            int shown = Math.min(shownPage.size(), (int) ((ticks + partial) / 4f) + 1);
            for (int i = 0; i < shown; i++)
                g.drawString(font, (net.minecraft.util.FormattedCharSequence) shownPage.get(i)[0], x + 5, y + 8 + i * 10, (Integer) shownPage.get(i)[1], false);
        }
        g.drawString(font, Component.translatable("gui.feedback.prep_counter.reveal.skip"), x + 5, y + h - 11, skin.dim(), false);
        if (pages > 1) {
            String n = (page + 1) + "/" + pages;
            g.drawString(font, n, x + w - 5 - font.width(n), y + h - 11, skin.dim(), false);
        }
        fx.draw(g, partial);
        if (lift < h)
            cloth(g, x, y, w, h, lift);
    }

    /**
     * The lamp: with the cloth off the room dims to one light over the dish, warm and steady for a good result, a flickering weak one for a bad
     * one ({@code (sx, sy, sw, sh)} is the counter's scene, which dims around the zone {@code (x, y, w, h)}). Off under reduced motion.
     */
    private void lamp(GuiGraphics g, int x, int y, int w, int h, int sx, int sy, int sw, int sh, float partial) {
        float ease = Mth.clamp((lampTicks + partial) / 8f, 0f, 1f);
        float lamp = tier == 2 ? 0.45f + 0.25f * Mth.sin((lampTicks + partial) * 1.7f) : tier == 0 ? 1f : 0.75f;
        int dark = (int) (0x70 * ease) << 24;
        g.fill(sx, sy, sx + sw, y, dark);
        g.fill(sx, y + h, sx + sw, sy + sh, dark);
        g.fill(sx, y, x, y + h, dark);
        g.fill(x + w, y, sx + sw, y + h, dark);
        g.fillGradient(x, y, x + w, y + h / 2, (int) (0x38 * ease * lamp) << 24 | 0xFFD890, 0x00FFD890);
    }

    /** The cloth over the zone {@code (x, y, w, h)}, moved up by {@code lift} (clipped to the zone). */
    private static void cloth(GuiGraphics g, int x, int y, int w, int h, int lift) {
        g.enableScissor(x, y, x + w, y + h);
        int top = y - lift;
        g.fill(x, top, x + w, top + h, CLOTH);
        for (int i = 0; i < w; i += 16)
            g.fill(x + i, top, x + i + 8, top + h, CLOTH_CHECK);
        for (int j = 0; j < h; j += 16)
            g.fill(x, top + j, x + w, top + j + 8, CLOTH_CHECK);
        g.disableScissor();
    }
}

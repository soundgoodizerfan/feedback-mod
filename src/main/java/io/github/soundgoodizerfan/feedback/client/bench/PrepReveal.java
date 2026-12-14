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
    private int tier, judge, held, ticks;
    private final List<Component> words = new ArrayList<>();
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
                words.add(Component.empty().append(s.getHoverName()).append(": ").append(word));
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
        words.add(word);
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
        if (phase == Phase.CLOTH && --judge <= 0)
            lift();
        else if (phase == Phase.WORDS && --held <= 0)
            end();
    }

    /** The cloth comes off: the fanfare, and the words begin. */
    private void lift() {
        stopMusic();
        phase = Phase.WORDS;
        held = HOLD + words.size() * 12;
        ticks = 0;
        GuiSkin.play(tier == 2 ? FSounds.COOKING_FANFARE_FAIL.get() : FSounds.COOKING_FANFARE_SUCCESS.get(), 1f);
        if (tier == 0)
            GuiSkin.play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
    }

    /** A click or Esc: the cloth comes off at once, and a second one ends it. */
    void skip() {
        if (phase == Phase.CLOTH)
            lift();
        else if (phase == Phase.WORDS)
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
        phase = Phase.DONE;
    }

    private void stopMusic() {
        if (music != null)
            Minecraft.getInstance().getSoundManager().stop(music);
        music = null;
    }

    /** Draw over the container zone {@code (x, y, w, h)}: the cloth, then the words. */
    void draw(GuiGraphics g, GuiSkin skin, Font font, int x, int y, int w, int h, float partial) {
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
        // The cloth whips off upward, then the words come in one by one.
        int lift = calm ? h : Math.min(h, Math.round((ticks + partial) / LIFT * h));
        skin.inset(g, x, y, w, h);
        int shown = Math.min(words.size(), (int) ((ticks + partial) / 8f) + 1);
        int ly = y + 8;
        for (int i = 0; i < shown; i++) {
            Component word = words.get(i);
            String text = font.width(word) <= w - 10 ? null : font.plainSubstrByWidth(word.getString(), w - 10 - font.width("...")) + "...";
            g.drawString(font, text == null ? word : Component.literal(text), x + 5, ly, tier == 2 ? skin.warn() : skin.accent(), false);
            ly += 10;
        }
        g.drawString(font, Component.translatable("gui.feedback.prep_counter.reveal.skip"), x + 5, y + h - 11, skin.dim(), false);
        if (lift < h)
            cloth(g, x, y, w, h, lift);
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

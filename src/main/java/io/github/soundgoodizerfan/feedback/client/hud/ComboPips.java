// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.combat.cast.Combo;
import io.github.soundgoodizerfan.feedback.combat.skill.StyleHue;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The combo under the crosshair: a pip a step, only while a combo runs, fading as its time runs out and steady while the clock is held. The pip that
 * starts to interrupt stands taller, so the step that matters is read by shape as well as count.
 * Under the pips, a mark for each kind of hit in the combo, oldest first.
 */
public final class ComboPips {

    /** Below the crosshair and vanilla's attack indicator. */
    private static final int BELOW = 18, PIP = 3, GAP = 2;

    /** A 5x5 mark for each {@link Combo.Kind}, a row a string: a slanted edge, a point, a block, a fist, a boot, a sight. */
    private static final String[][] MARKS = {
            {"....#", "...##", "..##.", ".##..", "##..."},
            {"..#..", "..#..", ".###.", "..#..", "..#.."},
            {"#####", "#####", "..#..", "..#..", "..#.."},
            {".....", "####.", "#####", "#####", ".###."},
            {"##...", "##...", "##...", "#####", "#####"},
            {"..#..", ".....", "#.#.#", ".....", "..#.."}};
    private static final int MARK = 5, MARK_GAP = 3;

    private static int count, ticks, kinds;
    private static boolean held;
    private static long since;

    private ComboPips() {
    }

    public static void take(int steps, int left, boolean holding, int packed) {
        count = steps;
        ticks = left;
        held = holding;
        kinds = packed;
        since = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Feedback.id("combo"), ComboPips::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (count <= 0 || mc.player == null || mc.level == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson())
            return;
        float gone = mc.level.getGameTime() - since + delta.getGameTimeDeltaPartialTick(false);
        float left = held || ticks <= 0 ? 1f : Mth.clamp(1f - gone / ticks, 0f, 1f);
        int alpha = Math.round(255 * (0.25f + 0.75f * left)) << 24;
        int full = alpha | StyleHue.of("pressure") & 0xFFFFFF, empty = (Math.round(70 * (0.25f + 0.75f * left)) << 24);
        int x = (g.guiWidth() - Combo.MAX * PIP - (Combo.MAX - 1) * GAP) / 2, y = g.guiHeight() / 2 + BELOW;
        for (int i = 0; i < Combo.MAX; i++, x += PIP + GAP) {
            int tall = i == Combo.INTERRUPT_AT - 1 ? 1 : 0;
            g.fill(x - 1, y - tall - 1, x + PIP + 1, y + PIP + tall + 1, alpha >>> 1 & 0xFF000000);
            g.fill(x, y - tall, x + PIP, y + PIP + tall, i < count ? full : empty);
        }
        int n = 0;
        while (kinds >> 3 * n != 0)
            n++;
        x = (g.guiWidth() - n * MARK - (n - 1) * MARK_GAP) / 2;
        y += PIP + 4;
        for (int i = 0; i < n; i++, x += MARK + MARK_GAP) {
            String[] mark = MARKS[(kinds >> 3 * i & 7) - 1];
            g.fill(x - 1, y - 1, x + MARK + 1, y + MARK + 1, alpha >>> 1 & 0xFF000000);
            for (int r = 0; r < MARK; r++)
                for (int c = 0; c < MARK; c++)
                    if (mark[r].charAt(c) == '#')
                        g.fill(x + c, y + r, x + c + 1, y + r + 1, full);
        }
    }
}

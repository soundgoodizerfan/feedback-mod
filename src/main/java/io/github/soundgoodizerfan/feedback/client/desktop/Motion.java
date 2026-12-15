// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Motion for the desktop's games: the easing, lerping and sub-pixel drawing every window shares. Game logic stays tick-based; a window keeps
 * the state it had a tick (or a step) ago and draws between the two with {@link Ui#now} (its age in ticks plus the partial tick), so a thing
 * that jumps a cell or three pixels a tick glides at any frame rate. Nothing here allocates.
 */
final class Motion {

    private Motion() {
    }

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float clamp01(float t) {
        return t < 0f ? 0f : t > 1f ? 1f : t;
    }

    /** How far {@code now} is through a tween that began at {@code start} and lasts {@code duration} ticks, 0 to 1. */
    static float prog(float now, float start, float duration) {
        return clamp01((now - start) / Math.max(1e-3f, duration));
    }

    /** Fast then settling. */
    static float out(float t) {
        float u = 1f - t;
        return 1f - u * u * u;
    }

    /** Slow, fast, slow. */
    static float inOut(float t) {
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    /** 0 to 1 with an overshoot to about 1.2 and back: a thing popping into place. */
    static float back(float t) {
        float c = 1.9f, u = t - 1f;
        return 1f + (c + 1f) * u * u * u + c * u * u;
    }

    /** A bump: 0 at both ends, 1 in the middle. */
    static float bump(float t) {
        return (float) Math.sin(Math.PI * clamp01(t));
    }

    /** {@code colour} with its alpha multiplied by {@code alpha} (0 to 1). */
    static int fade(int colour, float alpha) {
        int a = Math.round((colour >>> 24) * clamp01(alpha));
        return a << 24 | colour & 0xFFFFFF;
    }

    /** A filled rectangle at a fractional window position: the pose carries the fraction, so it lands on the real pixel at any GUI scale. */
    static void fill(Ui ui, float x, float y, float w, float h, int colour) {
        GuiGraphics g = ui.graphics();
        g.pose().pushPose();
        g.pose().translate(ui.ax(0) + x, ui.ay(0) + y, 0f);
        g.fill(0, 0, Math.round(w), Math.round(h), colour);
        g.pose().popPose();
    }

    /**
     * Starts drawing a thing at a fractional window position, scaled by {@code sx}, {@code sy} about its local point {@code (cx, cy)}: draw it
     * with the {@link Ui} calls at local {@code (0, 0)} (they add the window's own origin); pair with {@link #end}.
     */
    static void begin(Ui ui, float x, float y, float cx, float cy, float sx, float sy) {
        GuiGraphics g = ui.graphics();
        g.pose().pushPose();
        g.pose().translate(x + cx, y + cy, 0f);
        g.pose().scale(sx, sy, 1f);
        g.pose().translate(-cx - ui.ax(0), -cy - ui.ay(0), 0f);
    }

    static void end(Ui ui) {
        ui.graphics().pose().popPose();
    }
}

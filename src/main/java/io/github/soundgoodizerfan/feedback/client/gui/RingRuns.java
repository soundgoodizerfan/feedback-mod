// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * One ring of {@code n} wedges, wedge 0 at the top, cut once into horizontal runs so drawing is a few hundred fills
 * and never a per-pixel test. Offsets are from the ring's centre.
 */
public final class RingRuns {

    private static final int GAP = 3, RIM = 2;

    public final int n, in, out;
    private final int[] runY, runX0, runX1, runCode, slotFrom;

    public RingRuns(int n, int in, int out) {
        this.n = n;
        this.in = in;
        this.out = out;
        var runs = new java.util.ArrayList<int[]>();
        for (int dy = -out; dy <= out; dy++) {
            int prev = -1, start = 0;
            for (int dx = -out; dx <= out + 1; dx++) {
                int code = dx > out ? -1 : code(dx, dy);
                if (code != prev) {
                    if (prev >= 0)
                        runs.add(new int[] { dy, start, dx, prev });
                    start = dx;
                    prev = code;
                }
            }
        }
        runs.sort(java.util.Comparator.comparingInt(r -> r[3] >> 1));
        runY = runs.stream().mapToInt(r -> r[0]).toArray();
        runX0 = runs.stream().mapToInt(r -> r[1]).toArray();
        runX1 = runs.stream().mapToInt(r -> r[2]).toArray();
        runCode = runs.stream().mapToInt(r -> r[3]).toArray();
        slotFrom = new int[n + 1];
        for (int r = runCode.length - 1; r >= 0; r--)
            slotFrom[(runCode[r] >> 1) + 1] = Math.max(slotFrom[(runCode[r] >> 1) + 1], r + 1);
    }

    /** {@code slot * 2 + rim} for the pixel at this offset, or -1 outside the ring or in a gap. */
    private int code(int dx, int dy) {
        double px = dx + 0.5, py = dy + 0.5, r = Math.sqrt(px * px + py * py);
        if (r > out || r < in)
            return -1;
        double at = Math.atan2(py, px);
        int slot = nearest(at);
        if (r * Math.sin(Math.PI / n - Math.abs(wrap(at - angle(slot)))) < GAP / 2.0)
            return -1;
        return slot * 2 + (r > out - RIM || r < in + RIM ? 1 : 0);
    }

    public double angle(int i) {
        return -Math.PI / 2 + i * 2 * Math.PI / n;
    }

    /** The wedge whose direction {@code at} is nearest. */
    public int nearest(double at) {
        int best = 0;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            double d = Math.abs(wrap(at - angle(i)));
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }

    private static double wrap(double a) {
        return Math.atan2(Math.sin(a), Math.cos(a));
    }

    public void draw(GuiGraphics g, int slot, int face, int rim) {
        for (int r = slotFrom[slot]; r < slotFrom[slot + 1]; r++)
            g.fill(runX0[r], runY[r], runX1[r], runY[r] + 1, (runCode[r] & 1) == 0 ? face : rim);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card;

import java.util.List;

import net.minecraft.network.chat.Component;

/** A vertical strip of world height with a green band for a deposit's range and ticks for sea level, the deepslate line and bedrock. */
public final class CardDepth {

    public static final int SEA_LEVEL = 63, DEEPSLATE = 0, BEDROCK = -64;
    private static final int TRACK = 0xFF8B8B8B, BAND = 0xFF3CA850, TICK = 0xFF373737;

    private CardDepth() {
    }

    private static int low(int minY) {
        return Math.min(BEDROCK, minY);
    }

    private static int high(int maxY) {
        return Math.max(SEA_LEVEL + 17, maxY + 8);
    }

    private static int py(int y0, int height, int minY, int maxY, int y) {
        int lo = low(minY), hi = high(maxY);
        return y0 + Math.round((hi - Math.max(lo, Math.min(hi, y))) / (float) (hi - lo) * (height - 1));
    }

    public static void draw(net.minecraft.client.gui.GuiGraphics graphics, int x, int y0, int height, int minY, int maxY) {
        graphics.fill(x, y0, x + 4, y0 + height, TRACK);
        graphics.fill(x - 1, py(y0, height, minY, maxY, maxY), x + 5, py(y0, height, minY, maxY, minY) + 1, BAND);
        for (int mark : new int[] {SEA_LEVEL, DEEPSLATE, BEDROCK})
            graphics.fill(x - 3, py(y0, height, minY, maxY, mark), x + 7, py(y0, height, minY, maxY, mark) + 1, TICK);
    }

    /** The hover for a point over the strip, or empty. {@code general} is the line when no tick is under the pointer. */
    public static List<Component> hover(int x, int y0, int height, int minY, int maxY, int mouseX, int mouseY, Component general) {
        if (mouseX < x - 3 || mouseX > x + 8 || mouseY < y0 - 2 || mouseY > y0 + height + 2)
            return List.of();
        if (Math.abs(mouseY - py(y0, height, minY, maxY, SEA_LEVEL)) <= 1)
            return List.of(Component.translatable("feedback.jei.ore_vein.sea_level", SEA_LEVEL));
        if (Math.abs(mouseY - py(y0, height, minY, maxY, DEEPSLATE)) <= 1)
            return List.of(Component.translatable("feedback.jei.ore_vein.deepslate", DEEPSLATE));
        if (Math.abs(mouseY - py(y0, height, minY, maxY, BEDROCK)) <= 1)
            return List.of(Component.translatable("feedback.jei.ore_vein.bedrock", BEDROCK));
        return List.of(general);
    }
}

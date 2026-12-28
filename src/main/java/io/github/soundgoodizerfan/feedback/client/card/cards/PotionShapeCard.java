// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.card.cards;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.client.card.CardLayout;
import io.github.soundgoodizerfan.feedback.client.card.CardSlot;
import io.github.soundgoodizerfan.feedback.client.card.CardView;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.potion.PotionShape;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
/**
 * The curves the Brewing Stand's plants walk (potions spec 15): one card per shape in the catalogue, with a dot tracing the path from its start to
 * its end and leaving a fading trail, and the net displacement marked. Drawn from {@link PotionShape#atArc}, the function the stand walks, so what the card
 * shows is what stirring does. Client only (JEI); the slot cycles the plants that carry that shape and takes a lookup on any item of them, so a plant's uses open its card.
 */
public record PotionShapeCard(PotionShape.Type type, Map<ResourceLocation, Material> plants) implements CardView {





    private static final int WIDTH = 168, HEIGHT = 84, BX0 = 8, BY0 = 26, BX1 = 160, BY1 = 80, SAMPLES = 64;
    /** Ticks of the loop in milliseconds: the walk, then a hold on the end before it starts again. */
    private static final long WALK_MS = 2600, HOLD_MS = 900;

    /** One card per type, each with the plants that carry it (a plant with no shape is a line). */
    public static List<PotionShapeCard> cards(Map<ResourceLocation, Material> materials) {
        List<PotionShapeCard> out = new ArrayList<>();
        for (PotionShape.Type type : PotionShape.Type.values()) {
            Map<ResourceLocation, Material> plants = new java.util.LinkedHashMap<>();
            materials.forEach((id, m) -> {
                if (m.get(MaterialFacets.POTION).isPresent() && m.get(MaterialFacets.POTION).get().shape().type() == type)
                    plants.put(id, m);
            });
            out.add(new PotionShapeCard(type, plants));
        }
        return out;
    }

    private static int lerpInt(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }

    private static void ring(GuiGraphics g, int x, int y, int colour) {
        g.renderOutline(x - 2, y - 2, 5, 5, colour);
    }

    public static final int WIDTH_PX = WIDTH, HEIGHT_PX = HEIGHT;

    /** The curve is fitted inside its box, which ends at {@code BY1}; nothing is drawn under it. */
    @Override
    public int contentHeight() {
        return BY1;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public Component heading() {
        return Component.translatable("feedback.jei.potion_shape");
    }

    @Override
    public List<CardSlot> slots() {
        var card = this;
        CardLayout builder = new CardLayout();

        var slot = builder.addInputSlot(WIDTH - 19, 1).setStandardSlotBackground();
        card.plants().forEach(slot::addPlain);
        return builder.slots();
    }

    /** The long words about the shape sit on hover over its path. */
    @Override
    public List<Component> tooltipAt(int mouseX, int mouseY) {
        return mouseY >= BY0 - 4 && mouseX < WIDTH ? List.of(Component.translatable("feedback.jei.shape." + type().getSerializedName() + ".tip")) : List.of();
    }

    @Override
    public void draw(GuiGraphics g, int mouseX, int mouseY) {
        var card = this;

        Font font = Minecraft.getInstance().font;
        String name = card.type().getSerializedName();
        g.drawString(font, Component.translatable("feedback.jei.shape." + name).getString().toUpperCase(java.util.Locale.ROOT), 1, 1, 0xFF3F3F3F, false);
        g.fill(1, 22, WIDTH - 1, 23, 0x40000000);
        PotionShape shape = PotionShape.of(card.type());
        // Fit the whole curve in the box, keeping its proportions.
        float[] p = new float[2];
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i <= SAMPLES; i++) {
            shape.atArc((float) i / SAMPLES, p);
            minX = Math.min(minX, p[0]);
            maxX = Math.max(maxX, p[0]);
            minY = Math.min(minY, p[1]);
            maxY = Math.max(maxY, p[1]);
        }
        float w = Math.max(maxX - minX, 0.05f), h = Math.max(maxY - minY, 0.05f);
        float k = Math.min((BX1 - BX0 - 8) / w, (BY1 - BY0 - 8) / h);
        float ox = (BX0 + BX1) / 2f - (minX + maxX) / 2f * k, oy = (BY0 + BY1) / 2f + (minY + maxY) / 2f * k;
        int[] xs = new int[SAMPLES + 1], ys = new int[SAMPLES + 1];
        for (int i = 0; i <= SAMPLES; i++) {
            shape.atArc((float) i / SAMPLES, p);
            xs[i] = Math.round(ox + p[0] * k);
            ys[i] = Math.round(oy - p[1] * k);
        }
        // The whole path, faint; the net displacement as a dashed chord from the start to the end.
        for (int i = 0; i < SAMPLES; i++)
            GuiStyle.line(g, xs[i], ys[i], xs[i + 1], ys[i + 1], 0x30000000);
        for (int i = 0; i < SAMPLES; i += 4)
            GuiStyle.line(g, lerpInt(xs[0], xs[SAMPLES], i / (float) SAMPLES), lerpInt(ys[0], ys[SAMPLES], i / (float) SAMPLES),
                    lerpInt(xs[0], xs[SAMPLES], (i + 2) / (float) SAMPLES), lerpInt(ys[0], ys[SAMPLES], (i + 2) / (float) SAMPLES), 0x80A83828);
        ring(g, xs[0], ys[0], 0xFF3F3F3F);
        int ex = xs[SAMPLES], ey = ys[SAMPLES];
        g.fill(ex - 2, ey - 2, ex + 3, ey + 3, 0xFFA83828);
        Component end = Component.translatable("feedback.jei.shape.net");
        g.drawString(font, end, Math.min(ex + 5, WIDTH - 1 - font.width(end)), Math.max(BY0 - 2, ey - 10), 0xFFA83828, false);
        // The dot: it walks the arc at an even pace, with the last stretch behind it fading out.
        long now = System.currentTimeMillis() % (WALK_MS + HOLD_MS);
        float f = Math.min(1f, now / (float) WALK_MS);
        int at = Math.round(f * SAMPLES), tail = SAMPLES / 4;
        for (int i = Math.max(0, at - tail); i < at; i++) {
            int alpha = 40 + Math.round(200f * (i - (at - tail)) / tail);
            GuiStyle.line(g, xs[i], ys[i], xs[i + 1], ys[i + 1], alpha << 24 | 0x2A6AA0);
        }
        g.fill(xs[at] - 1, ys[at] - 1, xs[at] + 2, ys[at] + 2, 0xFF1A4A80);
    }
}

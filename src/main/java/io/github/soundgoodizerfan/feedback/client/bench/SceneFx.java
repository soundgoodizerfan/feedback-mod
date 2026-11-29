// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * What the bench work scenes ({@link StrikePanel}, {@link CutPanel}) share: short-lived particles (sparks, chips, dust) that fall and fade, and
 * the one way they draw a real item big, turned about a point (a hammer raised, an axe swung, a saw blade spinning). Screen-space, in GUI pixels.
 */
final class SceneFx {

    private record Particle(float x, float y, float vx, float vy, float gravity, int life, int size, int color) { }

    private final List<Particle> items = new ArrayList<>();
    private final List<Integer> ages = new ArrayList<>();
    private final RandomSource random = RandomSource.create();

    /** Throw {@code n} particles from (x, y): each leaves at up to {@code speed} in a direction within {@code spread} of {@code angle} (radians, 0 right, up negative). */
    void burst(float x, float y, int n, float speed, float angle, float spread, float gravity, int life, int size, int... colors) {
        for (int i = 0; i < n && items.size() < 500; i++) {
            float a = angle + (random.nextFloat() * 2f - 1f) * spread, v = speed * (0.3f + random.nextFloat() * 0.7f);
            items.add(new Particle(x, y, Mth.cos(a) * v, Mth.sin(a) * v, gravity, life / 2 + random.nextInt(life / 2 + 1), size, colors[random.nextInt(colors.length)]));
            ages.add(0);
        }
    }

    void tick() {
        for (int i = items.size() - 1; i >= 0; i--) {
            Particle p = items.get(i);
            int age = ages.get(i) + 1;
            if (age >= p.life()) {
                items.remove(i);
                ages.remove(i);
                continue;
            }
            items.set(i, new Particle(p.x() + p.vx(), p.y() + p.vy(), p.vx() * 0.96f, p.vy() * 0.96f + p.gravity(), p.gravity(), p.life(), p.size(), p.color()));
            ages.set(i, age);
        }
    }

    void clear() {
        items.clear();
        ages.clear();
    }

    void draw(GuiGraphics g, float partial) {
        for (int i = 0; i < items.size(); i++) {
            Particle p = items.get(i);
            float life = 1f - (ages.get(i) + partial) / p.life();
            int a = Mth.clamp((int) (life * 300), 0, 255);
            int x = Math.round(p.x() + p.vx() * partial), y = Math.round(p.y() + p.vy() * partial);
            g.fill(x, y, x + p.size(), y + p.size(), a << 24 | p.color() & 0xFFFFFF);
        }
    }

    /**
     * Draw {@code stack} {@code scale} times its size with its centre at (cx, cy), turned {@code degrees} clockwise about the point (px, py)
     * (pass the centre to spin in place). The item art is 16 by 16.
     */
    static void item(GuiGraphics g, ItemStack stack, float cx, float cy, float scale, float degrees, float px, float py) {
        item(g, stack, cx, cy, scale, degrees, px, py, false);
    }

    /** As above; {@code flip} mirrors it left to right (a tool's head on the left, its handle on the right). */
    static void item(GuiGraphics g, ItemStack stack, float cx, float cy, float scale, float degrees, float px, float py, boolean flip) {
        if (stack.isEmpty())
            return;
        g.pose().pushPose();
        g.pose().translate(px, py, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(degrees));
        g.pose().translate(cx - px - 8 * scale + (flip ? 16 * scale : 0), cy - py - 8 * scale, 0);
        g.pose().scale(flip ? -scale : scale, scale, 1f);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    /**
     * Draw {@code stack}'s real model, in 3D, {@code scale} times its size (1 is 16 pixels): turned {@code rotZ} degrees clockwise about (px, py)
     * with its centre at (cx, cy), {@code flip}ped left to right, and tilted {@code tiltY} about its own upright axis and {@code tiltX} about
     * its own horizontal one, so a flat tool shows its thickness and a block (an anvil) its sides.
     */
    static void item3d(GuiGraphics g, ItemStack stack, float cx, float cy, float scale, float rotZ, float px, float py, boolean flip, float tiltY, float tiltX) {
        if (stack.isEmpty())
            return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        var model = mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(px, py, 150);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(rotZ));
        pose.translate(cx - px, cy - py, 0);
        if (flip)
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(tiltY));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(tiltX));
        pose.scale(16f * scale, -16f * scale, 16f * scale);
        boolean flat = !model.usesBlockLight();
        if (flat)
            com.mojang.blaze3d.platform.Lighting.setupForFlatItems();
        mc.getItemRenderer().render(stack, net.minecraft.world.item.ItemDisplayContext.GUI, false, pose, g.bufferSource(), 15728880,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, model);
        g.flush();
        if (flat)
            com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        pose.popPose();
    }

    /** A ring squashed to an ellipse (the anvil face seen from above), drawn as dots; for shockwaves. */
    static void ellipse(GuiGraphics g, float cx, float cy, float radius, float squash, int argb) {
        for (int a = 0; a < 360; a += 6) {
            float rad = (float) Math.toRadians(a);
            int x = Math.round(cx + Mth.cos(rad) * radius), y = Math.round(cy + Mth.sin(rad) * radius * squash);
            g.fill(x, y, x + 2, y + 1, argb);
        }
    }

    /**
     * A tall bar: filled from the bottom to {@code fill}, with a bright band from {@code lo} to {@code hi} (0 to 1) and pointers at its edges; the
     * band glows when the fill is inside it. Ticks every tenth.
     */
    static void vbar(GuiGraphics g, io.github.soundgoodizerfan.feedback.client.gui.GuiSkin skin, int x, int y, int w, int h, float fill, float lo, float hi,
                     int fillColor, long time) {
        skin.inset(g, x - 1, y - 1, w + 2, h + 2);
        int top = y + h - Math.round(Mth.clamp(fill, 0f, 1f) * h);
        g.fill(x, top, x + w, y + h, 0xFF000000 | fillColor);
        g.fill(x, top, x + w, top + 1, 0xFFFFFFFF);
        int by1 = y + h - Math.round(hi * h), by2 = y + h - Math.round(lo * h);
        boolean inside = fill >= lo && fill <= hi;
        int pulse = inside ? 0x60 + (int) (0x40 * (0.5 + 0.5 * Math.sin(time * 0.4))) : 0x40;
        g.fill(x, by1, x + w, by2, pulse << 24 | skin.accent() & 0xFFFFFF);
        g.fill(x - 4, by1, x - 1, by1 + 1, skin.accent());
        g.fill(x - 4, by2 - 1, x - 1, by2, skin.accent());
        g.fill(x + w + 1, by1, x + w + 4, by1 + 1, skin.accent());
        g.fill(x + w + 1, by2 - 1, x + w + 4, by2, skin.accent());
        for (int i = 1; i < 10; i++) {
            int ty = y + h - i * h / 10;
            g.fill(x, ty, x + (i % 5 == 0 ? w / 2 : w / 4), ty + 1, 0x40FFFFFF);
        }
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.minigame;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.gui.Specks;
import io.github.soundgoodizerfan.feedback.potion.BrewingStandMenu;
import io.github.soundgoodizerfan.feedback.potion.PotionTuning;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The tools on the brewing stand's bench: the pot with its spoon and coals, the ladle on its stand, and the bellows. The player works them by
 * hand (grab the spoon and move it to stir, or lift it out and lay it down anywhere; raise the ladle's handle to pour, squeeze the bellows to cook) and they show the stand's state:
 * coals as bright as the pot is hot, steam and then bubbles as it warms, water or bare iron at the rim.
 * <p>
 * Design from Potion Craft: Alchemist Simulator (niceplay games), studied by playing it. Taken: a bench of hand-worked tools under a map, the
 * ladle that sends the flask home, the bellows that fix the effect. Rejected: its art (all of this is our own), and pumping as the source
 * of heat (ours is the fire under the block).
 * <p>
 * Client side only, and it decides nothing: {@link StandScreen} reads the pace, the pour and the pump, and the server judges them.
 */
final class BrewBench {

    enum Tool { NONE, SPOON, LADLE, BELLOWS, POT }

    /** Relative to the panel: the bench top, and the pot's middle, rim and half width. */
    static final int FLOOR = 246, POT_X = 146, RIM_Y = 190, POT_HALF = 32;
    private static final int LADLE_X = 98, LADLE_Y = 174, HINGE_X = 108, HINGE_Y = 241, BOARD = 92, FOLDS = 4, SPOON_REACH = 22;
    /** The bellows' angle open and shut; a pump is one squeeze from past {@code ARMED} to under {@code SHUT}. */
    private static final float OPEN = 24f, ARMED = 17f, SHUT = 9f, CLOSED = 5f;
    /** Ladle tilt, degrees: the most, and where the water starts to run. */
    private static final float TILT_MAX = 38f, TILT_POUR = 10f;
    /** How far the spoon is raised before its bowl clears the pot, half its length, how deep its end stands below the rim, and how fast it falls, px. */
    private static final float PULL = 26f, HALF_SPOON = 28f, DEEP = 22f, FALL = 900f;
    /** Spoon travel in a tick that counts as full pace, px; and the ticks the coals stay flared after a pump. */
    private static final float FULL_TRAVEL = 9f, FLARE_TICKS = 160f;

    private static final int LINE = 0xFF20160E, WATER = 0xFF3E6E8C, WATER_LIGHT = 0xFF6FA4BE, LEATHER = 0xFF7A4634, LEATHER_DARK = 0xFF56301F, COAL = 0xFF2C2622, COAL_LIGHT = 0xFF3D332A,
            EMBER = 0xFFFF7A28, LEAF = 0x6E8A4A;

    /** A picture in {@code textures/gui/brew_bench/}, drawn at its own size. */
    record Art(ResourceLocation file, int w, int h) {
        Art(String name, int w, int h) {
            this(Feedback.id("textures/gui/brew_bench/" + name + ".png"), w, h);
        }

        void draw(GuiGraphics g, int x, int y) {
            g.blit(file, x, y, 0f, 0f, w, h, w, h);
        }

        /** Drawn brighter while the hand is on it. */
        void draw(GuiGraphics g, int x, int y, boolean lit) {
            if (lit)
                g.setColor(1.25f, 1.25f, 1.25f, 1f);
            draw(g, x, y);
            if (lit)
                g.setColor(1f, 1f, 1f, 1f);
        }

        /** Drawn with its pixel (px, py) at a point, turned clockwise about it. */
        void turned(GuiGraphics g, int x, int y, int px, int py, float degrees, boolean lit) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
            draw(g, -px, -py, lit);
            g.pose().popPose();
        }
    }

    private static final Art SHELF = new Art("shelf", 256, 68), POT = new Art("pot", 77, 60), POT_BACK = new Art("pot_back", 77, 60), SPOON = new Art("spoon", 13, 56),
            LADLE = new Art("ladle", 64, 18), LADLE_STAND = new Art("ladle_stand", 29, 62), BELLOWS_TOP = new Art("bellows_top", 95, 7), BELLOWS_BOTTOM = new Art("bellows_bottom", 106, 7);

    private final Specks specks = new Specks(96);
    private int left, top, ticks;
    private Tool held = Tool.NONE;
    private float spoon = 16f, tilt, squeeze = OPEN, grabY, travel, pace, flaredAt = Float.NEGATIVE_INFINITY;
    private boolean armed, pumped;
    /** The spoon out of the pot: its middle relative to the panel, its turn (90 is lying down), and where the hand has it. In the pot, only how far it is raised. */
    private boolean out;
    private float lift, spoonX, spoonY, spoonTurn, spoonFall, gripX, gripY;
    /** A plant falling into the pot, for the eye alone: the item itself goes in through its slot. */
    private ItemStack falling = ItemStack.EMPTY;
    private float fallX, fallY, fallSpeed, fallTurn;
    private long lastNanos;

    void layout(int left, int top) {
        this.left = left;
        this.top = top;
    }

    // ---- hands ---------------------------------------------------------------------------------------------------------------------------------------

    /** The tool under the point. */
    Tool at(double mx, double my) {
        double x = mx - left, y = my - top;
        if (out) {
            // How far along the spoon, and how far off it.
            float sin = Mth.sin(spoonTurn * Mth.DEG_TO_RAD), cos = Mth.cos(spoonTurn * Mth.DEG_TO_RAD);
            double dx = x - spoonX, dy = y - spoonY;
            if (Math.abs(dx * sin - dy * cos) <= HALF_SPOON + 2 && Math.abs(dx * cos + dy * sin) <= 7)
                return Tool.SPOON;
        } else if (y >= RIM_Y + DEEP - SPOON.h && y <= RIM_Y && Math.abs(x - POT_X - spoon) <= 6)
            return Tool.SPOON;
        if (x >= LADLE_X - 46 && x <= LADLE_X + 15 && y >= LADLE_Y - 6 && y <= LADLE_Y + 16)
            return Tool.LADLE;
        if (Math.abs(x - POT_X) <= POT_HALF && y >= RIM_Y - 4 && y <= FLOOR)
            return Tool.POT;
        if (x >= HINGE_X - BOARD && x <= HINGE_X && y <= FLOOR && y >= HINGE_Y - (HINGE_X - x) * Mth.sin(squeeze * Mth.DEG_TO_RAD) - 6)
            return Tool.BELLOWS;
        return Tool.NONE;
    }

    /** Whether something let go here would fall into the pot: anywhere above its mouth, or on the pot. */
    boolean overPot(double mx, double my) {
        return Math.abs(mx - left - POT_X) <= POT_HALF && my - top >= 14 && my - top <= FLOOR;
    }

    boolean click(double mx, double my) {
        Tool t = at(mx, my);
        if (t == Tool.NONE || t == Tool.POT)
            return false;
        held = t;
        grabY = (float) my;
        grip(mx, my);
        GuiSkin.play(SoundEvents.WOOD_HIT, t == Tool.BELLOWS ? 0.8f : 1.2f, 0.3f);
        return true;
    }

    void release() {
        held = Tool.NONE;
    }

    boolean held() {
        return held != Tool.NONE;
    }

    /** How hard the spoon is being worked, 0 to 1. */
    float pace() {
        return pace;
    }

    boolean pouring() {
        return held == Tool.LADLE && tilt >= TILT_POUR;
    }

    /** How hard the ladle runs, from 0 as it starts to drip to 1 tipped right over. */
    float flow() {
        return Mth.clamp((tilt - TILT_POUR) / (TILT_MAX - TILT_POUR), 0f, 1f);
    }

    /** Hold the loose spoon by the place the hand is on. */
    private void grip(double mx, double my) {
        gripX = spoonX - (float) (mx - left);
        gripY = spoonY - (float) (my - top);
        spoonFall = 0f;
    }

    /** The spoon's end is in the pot again. */
    private void dip(float my) {
        out = false;
        lift = Mth.clamp(RIM_Y + DEEP - spoonY - HALF_SPOON, 0f, PULL);
        spoon = Mth.clamp(spoonX - POT_X, -SPOON_REACH, SPOON_REACH);
        // Still as high as the hand has it: it goes the rest of the way down with the hand.
        grabY = my + lift;
        GuiSkin.play(SoundEvents.WOOD_HIT, 0.9f, 0.3f);
    }

    /** The spoon this frame: stirring in the pot, carried, or falling to whatever is under it. */
    private void stepSpoon(float mx, float my, float dt, float settle, float follow) {
        boolean hand = held == Tool.SPOON;
        if (!out) {
            lift += ((hand ? Mth.clamp(grabY - my, 0f, PULL) : 0f) - lift) * follow;
            if (!hand)
                return;
            float was = spoon;
            spoon += (Mth.clamp(mx - left - POT_X, -SPOON_REACH, SPOON_REACH) - spoon) * follow;
            travel += Math.abs(spoon - was);
            if (grabY - my > PULL) {
                out = true;
                spoonX = POT_X + spoon;
                spoonY = RIM_Y + DEEP - PULL - HALF_SPOON;
                spoonTurn = 0f;
                grip(mx, my);
                travel = 0f;
            }
            return;
        }
        boolean mouth = Math.abs(spoonX - POT_X) <= POT_HALF - 4;
        if (hand) {
            gripX -= gripX * settle;
            spoonX += (mx - left + gripX - spoonX) * follow;
            spoonY += (my - top + gripY - spoonY) * follow;
            spoonTurn -= spoonTurn * settle;
            float end = spoonY + HALF_SPOON;
            if (mouth && end >= RIM_Y + 2 && end <= RIM_Y + 16)
                dip(my);
            return;
        }
        // Over the pot it drops back in; over the bowl it lies across the lip; anywhere else, on the bench.
        boolean bowl = spoonX > POT_X + POT_HALF;
        float rest = mouth ? RIM_Y + 3 - HALF_SPOON : bowl ? BrewingStandMenu.BOWL_Y + 3 : FLOOR - 6, was = spoonY;
        spoonFall += FALL * dt;
        spoonY = spoonY > rest ? spoonY + (rest - spoonY) * settle : Math.min(rest, spoonY + spoonFall * dt);
        if (mouth) {
            spoonTurn -= spoonTurn * settle;
            if (spoonY >= rest)
                dip(my);
            return;
        }
        spoonX += (Mth.clamp(spoonX, bowl ? BrewingStandMenu.BOWL_X + HALF_SPOON : 8 + HALF_SPOON, bowl ? 264 - HALF_SPOON : POT_X - POT_HALF - 6 - HALF_SPOON) - spoonX) * settle;
        if (rest - spoonY < 30f)
            spoonTurn += (90f - spoonTurn) * settle;
        if (spoonY == rest && was < rest)
            GuiSkin.play(SoundEvents.WOOD_FALL, 1.3f, 0.5f);
    }

    /** Whether the bellows were squeezed shut since last asked. */
    boolean pumped() {
        boolean p = pumped;
        pumped = false;
        return p;
    }

    /** Let a plant fall into the pot from the cursor. */
    void drop(ItemStack stack, double mx, double my) {
        falling = stack.copyWithCount(1);
        fallX = (float) mx;
        fallY = Math.min((float) my, top + RIM_Y - 1);
        fallSpeed = 20f;
        fallTurn = 0f;
        specks.burst(fallX, fallY, 4, 0.8f, 0.6f, LEAF, 24, 1);
    }

    boolean dropping() {
        return !falling.isEmpty();
    }

    /** Something went into the water. */
    void splash() {
        specks.burst(left + POT_X, top + RIM_Y - 1, 16, 1.6f, 2.4f, WATER_LIGHT, 16, 2);
        specks.burst(left + POT_X, top + RIM_Y - 1, 5, 1.8f, 2.8f, LEAF, 20, 1);
        GuiSkin.play(SoundEvents.DECORATED_POT_INSERT, 0.7f, 0.9f);
        GuiSkin.play(SoundEvents.FISHING_BOBBER_SPLASH, 0.8f, 0.25f);
    }

    // ---- motion --------------------------------------------------------------------------------------------------------------------------------------

    /** One frame: held tools follow the hand, let go ones settle back. */
    void step(float mx, float my) {
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f : Mth.clamp((now - lastNanos) / 1e9f, 0f, 0.05f), settle = 1f - (float) Math.exp(-dt * 10f), follow = 1f - (float) Math.exp(-dt * 22f);
        lastNanos = now;
        stepSpoon(mx, my, dt, settle, follow);
        tilt += ((held == Tool.LADLE ? Mth.clamp(grabY - my, 0f, TILT_MAX) : 0f) - tilt) * settle;
        if (held == Tool.BELLOWS) {
            float hand = (float) Math.atan2(top + HINGE_Y - my, Math.max(20f, left + HINGE_X - mx)) * Mth.RAD_TO_DEG;
            squeeze += (Mth.clamp(hand, CLOSED, OPEN) - squeeze) * follow;
        } else
            squeeze += (OPEN - squeeze) * settle;
        if (squeeze >= ARMED)
            armed = true;
        else if (squeeze <= SHUT && armed) {
            armed = false;
            pumped = true;
            flaredAt = GuiStyle.time();
            specks.burst(left + POT_X, top + FLOOR - 4, 14, 2.2f, 2.6f, 0xFFA030, 22, 1);
            GuiSkin.play(SoundEvents.FIRECHARGE_USE, 0.6f, 0.25f);
            GuiSkin.play(SoundEvents.FIRE_AMBIENT, 1.2f, 0.9f);
        }
        if (dropping()) {
            fallSpeed += 700f * dt;
            fallY += fallSpeed * dt;
            fallX += (left + POT_X - fallX) * settle;
            fallTurn += dt * 160f;
            if (fallY >= top + RIM_Y) {
                falling = ItemStack.EMPTY;
                splash();
            }
        }
    }

    void tick(float heat, boolean water) {
        ticks++;
        pace += (Math.min(1f, travel / FULL_TRAVEL) - pace) * 0.35f;
        travel = 0f;
        specks.tick(0.14f);
        // Steam as it warms, thicker near cooking heat.
        if (water && !ClientSettings.reduceMotion() && heat > PotionTuning.COLD_TU && ticks % (heat >= PotionTuning.COOK_TU ? 4 : 10) == 0)
            specks.spawn(left + POT_X - 20 + ticks * 13 % 40, top + RIM_Y - 3, 0f, -1.6f, 0xD8D0C0, 14, 1);
    }

    // ---- drawing -------------------------------------------------------------------------------------------------------------------------------------

    /** The wall and shelves behind, and the bench top. */
    void backdrop(GuiGraphics g) {
        SHELF.draw(g, left + 8, top + 184);
    }

    void render(GuiGraphics g, float heat, boolean water, Tool over) {
        float hot = Mth.clamp((heat - PotionTuning.COLD_TU) / (PotionTuning.COOK_TU - PotionTuning.COLD_TU), 0f, 1f), flare = Mth.clamp(1f - (GuiStyle.time() - flaredAt) / FLARE_TICKS, 0f, 1f);
        Tool lit = held != Tool.NONE ? held : over;
        bellows(g, lit == Tool.BELLOWS);
        LADLE_STAND.draw(g, left + LADLE_X - 14, top + LADLE_Y + 10);
        float glow = Math.max(hot * 0.45f, flare);
        g.enableScissor(left + 8, top, left + 264, top + FLOOR + 6);
        for (int r = 4; r >= 1 && glow > 0.02f; r--)
            GuiStyle.disc(g, left + POT_X, top + FLOOR - 8, 14 + r * 9, (int) (26 * glow) << 24 | 0xFF6A20);
        g.disableScissor();
        coals(g, hot, flare);
        rim(g, water, heat);
        if (!out)
            SPOON.draw(g, left + POT_X + Math.round(spoon) - 6, top + RIM_Y + (int) DEEP - SPOON.h - Math.round(lift), lit == Tool.SPOON);
        if (dropping()) {
            g.enableScissor(left, 0, left + 264, top + RIM_Y);
            g.pose().pushPose();
            g.pose().translate(fallX, fallY - 6, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(fallTurn));
            g.pose().scale(1.5f, 1.5f, 1f);
            g.renderItem(falling, -8, -8);
            g.pose().popPose();
            g.disableScissor();
        }
        pot(g, hot, flare);
        ladle(g, lit == Tool.LADLE);
        specks.draw(g, 0f);
    }

    /** The spoon out of the pot, in front of everything on the bench. */
    void loose(GuiGraphics g, Tool over) {
        if (out)
            SPOON.turned(g, left + Math.round(spoonX), top + Math.round(spoonY), 6, 28, spoonTurn, held == Tool.SPOON || held == Tool.NONE && over == Tool.SPOON);
    }

    private void coals(GuiGraphics g, float hot, float flare) {
        int f = top + FLOOR, cx = left + POT_X;
        for (int i = 0; i < 9; i++) {
            int x = cx - 22 + i * 5, y = f - 4 - (i * 0x9E3779B1 >>> 24) % 3;
            // Each lump breathes a little on its own beat once there is heat in it.
            float breathe = ClientSettings.reduceMotion() ? 0f : 0.12f * Mth.sin(GuiStyle.time() * 0.15f + i * 1.7f), lit = Mth.clamp(Math.max(hot * 0.7f, flare) + breathe * hot, 0f, 1f);
            g.fill(x, y, x + 6, f, GuiSkin.lerp(COAL, EMBER, lit));
            g.fill(x + 1, y + 1, x + 3, y + 2, GuiSkin.lerp(COAL_LIGHT,0xFFFFD070, lit));
            g.fill(x + 5, y + 1, x + 6, f, LINE);
        }
    }

    /** The mouth of the pot, seen a little from above: water, or the bare inside. */
    private void rim(GuiGraphics g, boolean water, float heat) {
        int cx = left + POT_X, y = top + RIM_Y;
        POT_BACK.draw(g, cx - 38, y - 4);
        if (!water)
            return;
        g.fill(cx - 28, y - 2, cx + 29, y - 1, WATER);
        g.fill(cx - 29, y - 1, cx + 30, y + 1, WATER);
        boolean still = ClientSettings.reduceMotion();
        for (int x = cx - 24 + (still ? 0 : ticks / 6 % 14); x < cx + 20; x += 14)
            g.fill(x, y - 1, x + 5, y, WATER_LIGHT);
        for (int i = 0; i < 6 && heat >= PotionTuning.COOK_TU; i++) {
            int life = still ? 8 + i * 28 : ticks + i * 5, age = life % 14, x = cx - 20 + (i * 17 + life / 14 * 11) % 40, r = age < 6 ? 1 : age < 11 ? 2 : 0;
            if (r > 0) {
                GuiStyle.disc(g, x, y - 3, r, WATER);
                g.fill(x, y - 3 - r, x + 1, y - 2 - r, WATER_LIGHT);
            }
        }
    }

    /** The pot over its spoon and water, its underside lit by the fire. */
    private void pot(GuiGraphics g, float hot, float flare) {
        int x = left + POT_X - 38, y = top + RIM_Y - 4;
        POT.draw(g, x, y);
        float warm = Math.max(hot * 0.55f, flare * 0.9f);
        if (warm <= 0.02f)
            return;
        // The firelight is the pot's own pixels again, tinted, stronger toward the coals.
        RenderSystem.enableBlend();
        for (int row = 36; row < POT.h; row += 4) {
            g.setColor(2.2f, 1.1f, 0.45f, warm * (row - 32) / (POT.h - 32));
            g.blit(POT.file, x, y + row, 0f, row, POT.w, 4, POT.w, POT.h);
        }
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    private void ladle(GuiGraphics g, boolean lit) {
        int cx = left + LADLE_X, y = top + LADLE_Y;
        if (tilt > TILT_POUR) {
            // Water from the lip into the pot: drips as it starts, then a stream, thicker the further it tips.
            float flow = flow();
            int lx = cx + Math.round(17 * Mth.cos(tilt * Mth.DEG_TO_RAD)), ly = y + Math.round(17 * Mth.sin(tilt * Mth.DEG_TO_RAD)), w = 1 + Math.round(flow * 3f);
            for (int i = 0; i < 10; i++)
                if (flow > 0.3f || Math.floorMod(i - ticks, 5) < 2)
                    g.fill(lx + i, ly - 2 + i * i / 10, lx + i + w, ly + 1 + i * i / 10, (i + ticks) % 4 == 0 ? WATER_LIGHT : WATER);
        }
        LADLE.turned(g, cx, y, 46, 3, tilt, lit);
    }

    private void bellows(GuiGraphics g, boolean lit) {
        int hx = left + HINGE_X, hy = top + HINGE_Y;
        float rise = (float) Math.tan(squeeze * Mth.DEG_TO_RAD);
        // The leather, a column at a time: folds fanning out from the hinge, each bulging to a point at the open end.
        for (int i = 12; i < 82; i++) {
            float fold = i * rise / FOLDS, half = fold / 2f * Math.min(1f, (82 - i) / 8f);
            for (int k = 0; k < FOLDS; k++) {
                float mid = hy - (k + 0.5f) * fold;
                int t = Math.round(mid - half), m = Math.round(mid), b = Math.round(mid + half);
                g.fill(hx - i, t, hx - i + 1, m, LEATHER);
                g.fill(hx - i, m, hx - i + 1, b, LEATHER_DARK);
                if (b - t > 3)
                    g.fill(hx - i, b - 1, hx - i + 1, b, LINE);
            }
        }
        BELLOWS_BOTTOM.draw(g, hx - 92, hy - 2, lit);
        BELLOWS_TOP.turned(g, hx, hy, 93, 5, squeeze, lit);
    }
}

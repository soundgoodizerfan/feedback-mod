// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.combat.CastRadialScreen;
import io.github.soundgoodizerfan.feedback.client.combat.CombatKeys;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelCasts;
import io.github.soundgoodizerfan.feedback.combat.skill.StyleHue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The four layouts of the cast HUD, in one look: frosted glass, each cast's symbol, the colour of its style, and a segmented stamina bar.
 * Hero is leaning panes in the bottom right corner, Card a list with names and costs in the top right, Bar small panes over the hotbar, and
 * Strip bare symbols in the top right. Only filled slots are drawn. {@link CastHud} keeps the state (flashes, waits, fade) and calls these.
 */
final class CastLayouts {

    private static final int GAP = 5, KEY_H = 11, BAR_H = 7, FIGURE_H = 16, EDGE = 8;
    /** How far a hero pane and its bar lean to the right, in pixels a pixel of height. */
    private static final float LEAN = 0.12f, BAR_LEAN = 0.35f;
    private static final int WHITE = 0xFFF4F6FA, FAINT = 0xFFC3CBDA, RED = 0xFFFF5A48, GOLD = 0xFFFFD75E;
    /** The smoke laid over the glass: clear enough to see through when a cast is ready, darker when it is not. */
    private static final int SMOKE = 0x70121828, SMOKE_OFF = 0xB0080A12;

    private CastLayouts() {
    }

    // --- hero -------------------------------------------------------------------------------

    /** Big panes where five of them fit right of the hotbar. */
    private static boolean big(GuiGraphics g) {
        return g.guiWidth() >= 650;
    }

    private static int side(GuiGraphics g) {
        return big(g) ? 36 : 20;
    }

    /** How far off the bottom it all stands: on a window too narrow for it beside the hotbar, over the status rows. */
    private static int base(GuiGraphics g) {
        return g.guiWidth() >= 486 ? 3 : 52;
    }

    /** The height the hero layout takes in the corner. */
    static int height(GuiGraphics g) {
        return base(g) + KEY_H + side(g) + 5 + BAR_H + 4 + FIGURE_H + 2;
    }

    static void hero(GuiGraphics g, Minecraft mc, CastState s, double shown, int max, float fade) {
        int side = side(g), slots = filled(s);
        int lean = Math.round(side * LEAN), w = Math.max(slots * (side + GAP) - GAP, big(g) ? 120 : 76);
        int x1 = g.guiWidth() - EDGE - lean, bottom = g.guiHeight() - base(g) - KEY_H, top = bottom - side;
        if (slots > 0)
            Frost.take(g, mc, x1 - w, top, w + lean, side);
        int x = x1 - slots * (side + GAP) + GAP;
        for (int i = 0; i < CastState.SLOTS; i++) {
            if (s.slots().get(i).isEmpty())
                continue;
            pane(g, mc, s, i, x, bottom, side, LEAN, fade);
            key(g, mc, i, x + side / 2, bottom + 2, side + GAP - 2);
            x += side + GAP;
        }
        bar(g, x1 - w, top - 5, w, BAR_H, 2, BAR_LEAN, shown, max);
        figure(g, mc, x1 - w + 2, top - 5 - BAR_H - 4, 0.2f, shown, max);
        FightPips.hud(g, mc, x1 + lean, top - 5 - BAR_H - 4 - 11, true);
    }

    // --- card -------------------------------------------------------------------------------

    /** A glass panel with a row to a cast: symbol, name, key, and under the name its cost or what it waits on; the stamina at the foot. */
    static void card(GuiGraphics g, Minecraft mc, CastState s, double shown, int max, float fade) {
        int w = 116, row = 20, slots = filled(s), h = slots * row + (slots > 0 ? 4 : 0) + 31;
        int x = g.guiWidth() - 6 - w, top = 6 + effects(mc);
        Frost.take(g, mc, x, top, w, h);
        Frost.pane(x, top + h, w, h, 0, fade);
        g.fill(x, top, x + w, top + h, SMOKE);
        g.fillGradient(x, top, x + w, top + 20, 0x30FFFFFF, 0x00FFFFFF);
        g.fill(x, top, x + w, top + 1, 0xB0FFFFFF);
        int y = top + 4;
        for (int i = 0; i < CastState.SLOTS; i++) {
            if (s.slots().get(i).isEmpty())
                continue;
            cardRow(g, mc, s, i, x, y, w, row - 2, fade);
            y += row;
        }
        bar(g, x + 5, top + h - 5, w - 10, 4, 2, 0, shown, max);
        figure(g, mc, x + 5, top + h - 12, 0, shown, max);
        FightPips.hud(g, mc, x + w, top + h + 3, true);
    }

    private static void cardRow(GuiGraphics g, Minecraft mc, CastState s, int i, int x, int y, int w, int h, float fade) {
        String tech = s.slots().get(i);
        int wait = wait(s, i), hue = hue(tech);
        boolean poor = poor(s, tech), off = wait != 0 || poor;
        if (off)
            g.fill(x, y, x + w, y + h, 0x70060810);
        g.fill(x, y, x + 2, y + h, wait != 0 ? hue & 0x70FFFFFF : poor ? RED : hue);
        symbol(g, mc, tech, x + 13, y + h / 2f, 24, WHITE, wait != 0 ? 0.4f : poor ? 0.5f : 1f, fade);
        String key = mc.font.plainSubstrByWidth(CombatKeys.castLabel(i).getString(), 30);
        int keyX = x + w - 5 - mc.font.width(key);
        g.drawString(mc.font, key, keyX, y + 1, i == CastRadialScreen.selected() ? GOLD : FAINT, true);
        String name = name(tech);
        int charges = charges(mc, tech);
        g.drawString(mc.font, mc.font.plainSubstrByWidth(charges > 1 ? name + " x" + charges : name, keyX - x - 28), x + 25, y + 1, off ? FAINT : WHITE, true);
        var cast = Casts.find(tech);
        if (wait != 0)
            g.drawString(mc.font, wait >= 10 ? Component.literal(seconds(wait) + "s") : why(wait), x + 25, y + 10, GOLD, true);
        else if (cast != null && cast.cost() > 0)
            g.drawString(mc.font, Integer.toString((int) cast.cost()), x + 25, y + 10, poor ? RED : FAINT, true);
        flashes(g, i, x, y, w, h);
    }

    // --- bar --------------------------------------------------------------------------------

    /** Small panes in the middle over the hotbar's status rows, the stamina bar on top of them. */
    static void row(GuiGraphics g, Minecraft mc, CastState s, double shown, int max, float fade) {
        int side = 22, gap = 3, slots = filled(s), w = Math.max(slots, 4) * (side + gap) - gap;
        int x0 = (g.guiWidth() - w) / 2, bottom = g.guiHeight() - 72, top = bottom - side;
        if (slots > 0)
            Frost.take(g, mc, x0, top, w, side);
        int x = (g.guiWidth() - slots * (side + gap) + gap) / 2;
        for (int i = 0; i < CastState.SLOTS; i++) {
            if (s.slots().get(i).isEmpty())
                continue;
            pane(g, mc, s, i, x, bottom, side, 0, fade);
            key(g, mc, i, x + side / 2, bottom + 2, side + gap - 2);
            x += side + gap;
        }
        bar(g, x0, top - 3, w, 4, 2, 0, shown, max);
        String now = Integer.toString(Math.round((float) shown * max));
        g.drawString(mc.font, now, x0 - 4 - mc.font.width(now), top - 9, shown < 0.25 ? RED : WHITE, true);
        FightPips.hud(g, mc, x0, top - 9 - 11, false);
    }

    // --- strip ------------------------------------------------------------------------------

    /** Bare symbols in their styles' colours in the top right, a thin stamina bar under them. */
    static void strip(GuiGraphics g, Minecraft mc, CastState s, double shown, int max, float fade) {
        int side = 16, gap = 7, slots = filled(s), w = Math.max(slots, 4) * (side + gap) - gap;
        int x1 = g.guiWidth() - 7, top = 6 + effects(mc), x = x1 - slots * (side + gap) + gap;
        for (int i = 0; i < CastState.SLOTS; i++) {
            String tech = s.slots().get(i);
            if (tech.isEmpty())
                continue;
            int wait = wait(s, i);
            float cx = x + side / 2f, cy = top + side / 2f;
            symbol(g, mc, tech, cx, cy, 24, hue(tech), wait != 0 ? 0.35f : poor(s, tech) ? 0.45f : 1f, fade);
            if (wait >= 10)
                centred(g, mc, Integer.toString(seconds(wait)), cx, cy, side);
            else if (wait != 0)
                words(g, mc, why(wait), cx, cy, side);
            int charges = charges(mc, tech);
            if (charges > 1)
                g.drawString(mc.font, Integer.toString(charges), x + side + 2 - mc.font.width(Integer.toString(charges)), top - 2, WHITE, true);
            key(g, mc, i, x + side / 2, top + side + 2, side + gap - 1);
            flashes(g, i, x - 1, top - 1, side + 2, side + 2);
            x += side + gap;
        }
        int foot = top + (slots > 0 ? side + 15 : 2);
        bar(g, x1 - w, foot, w, 2, 1, 0, shown, max);
        FightPips.hud(g, mc, x1, foot + 3, true);
    }

    // --- what a slot says -------------------------------------------------------------------

    private static int filled(CastState s) {
        int n = 0;
        for (String t : s.slots())
            if (!t.isEmpty())
                n++;
        return n;
    }

    /** What slot {@code i} waits on, as {@link CastState#waits} has it: 0 nothing, from 10 up a timer, else a deed. */
    private static int wait(CastState s, int i) {
        return i < s.waits().size() ? s.waits().get(i) : 0;
    }

    /** The seconds left on a timer's wait, which comes in steps of five ticks from ten up. */
    private static int seconds(int wait) {
        return ((wait - 10) * 5 + 19) / 20;
    }

    private static Component why(int wait) {
        return Component.translatable("hud.feedback.cast.wait." + (wait == Casts.WRONG_GEAR ? "gear" : wait == 1 ? "strike" : wait == 2 ? "parry" : "stagger"));
    }

    private static boolean poor(CastState s, String tech) {
        var cast = Casts.find(tech);
        return cast == null || !CastHud.afford(s, cast);
    }

    private static int hue(String tech) {
        return 0xFF000000 | StyleHue.ofTechnique(tech, 0xE8EDF5);
    }

    private static String name(String tech) {
        return Component.translatableWithFallback("skill.feedback.move." + tech, tech).getString();
    }

    private static int charges(Minecraft mc, String tech) {
        return JewelCasts.is(tech) ? JewelCasts.charges(mc.player, tech) : 1;
    }

    /** How far down the top right corner the game's effect icons reach: a row for the good ones, one under it for the bad. */
    private static int effects(Minecraft mc) {
        int reach = 0;
        for (var e : mc.player.getActiveEffects())
            if (e.showIcon())
                reach = Math.max(reach, e.getEffect().value().isBeneficial() ? 26 : 52);
        return reach;
    }

    // --- stamina ----------------------------------------------------------------------------

    /** The bar with its foot at {@code foot}: a segment to every ten points (twenty on a long one), red under a quarter. */
    private static void bar(GuiGraphics g, int x, int foot, int w, int h, int gap, float lean, double shown, int max) {
        int each = max > 200 ? 20 : 10, n = Mth.positiveCeilDiv(max, each);
        float points = (float) shown * max;
        int lit = shown < 0.25 ? RED : WHITE;
        lean(g, x, foot, lean);
        if (h <= 4)
            g.fill(-1, -h - 1, w + 1, 1, 0x90101420); // a thin bar lies in a dark trough, or it is lost over snow
        for (int i = 0; i < n; i++) {
            int a = i * (w + gap) / n, b = (i + 1) * (w + gap) / n - gap;
            int full = Math.round((b - a) * Mth.clamp((points - i * each) / Math.min(each, max - i * each), 0f, 1f));
            g.fill(a + 1, 1 - h, b + 1, 1, 0x60000000);
            g.fill(a, -h, b, 0, 0x8C141824);
            g.fill(a, -h, a + full, 0, lit);
            if (h > 4)
                g.fill(a, -2, a + full, 0, 0x28000030); // a shaded foot, so a lit segment has a thickness
        }
        CastHud.flash(g, -1, -h - 1, w + 2, h + 2, RED, CastHud.tiredAt, CastHud.DENY_MS);
        g.pose().popPose();
    }

    /** The stamina in big digits standing on {@code foot}, its maximum small beside it. */
    private static void figure(GuiGraphics g, Minecraft mc, int x, int foot, float lean, double shown, int max) {
        String now = Integer.toString(Math.round((float) shown * max));
        lean(g, x, foot, lean);
        g.pose().pushPose();
        g.pose().scale(2, 2, 1);
        g.drawString(mc.font, now, 0, -8, shown < 0.25 ? RED : WHITE, true);
        g.pose().popPose();
        g.pose().popPose();
        g.drawString(mc.font, Integer.toString(max), x + mc.font.width(now) * 2 + 5, foot - 9, 0xFFD3DAE8, true);
    }

    /** Moves the origin to (x, y) and leans what is drawn above it to the right; the caller pops the pose. */
    private static void lean(GuiGraphics g, float x, float y, float by) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(new Matrix4f().m10(-by));
    }

    // --- a pane -----------------------------------------------------------------------------

    /** The key under a cast, gold for the slot the cast radial has picked. */
    private static void key(GuiGraphics g, Minecraft mc, int slot, int cx, int y, int most) {
        String key = mc.font.plainSubstrByWidth(CombatKeys.castLabel(slot).getString(), most);
        g.drawString(mc.font, key, cx - mc.font.width(key) / 2, y, slot == CastRadialScreen.selected() ? GOLD : WHITE, true);
    }

    /** A cast's two flashes: its press did nothing, and it has come ready again. */
    private static void flashes(GuiGraphics g, int i, int x, int y, int w, int h) {
        CastHud.flash(g, x, y, w, h, RED, CastHud.deniedAt[i], CastHud.DENY_MS);
        CastHud.flash(g, x, y, w, h, 0xFFFFFF, CastHud.readyAt[i], CastHud.READY_MS);
    }

    private static void pane(GuiGraphics g, Minecraft mc, CastState s, int i, int x, int bottom, int side, float lean, float fade) {
        String tech = s.slots().get(i);
        int wait = wait(s, i);
        boolean poor = poor(s, tech), off = wait != 0 || poor;
        int foot = side >= 36 ? 3 : 2;
        Frost.pane(x, bottom, side, side, lean, fade);
        lean(g, x, bottom, lean);
        g.fill(0, -side, side, 0, off ? SMOKE_OFF : SMOKE);
        g.fillGradient(0, -side, side, -side / 2, 0x38FFFFFF, 0x00FFFFFF);
        g.fill(0, -side, side, 1 - side, 0xB0FFFFFF); // the lit top edge
        float cx = side / 2f, cy = -side / 2f - foot / 2f;
        symbol(g, mc, tech, cx, cy, side == 22 ? 24 : side, WHITE, wait >= 10 ? 0.25f : wait != 0 ? 0.16f : poor ? 0.5f : 1f, fade);
        if (wait >= 10) {
            // Light climbs the pane as the timer runs, and the seconds stand over it.
            int climbed = Math.round(side * (1f - (wait - 10) / (float) Math.max(1, CastHud.longest[i] - 10)));
            g.fill(0, -Mth.clamp(climbed, 0, side), side, 0, 0x38FFFFFF);
            centred(g, mc, Integer.toString(seconds(wait)), cx, cy, side);
        } else if (wait != 0)
            words(g, mc, why(wait), cx, cy, side);
        g.fill(0, -foot, side, 0, wait == 0 && poor ? RED : hue(tech) & (off ? 0x70FFFFFF : 0xFFFFFFFF));
        int charges = charges(mc, tech);
        if (charges > 1)
            g.drawString(mc.font, Integer.toString(charges), side - 1 - mc.font.width(Integer.toString(charges)), 2 - side, WHITE, true);
        flashes(g, i, 0, -side, side, side);
        g.pose().popPose();
    }

    /** Text in the middle of a box {@code side} wide, as big as fits it at a whole number of screen pixels to a texel. */
    private static void centred(GuiGraphics g, Minecraft mc, String text, float cx, float cy, int side) {
        double gui = mc.getWindow().getGuiScale();
        float k = (float) (Math.max(1, Math.floor(side * gui * Math.min(0.6 / 7, 0.8 / mc.font.width(text)))) / gui);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(k, k, 1);
        g.pose().translate((1 - mc.font.width(text)) / 2f, -3.5f, 0);
        g.drawString(mc.font, text, 0, 0, WHITE, true);
        g.pose().popPose();
    }

    /** What a cast waits on, in lines as wide as a big pane; a small one draws them at half size. */
    private static void words(GuiGraphics g, Minecraft mc, Component why, float cx, float cy, int side) {
        var lines = mc.font.split(why, 36);
        float size = side >= 36 ? 1f : 0.5f;
        for (int l = 0; l < lines.size(); l++) {
            g.pose().pushPose();
            g.pose().translate(cx, cy + (l - (lines.size() - 1) / 2f) * 9 * size, 0);
            g.pose().scale(size, size, 1);
            g.drawString(mc.font, lines.get(l), -mc.font.width(lines.get(l)) / 2, -4, GOLD, true);
            g.pose().popPose();
        }
    }

    // --- symbols ----------------------------------------------------------------------------

    /** Each cast's symbol, white on nothing and tinted here; empty for a cast with none. */
    private static final Map<String, Optional<ResourceLocation>> SYMBOLS = new HashMap<>();

    /**
     * The symbol in {@code hue}, centred on a point with a shadow under it, as big as suits a box {@code side} wide at a whole number of
     * screen pixels to a texel so that it stays crisp; a cast without one shows its first letter.
     */
    private static void symbol(GuiGraphics g, Minecraft mc, String tech, float cx, float cy, int side, int hue, float alpha, float fade) {
        var tex = SYMBOLS.computeIfAbsent(tech, CastLayouts::find);
        if (tex.isEmpty()) {
            if (alpha >= 0.4f) // fainter, something else stands over it
                centred(g, mc, name(tech).substring(0, 1), cx, cy, side);
            return;
        }
        double gui = mc.getWindow().getGuiScale();
        float texel = (float) (Math.max(1, Math.floor(side * gui * 0.68 / 16)) / gui), size = 16 * texel;
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(cx - size / 2, cy - size / 2, 0);
        g.pose().scale(texel, texel, 1);
        if (alpha >= 1f) {
            g.setColor(0.03f, 0.05f, 0.1f, 0.6f * fade);
            g.pose().pushPose();
            g.pose().translate(0.7f, 0.7f, 0);
            g.blit(tex.get(), 0, 0, 16, 16, 0, 0, 1, 1, 1, 1);
            g.pose().popPose();
        }
        g.setColor((hue >> 16 & 0xFF) / 255f, (hue >> 8 & 0xFF) / 255f, (hue & 0xFF) / 255f, alpha * fade);
        g.blit(tex.get(), 0, 0, 16, 16, 0, 0, 1, 1, 1, 1);
        g.setColor(1f, 1f, 1f, fade);
        g.pose().popPose();
    }

    private static Optional<ResourceLocation> find(String tech) {
        ResourceLocation tex = Feedback.id("textures/gui/symbol/" + tech + ".png");
        return Minecraft.getInstance().getResourceManager().getResource(tex).map(r -> tex);
    }

    // --- the glass --------------------------------------------------------------------------

    /**
     * The picture behind the glass, blurred: that part of the frame is halved down to a sixteenth and doubled back up to a quarter on the
     * graphics card, each step smoothing. Six small copies a frame, taken only while a layout with glass is showing.
     */
    private static final class Frost {

        private static final int STEPS = 4, LAST = 1, MARGIN = 8;
        private static final TextureTarget[] LEVELS = new TextureTarget[STEPS];
        private static int x, y, w, h;

        /** Takes the box at (gx, gy), in GUI pixels, and a margin round it; what is drawn by then is seen through the glass. */
        static void take(GuiGraphics g, Minecraft mc, int gx, int gy, int gw, int gh) {
            g.flush();
            RenderTarget main = mc.getMainRenderTarget();
            double gui = mc.getWindow().getGuiScale();
            x = Math.max(0, gx - MARGIN);
            y = Math.max(0, gy - MARGIN);
            w = Math.min(g.guiWidth(), gx + gw + MARGIN) - x;
            h = Math.min(g.guiHeight(), gy + gh + MARGIN) - y;
            int px = (int) (x * gui), pw = Math.min((int) (w * gui), main.width - px), ph = (int) (h * gui), py = Math.max(0, main.height - (int) (y * gui) - ph);
            int from = main.frameBufferId, fx = px, fy = py, fw = pw, fh = ph;
            for (int i = 0; i < STEPS; i++) {
                int lw = Math.max(1, pw >> i + 1), lh = Math.max(1, ph >> i + 1);
                if (LEVELS[i] == null)
                    LEVELS[i] = new TextureTarget(lw, lh, false, Minecraft.ON_OSX);
                else if (LEVELS[i].width != lw || LEVELS[i].height != lh)
                    LEVELS[i].resize(lw, lh, Minecraft.ON_OSX);
                copy(from, fx, fy, fw, fh, LEVELS[i]);
                from = LEVELS[i].frameBufferId;
                fx = fy = 0;
                fw = lw;
                fh = lh;
            }
            for (int i = STEPS - 2; i >= LAST; i--)
                copy(LEVELS[i + 1].frameBufferId, 0, 0, LEVELS[i + 1].width, LEVELS[i + 1].height, LEVELS[i]);
            LEVELS[LAST].setFilterMode(GL11.GL_LINEAR);
            // The sky is see-through in the main picture (fog clears it with alpha 0): make the glass opaque.
            LEVELS[LAST].bindWrite(false);
            GL11.glColorMask(false, false, false, true);
            GL11.glClearColor(0f, 0f, 0f, 1f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glColorMask(true, true, true, true);
            main.bindWrite(true);
        }

        private static void copy(int from, int fx, int fy, int fw, int fh, RenderTarget to) {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
            GlStateManager._glBlitFrameBuffer(fx, fy, fx + fw, fy + fh, 0, 0, to.width, to.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
        }

        /** A pane of the glass with its bottom left corner at (px, bottom), leaning to the right by {@code lean}. */
        static void pane(int px, int bottom, int pw, int ph, float lean, float fade) {
            RenderSystem.enableBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, LEVELS[LAST].getColorTextureId());
            RenderSystem.setShaderColor(1f, 1f, 1f, fade);
            var b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            float over = ph * lean, top = bottom - ph;
            corner(b, px + over, top);
            corner(b, px, bottom);
            corner(b, px + pw, bottom);
            corner(b, px + pw + over, top);
            BufferUploader.drawWithShader(b.buildOrThrow());
        }

        private static void corner(BufferBuilder b, float cx, float cy) {
            b.addVertex(cx, cy, 0).setUv((cx - x) / w, 1f - (cy - y) / h);
        }
    }
}

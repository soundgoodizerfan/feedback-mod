// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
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
 * The cast HUD's hero layout: leaning panes of frosted glass in the bottom right corner, each with its cast's symbol in white, the colour of
 * its style along the foot and its key under it, and over them the stamina as a figure and a leaning segmented bar. {@link CastHud} keeps the
 * state (flashes, waits, fade) and calls this to draw it.
 */
final class HeroHud {

    private static final int GAP = 5, KEY_H = 11, BAR_H = 7, FIGURE_H = 16, EDGE = 8;
    /** How far a pane and the bar lean to the right, in pixels a pixel of height. */
    private static final float LEAN = 0.12f, BAR_LEAN = 0.35f;
    private static final int WHITE = 0xFFF4F6FA, RED = 0xFFFF5A48, GOLD = 0xFFFFD75E;
    /** The smoke laid over the glass: clear enough to see through when a cast is ready, darker when it is not. */
    private static final int SMOKE = 0x70121828, SMOKE_OFF = 0xB0080A12;

    private HeroHud() {
    }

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

    /** The height taken in the corner. */
    static int height(GuiGraphics g) {
        return base(g) + KEY_H + side(g) + 5 + BAR_H + 4 + FIGURE_H + 2;
    }

    static void render(GuiGraphics g, Minecraft mc, CastState s, double shown, int max, float fade) {
        int side = side(g), slots = (int) s.slots().stream().filter(t -> !t.isEmpty()).count();
        int lean = Math.round(side * LEAN), w = Math.max(slots * (side + GAP) - GAP, big(g) ? 120 : 76);
        int x1 = g.guiWidth() - EDGE - lean, bottom = g.guiHeight() - base(g) - KEY_H, top = bottom - side;
        if (slots > 0) {
            g.flush(); // what is already drawn is seen through the glass
            Frost.take(mc, x1 - w - 8, top - 8, w + lean + 16, side + 16);
        }
        int x = x1 - slots * (side + GAP) + GAP;
        for (int i = 0; i < CastState.SLOTS; i++) {
            if (s.slots().get(i).isEmpty())
                continue;
            pane(g, mc, s, i, x, bottom, side, fade);
            key(g, mc, i, x + side / 2, bottom + 2, side + GAP - 2);
            x += side + GAP;
        }
        stamina(g, mc, x1 - w, top - 5, w, shown, max);
        FightPips.hud(g, mc, x1 + lean, top - 5 - BAR_H - 4 - 11, true);
    }

    // --- stamina ----------------------------------------------------------------------------

    /** The bar, a segment to every ten points (twenty on a long bar), with its foot at {@code foot}, and the figure over it. */
    private static void stamina(GuiGraphics g, Minecraft mc, int x, int foot, int w, double shown, int max) {
        int each = max > 200 ? 20 : 10, n = Mth.positiveCeilDiv(max, each);
        float points = (float) shown * max;
        int lit = shown < 0.25 ? RED : WHITE;
        lean(g, x, foot, BAR_LEAN);
        for (int i = 0; i < n; i++) {
            int a = i * (w + 2) / n, b = (i + 1) * (w + 2) / n - 2;
            int full = Math.round((b - a) * Mth.clamp((points - i * each) / Math.min(each, max - i * each), 0f, 1f));
            g.fill(a + 1, 1 - BAR_H, b + 1, 1, 0x60000000);
            g.fill(a, -BAR_H, b, 0, 0x8C141824);
            g.fill(a, -BAR_H, a + full, 0, lit);
            g.fill(a, -2, a + full, 0, 0x28000030); // a shaded foot, so a lit segment has a thickness
        }
        CastHud.flash(g, -1, -BAR_H - 1, w + 2, BAR_H + 2, RED, CastHud.tiredAt, CastHud.DENY_MS);
        g.pose().popPose();
        String now = Integer.toString(Math.round(points)), of = Integer.toString(max);
        int y = foot - BAR_H - 4;
        lean(g, x + 2, y, 0.2f);
        g.pose().pushPose();
        g.pose().scale(2, 2, 1);
        g.drawString(mc.font, now, 0, -8, lit, true);
        g.pose().popPose();
        g.pose().popPose();
        g.drawString(mc.font, of, x + 2 + mc.font.width(now) * 2 + 5, y - 9, 0xFFD3DAE8, true);
    }

    /** Moves the origin to (x, y) and leans what is drawn above it to the right; the caller pops the pose. */
    private static void lean(GuiGraphics g, float x, float y, float by) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(new Matrix4f().m10(-by));
    }

    // --- a pane -----------------------------------------------------------------------------

    /** The key under a pane, gold for the slot the cast radial has picked. */
    private static void key(GuiGraphics g, Minecraft mc, int slot, int cx, int y, int most) {
        String key = mc.font.plainSubstrByWidth(CombatKeys.castLabel(slot).getString(), most);
        g.drawString(mc.font, key, cx - mc.font.width(key) / 2, y, slot == CastRadialScreen.selected() ? GOLD : WHITE, true);
    }

    private static void pane(GuiGraphics g, Minecraft mc, CastState s, int i, int x, int bottom, int side, float fade) {
        String tech = s.slots().get(i);
        var cast = Casts.find(tech);
        int wait = i < s.waits().size() ? s.waits().get(i) : 0;
        boolean poor = cast == null || !CastHud.afford(s, cast), off = wait != 0 || poor;
        int foot = side >= 36 ? 3 : 2;
        Frost.pane(x, bottom, side, LEAN, fade);
        lean(g, x, bottom, LEAN);
        g.fill(0, -side, side, 0, off ? SMOKE_OFF : SMOKE);
        g.fillGradient(0, -side, side, -side / 2, 0x38FFFFFF, 0x00FFFFFF);
        g.fill(0, -side, side, 1 - side, 0xB0FFFFFF); // the lit top edge
        float cx = side / 2f, cy = -side / 2f - foot / 2f;
        if (wait < 10 && wait != 0)
            symbol(g, mc, tech, cx, cy, side, 0.16f, fade);
        else
            symbol(g, mc, tech, cx, cy, side, wait != 0 ? 0.25f : poor ? 0.5f : 1f, fade);
        if (wait >= 10) {
            // Light climbs the pane as the timer runs, and the seconds stand over it.
            int climbed = Math.round(side * (1f - (wait - 10) / (float) Math.max(1, CastHud.longest[i] - 10)));
            g.fill(0, -Mth.clamp(climbed, 0, side), side, 0, 0x38FFFFFF);
            centred(g, mc, Integer.toString(((wait - 10) * 5 + 19) / 20), cx, cy, side);
        } else if (wait != 0)
            words(g, mc, Component.translatable("hud.feedback.cast.wait." + (wait == Casts.WRONG_GEAR ? "gear" : wait == 1 ? "strike" : wait == 2 ? "parry" : "stagger")), cx, cy, side);
        g.fill(0, -foot, side, 0, wait == 0 && poor ? RED : (off ? 0x70000000 : 0xFF000000) | StyleHue.ofTechnique(tech, 0xE8EDF5));
        int charges = JewelCasts.is(tech) ? JewelCasts.charges(mc.player, tech) : 1;
        if (charges > 1)
            g.drawString(mc.font, Integer.toString(charges), side - 1 - mc.font.width(Integer.toString(charges)), 2 - side, WHITE, true);
        CastHud.flash(g, 0, -side, side, side, RED, CastHud.deniedAt[i], CastHud.DENY_MS);
        CastHud.flash(g, 0, -side, side, side, 0xFFFFFF, CastHud.readyAt[i], CastHud.READY_MS);
        g.pose().popPose();
    }

    /** Text in the middle of a pane, as big as fits it at a whole number of screen pixels to a texel. */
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
        float size = side / 36f > 0.9f ? 1f : 0.5f;
        for (int l = 0; l < lines.size(); l++) {
            g.pose().pushPose();
            g.pose().translate(cx, cy + (l - (lines.size() - 1) / 2f) * 9 * size, 0);
            g.pose().scale(size, size, 1);
            g.drawString(mc.font, lines.get(l), -mc.font.width(lines.get(l)) / 2, -4, GOLD, true);
            g.pose().popPose();
        }
    }

    // --- symbols ----------------------------------------------------------------------------

    /** Each cast's symbol, white on nothing; empty for a cast with none. */
    private static final Map<String, Optional<ResourceLocation>> SYMBOLS = new HashMap<>();

    /** The symbol centred on a point with a shadow under it, a whole number of screen pixels to a texel so that it stays crisp; a cast without one shows its first letter. */
    private static void symbol(GuiGraphics g, Minecraft mc, String tech, float cx, float cy, int side, float alpha, float fade) {
        var tex = SYMBOLS.computeIfAbsent(tech, HeroHud::find);
        if (tex.isEmpty()) {
            if (alpha >= 0.5f)
                centred(g, mc, Component.translatableWithFallback("skill.feedback.move." + tech, tech).getString(1), cx, cy, side);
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
        g.setColor(1f, 1f, 1f, alpha * fade);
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
     * The picture behind the panes, blurred: the corner of the frame is halved down to a sixteenth and doubled back up to a quarter on the
     * graphics card, each step smoothing. Six small copies a frame, taken only while this layout has a cast to show.
     */
    private static final class Frost {

        private static final int STEPS = 4, LAST = 1;
        private static final TextureTarget[] LEVELS = new TextureTarget[STEPS];
        private static int x, y, w, h;

        /** Takes the corner at (x, y), in GUI pixels. */
        static void take(Minecraft mc, int gx, int gy, int gw, int gh) {
            RenderTarget main = mc.getMainRenderTarget();
            double gui = mc.getWindow().getGuiScale();
            x = Math.max(0, gx);
            y = Math.max(0, gy);
            w = gw + gx - x;
            h = gh + gy - y;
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

        /** A leaning pane of the glass with its bottom left corner at (px, bottom). */
        static void pane(int px, int bottom, int side, float lean, float fade) {
            RenderSystem.enableBlend();
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, LEVELS[LAST].getColorTextureId());
            RenderSystem.setShaderColor(1f, 1f, 1f, fade);
            var b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            float over = side * lean, top = bottom - side;
            corner(b, px + over, top);
            corner(b, px, bottom);
            corner(b, px + side, bottom);
            corner(b, px + side + over, top);
            BufferUploader.drawWithShader(b.buildOrThrow());
        }

        private static void corner(com.mojang.blaze3d.vertex.BufferBuilder b, float cx, float cy) {
            b.addVertex(cx, cy, 0).setUv((cx - x) / w, 1f - (cy - y) / h);
        }
    }
}

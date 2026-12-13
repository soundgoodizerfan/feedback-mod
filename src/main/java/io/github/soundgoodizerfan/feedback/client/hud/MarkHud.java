// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.combat.cast.CastPayloads;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;

import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * Mark and fire's picker, drawn like VATS over the live world: a dim bracket on every creature the sights can pick, a bright one
 * on the pick with its body split into head, chest, legs and feet bands (the picked band lit) and the chance a round finds each,
 * a number on every queued shot, and a strip at the bottom with a pip per round, the time left and the stamina.
 */
public final class MarkHud {

    private static final GuiSkin SKIN = GuiSkin.VANILLA;
    /** Where each part's band starts and ends down the body, head to feet. */
    private static final float[] TOP = {0f, 0.2f, 0.5f, 0.75f}, BOTTOM = {0.2f, 0.5f, 0.75f, 1f};
    private static CastPayloads.MarkState state;

    private MarkHud() {
    }

    public static void take(CastPayloads.MarkState s) {
        state = s.on() ? s : null;
    }

    /** Whether a volley is being laid, so the keys and clicks belong to the picker. */
    public static boolean active() {
        return state != null;
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Feedback.id("mark_and_fire"), MarkHud::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        CastPayloads.MarkState s = state;
        if (s == null || !SizeUpHud.viewReady() || mc.player == null || mc.level == null || mc.options.hideGui)
            return;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        boolean calm = ClientSettings.reduceMotion();
        for (int id : s.cands()) {
            if (!(mc.level.getEntity(id) instanceof LivingEntity t) || !t.isAlive())
                continue;
            float[] box = screenBox(t, pt, cam, g);
            if (box == null)
                continue;
            int x0 = Math.round(box[0]) - 3, y0 = Math.round(box[1]) - 3, x1 = Math.round(box[2]) + 3, y1 = Math.round(box[3]) + 3;
            boolean picked = id == s.sel();
            float pulse = picked && !calm ? 0.75f + 0.25f * Mth.sin(Util.getMillis() / 110f) : 1f;
            int c = (Math.round((picked ? 255 : 110) * pulse) << 24) | (picked ? SKIN.warn() : SKIN.accent()) & 0xFFFFFF;
            bracket(g, x0, y0, x1, y1, c);
            if (picked)
                bands(g, mc, s, x0, y0, x1, y1, c);
            int n = 0;
            for (int q : s.queue())
                if (q >> 3 == id) {
                    int px = x0 + 2 + n * 9;
                    g.fill(px, y0 - 11, px + 8, y0 - 2, (0xCC << 24) | SKIN.warn() & 0xFFFFFF);
                    g.drawString(mc.font, Integer.toString(s.queue().indexOf(q) + 1), px + 2, y0 - 10, 0xFF101010, false);
                    n++;
                }
        }
        strip(g, mc, s);
    }

    /** The picked creature's bands, the picked one lit, each with the chance a round finds it; a body with no parts to pick gets one figure. */
    private static void bands(GuiGraphics g, Minecraft mc, CastPayloads.MarkState s, int x0, int y0, int x1, int y1, int c) {
        if (s.chances().isEmpty())
            return;
        if (s.chances().size() == 1) {
            g.drawString(mc.font, pct(s.chances().get(0)), x1 + 5, (y0 + y1) / 2 - 4, c, false);
            return;
        }
        for (int i = 0; i < 4; i++) {
            int sy0 = Math.round(Mth.lerp(TOP[i], y0, y1)), sy1 = Math.round(Mth.lerp(BOTTOM[i], y0, y1));
            boolean on = i == s.part();
            g.fill(x0 + 2, sy0, x1 - 2, sy1, ((on ? 0x50 : 0x14) << 24) | c & 0xFFFFFF);
            g.fill(x0 + 2, sy0, x1 - 2, sy0 + 1, on ? c : (0x60 << 24) | c & 0xFFFFFF);
            g.drawString(mc.font, pct(s.chances().get(i)), x1 + 5, (sy0 + sy1) / 2 - 4, on ? c : (0xA0 << 24) | SKIN.dim() & 0xFFFFFF, false);
        }
    }

    private static String pct(float chance) {
        return Math.round(chance * 100) + "%";
    }

    /** The queue strip: a pip per round (lit when queued), the time left under it, and the stamina beside it. */
    private static void strip(GuiGraphics g, Minecraft mc, CastPayloads.MarkState s) {
        int w = s.max() * 8, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 62;
        for (int i = 0; i < s.max(); i++)
            g.fill(x + i * 8, y, x + i * 8 + 6, y + 6, i < s.queue().size() ? (0xFF << 24) | SKIN.warn() & 0xFFFFFF : (0x80 << 24) | SKIN.dim() & 0xFFFFFF);
        g.fill(x, y + 8, x + Math.round(w * Mth.clamp(s.left() / 120f, 0f, 1f)), y + 9, (0xFF << 24) | SKIN.accent() & 0xFFFFFF);
        CastState cs = CastState.of(mc.player);
        g.drawString(mc.font, Component.translatable("hud.feedback.mark.stamina", cs.stamina()), x + w + 6, y - 1, (0xFF << 24) | SKIN.ink() & 0xFFFFFF, false);
    }

    private static float[] screenBox(LivingEntity t, float pt, Vec3 cam, GuiGraphics g) {
        AABB b = t.getBoundingBox().move(t.getPosition(pt).subtract(t.position()));
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            float[] p = SizeUpHud.project(new Vec3((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ),
                    cam, g.guiWidth(), g.guiHeight());
            if (p == null)
                return null;
            x0 = Math.min(x0, p[0]);
            y0 = Math.min(y0, p[1]);
            x1 = Math.max(x1, p[0]);
            y1 = Math.max(y1, p[1]);
        }
        return new float[] {x0, y0, x1, y1};
    }

    private static void bracket(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
        int l = Math.max(4, Math.min(10, (x1 - x0) / 3));
        g.fill(x0, y0, x0 + l, y0 + 1, c);
        g.fill(x0, y0, x0 + 1, y0 + l, c);
        g.fill(x1 - l, y0, x1, y0 + 1, c);
        g.fill(x1 - 1, y0, x1, y0 + l, c);
        g.fill(x0, y1 - 1, x0 + l, y1, c);
        g.fill(x0, y1 - l, x0 + 1, y1, c);
        g.fill(x1 - l, y1 - 1, x1, y1, c);
        g.fill(x1 - 1, y1 - l, x1, y1, c);
    }
}

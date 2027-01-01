// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.cast.JewelCasts;
import io.github.soundgoodizerfan.feedback.client.combat.CastRadialScreen;
import io.github.soundgoodizerfan.feedback.client.combat.CombatKeys;
import io.github.soundgoodizerfan.feedback.client.gui.Gauge;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.client.screen.StyleScreen;

import net.minecraft.client.DeltaTracker;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * The stamina bar and the three cast slots: each slot shows its key and technique, and dims when the
 * stamina in the bar cannot pay for it. Drawn as a corner card, a bar above the hotbar, a bare strip or a hero shooter's icon tiles
 * ({@link ClientSettings.CastLayout}), and fading out of combat ({@link ClientSettings#castIdleOpacity()}).
 */
public final class CastHud {

    private static final GuiSkin SKIN = GuiSkin.VANILLA;
    private static final int BAR_W = 96, BAR_H = 5, CHIP_H = 12;

    private static double shown = -1;
    private static float fade = 1f;
    private static long lastActive;

    /** How long a chip or the bar flashes, in ms. */
    private static final int DENY_MS = 350, READY_MS = 500;
    /** Per slot, when its press last did nothing and when its cast last came ready again; and when the bar was last too low for a press. */
    private static final long[] deniedAt = new long[CastState.SLOTS], readyAt = new long[CastState.SLOTS];
    private static long tiredAt;
    /** Per slot, the longest a running timer has read since it began: what a tile's shade is measured against. */
    private static final int[] longest = new int[CastState.SLOTS];
    /** Whether a cast has an icon; the textures do not change while the game runs. */
    private static final Map<String, Boolean> ICONS = new HashMap<>();
    /** The state last drawn, to see a wait end. */
    private static CastState seen = CastState.EMPTY;

    private CastHud() {
    }

    /** The server says the press on {@code slot} did nothing: a click, and what was in the way flashes (the bar if it was {@code tired}, else the chip). */
    public static void denied(int slot, boolean tired) {
        var p = Minecraft.getInstance().player;
        if (p == null || slot < 0 || slot >= CastState.SLOTS)
            return;
        CombatKeys.deny(p);
        long now = net.minecraft.Util.getMillis();
        lastActive = now; // a faded HUD comes back to say it
        if (tired)
            tiredAt = now;
        else
            deniedAt[slot] = now;
    }

    /** Notes the casts whose wait has just ended. A slot whose cast changed, or whose gear came back in hand, did not come ready. */
    private static void watch(CastState s, long now) {
        if (s == seen)
            return;
        for (int i = 0; i < Math.min(CastState.SLOTS, Math.min(s.waits().size(), seen.waits().size())); i++)
            if (s.waits().get(i) == 0 && seen.waits().get(i) != 0 && seen.waits().get(i) != Casts.WRONG_GEAR && s.slots().get(i).equals(seen.slots().get(i)))
                readyAt[i] = now;
        for (int i = 0; i < Math.min(CastState.SLOTS, s.waits().size()); i++) {
            int wait = s.waits().get(i);
            boolean same = s.slots().get(i).equals(seen.slots().get(i));
            longest[i] = wait < 10 ? 0 : same ? Math.max(longest[i], wait) : wait;
        }
        seen = s;
    }

    /** A flash of {@code rgb} over the box, begun at {@code at} and fading over {@code ms}. */
    private static void flash(GuiGraphics g, int x, int y, int w, int h, int rgb, long at, int ms) {
        long age = net.minecraft.Util.getMillis() - at;
        if (at != 0 && age < ms)
            g.fill(x, y, x + w, y + h, (int) (0xB0 * (1f - age / (float) ms)) << 24 | rgb & 0xFFFFFF);
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Feedback.id("cast_hud"), CastHud::render);
    }

    /** What worn armour adds to the bar (Mailed), weighed twice a second: it reads every piece. */
    private static int mail, mailAt = -1;

    private static int max(CastState s) {
        var p = Minecraft.getInstance().player;
        if (p.tickCount / 10 != mailAt) {
            mailAt = p.tickCount / 10;
            mail = io.github.soundgoodizerfan.feedback.combat.skill.Modifiers.weighMail(p);
        }
        return s.max() + mail;
    }

    /** Anything that makes the cast HUD matter: stamina spent, a technique waiting, a blow dealt or taken lately. */
    private static boolean inCombat(Minecraft mc, CastState s) {
        var p = mc.player;
        long recent = ClientSettings.castFadeDelay() * 20L;
        return s.stamina() < max(s) || s.waits().stream().anyMatch(w -> w != 0) || p.hurtTime > 0
                || mc.screen instanceof CastRadialScreen
                || p.tickCount - p.getLastHurtMobTimestamp() < recent
                || p.tickCount - p.getLastHurtByMobTimestamp() < recent;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof StyleScreen) // the screen shows the slots itself
            return;
        CastState s = CastState.of(mc.player);
        boolean any = s.slots().stream().anyMatch(t -> !t.isEmpty());
        if (!any && s.stamina() >= max(s))
            return;
        long now = net.minecraft.Util.getMillis();
        watch(s, now);
        if (inCombat(mc, s))
            lastActive = now;
        float want = now - lastActive < ClientSettings.castFadeDelay() * 1000L ? 1f : ClientSettings.castIdleOpacity();
        fade += (want - fade) * 0.1f; // glides between full and idle
        if (fade < 0.02f)
            return;
        double target = s.stamina() / (double) max(s);
        shown = shown < 0 ? target : shown + (target - shown) * 0.25; // the bar glides to its value
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, fade);
        switch (ClientSettings.castLayout()) {
            case BAR -> renderBar(g, mc, s);
            case STRIP -> renderStrip(g, mc, s);
            case HERO -> renderHero(g, mc, s);
            default -> renderCard(g, mc, s);
        }
        g.flush(); // the batched quads take the tint before it is reset
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private static void renderCard(GuiGraphics g, Minecraft mc, CastState s) {
        int w = BAR_W + 12, h = CastState.SLOTS * (CHIP_H + 2) + BAR_H + 16;
        int x1 = g.guiWidth() - 6, x0 = x1 - w, y0 = 6, y1 = y0 + h;
        GuiStyle.hudCard(g, x0, y0, x1, y1);
        int x = x0 + 6;
        for (int i = 0; i < CastState.SLOTS; i++)
            chip(g, mc, s, i, x, y0 + 6 + i * (CHIP_H + 2), BAR_W);
        stamina(g, x, y1 - 6 - BAR_H, BAR_W, BAR_H);
        FightPips.hud(g, mc, x1, y1 + 3, true);
    }

    /** Three chips side by side and the stamina bar under them, centred above the hotbar's status rows. */
    private static void renderBar(GuiGraphics g, Minecraft mc, CastState s) {
        int cw = 76, gap = 2, total = CastState.SLOTS * cw + (CastState.SLOTS - 1) * gap;
        int x0 = (g.guiWidth() - total) / 2, y0 = g.guiHeight() - 82;
        for (int i = 0; i < CastState.SLOTS; i++)
            chip(g, mc, s, i, x0 + i * (cw + gap), y0, cw);
        stamina(g, x0, y0 + CHIP_H + 2, total, 3);
        FightPips.hud(g, mc, x0, y0 + CHIP_H + 7, false);
    }

    /** The chips in a row with a thin stamina line, no card, top right. */
    private static void renderStrip(GuiGraphics g, Minecraft mc, CastState s) {
        int cw = 70, gap = 2, total = CastState.SLOTS * cw + (CastState.SLOTS - 1) * gap;
        int x0 = g.guiWidth() - 6 - total, y0 = 6;
        for (int i = 0; i < CastState.SLOTS; i++)
            chip(g, mc, s, i, x0 + i * (cw + gap), y0, cw);
        stamina(g, x0, y0 + CHIP_H + 2, total, 2);
        FightPips.hud(g, mc, x0 + total, y0 + CHIP_H + 6, true);
    }

    // --- hero layout: icon tiles in the bottom right corner, each with its key under it, and a segmented stamina bar over them ---

    private static final int TILE_GAP = 4, TAG_H = 10, HERO_BAR_H = 6, EDGE = 6, LIGHT = 0xFFF2F2F2, SHADE = 0xFFB4B8BE, SPENT = 0xFF6C727A, NIGHT = 0xFF202428;

    /** Icon pixels per texel: 2 where five big tiles fit right of the hotbar, else 1. */
    private static int heroScale(GuiGraphics g) {
        return g.guiWidth() >= 634 ? 2 : 1;
    }

    /** How far off the bottom the tiles stand: on a window too narrow for them beside the hotbar, over its status rows. */
    private static int heroBase(GuiGraphics g) {
        return g.guiWidth() >= 472 ? 4 : 52;
    }

    /** The height this HUD takes in the bottom right corner (0 in the other layouts), for what else is drawn there to stand on. Steady while it fades. */
    public static int corner(GuiGraphics g) {
        return ClientSettings.castLayout() != ClientSettings.CastLayout.HERO ? 0 : heroBase(g) + TAG_H + 2 + 16 * heroScale(g) + 4 + 4 + HERO_BAR_H + 4;
    }

    private static void renderHero(GuiGraphics g, Minecraft mc, CastState s) {
        int k = heroScale(g), side = 16 * k + 4, x1 = g.guiWidth() - EDGE, tagY = g.guiHeight() - heroBase(g) - TAG_H, y = tagY - 2 - side;
        int x = x1;
        for (int i = CastState.SLOTS - 1; i >= 0; i--) { // filled slots only, flush to the corner
            if (s.slots().get(i).isEmpty())
                continue;
            x -= side;
            tile(g, mc, s, i, x, y, k, side);
            tag(g, mc, i, x + side / 2, tagY, side + TILE_GAP - 1);
            x -= TILE_GAP;
        }
        int w = Math.max(x1 - x - TILE_GAP, 60 * k), barY = y - 4 - HERO_BAR_H;
        segments(g, x1 - w, barY, w, max(s));
        FightPips.hud(g, mc, x1 - w, barY - 11, false);
    }

    /** One segment to every ten stamina (twenty on a long bar). */
    private static void segments(GuiGraphics g, int x, int y, int w, int max) {
        int each = max > 200 ? 20 : 10, n = Mth.positiveCeilDiv(max, each);
        float points = (float) shown * max;
        g.fill(x - 1, y - 1, x + w + 1, y + HERO_BAR_H + 1, 0xA0000000);
        for (int i = 0; i < n; i++) {
            int a = x + i * (w + 1) / n, b = x + (i + 1) * (w + 1) / n - 1;
            int lit = Math.round((b - a) * Mth.clamp((points - i * each) / Math.min(each, max - i * each), 0f, 1f));
            g.fill(a, y, b, y + HERO_BAR_H, 0x50FFFFFF);
            g.fill(a, y, a + lit, y + HERO_BAR_H, shown < 0.25 ? 0xFFFF5544 : LIGHT);
        }
        flash(g, x - 1, y - 1, w + 2, HERO_BAR_H + 2, SKIN.warn(), tiredAt, DENY_MS);
    }

    /** The key under a tile, centred on {@code cx}, cut to {@code most} pixels. */
    private static void tag(GuiGraphics g, Minecraft mc, int slot, int cx, int y, int most) {
        String key = mc.font.plainSubstrByWidth(CombatKeys.castLabel(slot).getString(), most - 4);
        int w = Math.max(TAG_H, mc.font.width(key) + 4), x = cx - w / 2;
        g.fill(x, y, x + w, y + TAG_H, LIGHT);
        g.drawString(mc.font, key, x + (w - mc.font.width(key) + 1) / 2, y + 1, NIGHT, false);
    }

    private static boolean hasIcon(String tech) {
        return ICONS.computeIfAbsent(tech, t -> Minecraft.getInstance().getResourceManager().getResource(Feedback.id("textures/gui/skill/" + t + ".png")).isPresent());
    }

    private static void tile(GuiGraphics g, Minecraft mc, CastState s, int i, int x, int y, int k, int side) {
        String tech = s.slots().get(i);
        var cast = Casts.find(tech);
        int wait = i < s.waits().size() ? s.waits().get(i) : 0;
        boolean afford = cast != null && afford(s, cast);
        g.fill(x - 1, y - 1, x + side + 1, y + side + 1, i == CastRadialScreen.selected() ? 0xFF7CFF4F : 0xA0000000);
        g.fill(x, y, x + side, y + side, wait != 0 ? SPENT : SHADE);
        g.fill(x, y, x + side - (wait != 0 ? 0 : 1), y + side - (wait != 0 ? 0 : 1), wait != 0 ? SPENT : LIGHT);
        int in = side - 4, ix = x + 2, iy = y + 2;
        if (hasIcon(tech)) {
            RenderSystem.enableBlend();
            g.blit(Feedback.id("textures/gui/skill/" + tech + ".png"), ix, iy, in, in, 0, 0, 1, 1, 1, 1);
        } else {
            g.fill(ix, iy, ix + in, iy + in, NIGHT);
            if (wait == 0)
                scaled(g, mc, Component.translatableWithFallback("skill.feedback.move." + tech, tech).getString(1), x + side / 2f, y + side / 2f, k, 0xFFFFFFFF);
        }
        if (wait >= 10) {
            // The shade drains off the top as the timer runs, and the seconds stand over it.
            int left = Math.round(in * (wait - 10) / (float) Math.max(1, longest[i] - 10));
            g.fill(ix, iy, ix + in, iy + in, 0x70000000);
            g.fill(ix, iy + in - Mth.clamp(left, 0, in), ix + in, iy + in, 0x80000000);
            scaled(g, mc, Integer.toString(((wait - 10) * 5 + 19) / 20), x + side / 2f, y + side / 2f, k, 0xFFFFFFFF);
        } else if (wait != 0) {
            g.fill(ix, iy, ix + in, iy + in, 0xC0000000);
            Component why = Component.translatable("hud.feedback.cast.wait." + (wait == Casts.WRONG_GEAR ? "gear" : wait == 1 ? "strike" : wait == 2 ? "parry" : "stagger"));
            var lines = mc.font.split(why, 36); // as wide as a big tile; a small one draws the words at half size
            float size = k / 2f, top = y + side / 2f - (lines.size() - 1) * 4.5f * size;
            for (int l = 0; l < lines.size(); l++) {
                g.pose().pushPose();
                g.pose().translate(x + side / 2f, top + l * 9 * size, 0);
                g.pose().scale(size, size, 1);
                g.drawString(mc.font, lines.get(l), -mc.font.width(lines.get(l)) / 2, -4, 0xFFFFD75E, true);
                g.pose().popPose();
            }
        } else if (!afford) { // too little stamina: dark, with a red foot
            g.fill(ix, iy, ix + in, iy + in, 0x90000000);
            g.fill(ix, iy + in - 2 * k, ix + in, iy + in, 0xFFFF5544);
        }
        int charges = JewelCasts.is(tech) ? JewelCasts.charges(mc.player, tech) : 1;
        if (charges > 1)
            g.drawString(mc.font, Integer.toString(charges), x + side - 1 - mc.font.width(Integer.toString(charges)), y + side - 8, 0xFFFFFFFF, true);
        flash(g, x, y, side, side, SKIN.warn(), deniedAt[i], DENY_MS);
        flash(g, x, y, side, side, 0xFFFFFF, readyAt[i], READY_MS);
    }

    /** {@code text} centred on a point, {@code k} times its size. */
    private static void scaled(GuiGraphics g, Minecraft mc, String text, float cx, float cy, int k, int colour) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(k, k, 1);
        g.drawString(mc.font, text, -mc.font.width(text) / 2, -4, colour, true);
        g.pose().popPose();
    }

    private static boolean afford(CastState s, Casts.Cast cast) {
        return s.stamina() >= cast.cost() || s.modifier(Modifier.Slot.FLOW).equals(Modifier.BLOOD_PRICE.getSerializedName());
    }

    private static void stamina(GuiGraphics g, int x, int y, int w, int h) {
        boolean low = shown < 0.25;
        Gauge.of(() -> shown).lead(() -> low ? SKIN.warn() : SKIN.accent()).render(g, SKIN, x, y, w, h);
        flash(g, x - 1, y - 1, w + 2, h + 2, SKIN.warn(), tiredAt, DENY_MS);
    }

    private static void chip(GuiGraphics g, Minecraft mc, CastState s, int i, int x, int cy, int cw) {
        var font = mc.font;
        String tech = s.slots().get(i);
        var cast = Casts.find(tech);
        int wait = i < s.waits().size() ? s.waits().get(i) : 0;
        boolean afford = cast != null && afford(s, cast);
        int ink = cast == null || wait != 0 ? SKIN.dim() : SKIN.ink();
        Component name = cast == null ? Component.translatable("gui.feedback.cast_empty")
                : Component.translatableWithFallback("skill.feedback.move." + tech, tech);
        if (cast != null && JewelCasts.is(tech) && JewelCasts.charges(mc.player, tech) > 1)
            name = Component.empty().append(name).append(" x" + JewelCasts.charges(mc.player, tech));
        g.fill(x, cy, x + cw, cy + CHIP_H, 0x33000000);
        g.fill(x, cy, x + 14, cy + CHIP_H, wait != 0 ? 0xFF777777 : 0xFF555555);
        g.drawCenteredString(font, CombatKeys.castLabel(i), x + 7, cy + 2, 0xFFFFFFFF);
        if (i == CastRadialScreen.selected()) // the radial's selection: the slot a tap of the radial key casts
            g.renderOutline(x, cy, cw, CHIP_H, SKIN.accent());
        if (cast == null) {
            g.drawString(font, name, x + 18, cy + 2, ink, false);
            return;
        }
        if (wait != 0) {
            // The technique is spent: what it waits on, in place of its cost, over a darkened chip.
            g.fill(x + 14, cy, x + cw, cy + CHIP_H, 0x55000000);
            Component why = wait == Casts.WRONG_GEAR ? Component.translatable("hud.feedback.cast.wait.gear") : wait >= 10 ? Component.literal(((wait - 10) * 5 + 19) / 20 + "s")
                    : Component.translatable("hud.feedback.cast.wait." + (wait == 1 ? "strike" : wait == 2 ? "parry" : "stagger"));
            g.drawString(font, net.minecraft.locale.Language.getInstance().getVisualOrder(font.substrByWidth(name, cw - 24 - font.width(why))), x + 18, cy + 2, ink, false);
            g.drawString(font, why, x + cw - 2 - font.width(why), cy + 2, SKIN.warn(), false);
        } else {
            g.drawString(font, name, x + 18, cy + 2, ink, false);
            String cost = cast.cost() > 0 ? Integer.toString((int) cast.cost()) : "";
            g.drawString(font, cost, x + cw - 2 - font.width(cost), cy + 2, afford ? SKIN.ink() : SKIN.warn(), false);
        }
        flash(g, x, cy, cw, CHIP_H, SKIN.warn(), deniedAt[i], DENY_MS);
        flash(g, x, cy, cw, CHIP_H, 0xFFFFFF, readyAt[i], READY_MS);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;
import io.github.soundgoodizerfan.feedback.client.combat.CastRadialScreen;
import io.github.soundgoodizerfan.feedback.client.combat.CombatKeys;
import io.github.soundgoodizerfan.feedback.client.screen.StyleScreen;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.cast.Casts;
import io.github.soundgoodizerfan.feedback.combat.skill.Modifier;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The stamina bar and the filled cast slots: what each holds, its key, and why it cannot be cast. This keeps the state (flashes, waits, the
 * gliding bar) and fades out of combat ({@link ClientSettings#castIdleOpacity()}); {@link CastLayouts} draws it, in the layout of
 * {@link ClientSettings.CastLayout}.
 */
public final class CastHud {

    private static double shown = -1;
    private static float fade = 1f;
    private static long lastActive;

    /** How long a cast or the bar flashes, in ms. */
    static final int DENY_MS = 350, READY_MS = 500;
    /** Per slot, when its press last did nothing and when its cast last came ready again; and when the bar was last too low for a press. */
    static final long[] deniedAt = new long[CastState.SLOTS], readyAt = new long[CastState.SLOTS];
    static long tiredAt;
    /** Per slot, the longest a running timer has read since it began: what a pane's light is measured against. */
    static final int[] longest = new int[CastState.SLOTS];
    /** The state last drawn, to see a wait end. */
    private static CastState seen = CastState.EMPTY;

    private CastHud() {
    }

    /** The server says the press on {@code slot} did nothing: a click, and what was in the way flashes (the bar if it was {@code tired}, else the cast). */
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
    static void flash(GuiGraphics g, int x, int y, int w, int h, int rgb, long at, int ms) {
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
        int max = max(s);
        double target = s.stamina() / (double) max;
        shown = shown < 0 ? target : shown + (target - shown) * 0.25; // the bar glides to its value
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, fade);
        switch (ClientSettings.castLayout()) {
            case CARD -> CastLayouts.card(g, mc, s, shown, max, fade);
            case BAR -> CastLayouts.row(g, mc, s, shown, max, fade);
            case STRIP -> CastLayouts.strip(g, mc, s, shown, max, fade);
            case HERO -> CastLayouts.hero(g, mc, s, shown, max, fade);
        }
        g.flush(); // the batched quads take the tint before it is reset
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    /** The height this HUD takes in the bottom right corner (0 in the other layouts), for what else is drawn there to stand on. Steady while it fades. */
    public static int corner(GuiGraphics g) {
        return ClientSettings.castLayout() == ClientSettings.CastLayout.HERO ? CastLayouts.height(g) : 0;
    }

    static boolean afford(CastState s, Casts.Cast cast) {
        return s.stamina() >= cast.cost() || s.modifier(Modifier.Slot.FLOW).equals(Modifier.BLOOD_PRICE.getSerializedName());
    }
}

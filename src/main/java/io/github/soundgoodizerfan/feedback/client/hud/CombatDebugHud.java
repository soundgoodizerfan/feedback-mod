// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.combat.cast.CastState;
import io.github.soundgoodizerfan.feedback.combat.gear.CombatGear;
import io.github.soundgoodizerfan.feedback.combat.parry.ParryStats;
import io.github.soundgoodizerfan.feedback.combat.roll.RollTuning;
import io.github.soundgoodizerfan.feedback.combat.skill.Skills;
import io.github.soundgoodizerfan.feedback.combat.state.CombatPhase;
import io.github.soundgoodizerfan.feedback.combat.state.CombatState;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The fighter's own state as the server synced it, live on the left edge while switched on ({@code /feedback show combat}), with the last few
 * phases and how many ticks each ran: a parry is over long before a figure typed for it could be read. Exact figures on purpose, for an operator
 * tuning combat by playing. Read once a client tick and only while on.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class CombatDebugHud {

    private static final GuiSkin SKIN = GuiSkin.VANILLA;
    private static final int HISTORY = 6;

    private static boolean on;
    private static List<Component> lines = List.of();
    private static final Deque<Component> PAST = new ArrayDeque<>();
    private static CombatPhase phase = CombatPhase.IDLE;
    private static int ran;

    private CombatDebugHud() {
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Feedback.id("combat_debug"), CombatDebugHud::render);
    }

    /** Switches it over. @return whether it is on now. */
    public static boolean toggle() {
        on = !on;
        clear();
        return on;
    }

    private static void clear() {
        PAST.clear();
        lines = List.of();
        phase = CombatPhase.IDLE;
        ran = 0;
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        on = false;
        clear();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!on || player == null || Minecraft.getInstance().isPaused())
            return;
        CombatState s = CombatState.of(player);
        if (s.phase() != phase) {
            if (phase != CombatPhase.IDLE)
                PAST.addFirst(word("past", name(phase), ran));
            while (PAST.size() > HISTORY)
                PAST.removeLast();
            phase = s.phase();
            ran = 0;
        }
        ran++;

        List<Component> out = new ArrayList<>();
        out.add(word("state", name(s.phase()), s.ticksLeft(), s.then()));
        out.add(word("iframes", s.iFrames()));
        out.add(ParryStats.of(player).map(p -> word("parry", p.window(), p.recovery(), Math.round(p.coneHalfDeg() * 2), String.format(Locale.ROOT, "%.2f", p.mass())))
                .orElseGet(() -> word("no_parry")));
        CombatGear.Figures gear = CombatGear.of(player);
        out.add(word("roll", RollTuning.I_FRAMES + gear.iFrameTicks() + Skills.rollIFrames(player), Math.max(0, RollTuning.RECOVERY - gear.recoveryTicks()),
                RollTuning.COOLDOWN));
        CastState cast = CastState.of(player);
        out.add(word("stamina", cast.stamina(), cast.max()));
        out.addAll(PAST);
        lines = List.copyOf(out);
    }

    private static String name(CombatPhase p) {
        return p.name().toLowerCase(Locale.ROOT);
    }

    private static Component word(String key, Object... args) {
        return Component.translatable("hud.feedback.combat_debug." + key, args);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!on || mc.player == null || mc.options.hideGui || lines.isEmpty())
            return;
        int w = 0;
        for (Component c : lines)
            w = Math.max(w, mc.font.width(c));
        int h = 10 * lines.size() + 8, y = (g.guiHeight() - h) / 2;
        GuiStyle.hudCard(g, 5, y, 5 + w + 14, y + h);
        int past = lines.size() - PAST.size();
        for (int i = 0; i < lines.size(); i++)
            g.drawString(mc.font, lines.get(i), 11, y + 4 + 10 * i, i < past ? SKIN.ink() : SKIN.dim(), false);
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.suit;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.suit.Wrist;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/** A page just arrived on the exo bracer: one line above the place of the suit's card ({@link SuitHud}), for five seconds. */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WristPageHud {

    private static final long SHOWN_MS = 5000;
    /** The line as drawn, rebuilt when a page arrives or the window's width changes. */
    private static String line = "";
    private static int builtFor, builtWidth;
    /** The worn bracer's look, read when the line is built. */
    private static GuiSkin skin = GuiSkin.SUIT;

    private WristPageHud() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Feedback.id("wrist_page"), WristPageHud::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || WristClient.pageAge() >= SHOWN_MS)
            return;
        var font = mc.font;
        if (builtFor != WristClient.received() || builtWidth != g.guiWidth()) {
            builtFor = WristClient.received();
            builtWidth = g.guiWidth();
            skin = WristScreen.skinOf(Wrist.worn(mc.player));
            String full = Component.translatable("hud.feedback.wrist.page", WristClient.pages().peekLast()).getString();
            int room = builtWidth - 20;
            line = font.width(full) <= room ? full : font.plainSubstrByWidth(full, room - font.width("...")) + "...";
        }
        // the top left corner: chat and the suit's card hold the foot
        int x = 6, y = 6;
        skin.plaque(g, x, y, font.width(line) + 8, 13);
        g.drawString(font, line, x + 4, y + 3, skin.ink() | 0xFF000000, false);
    }
}

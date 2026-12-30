// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.hud;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.ClientSettings;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Loose health on screen: pale hearts over the empty ones it would fill, fading as its time runs out; and Not Today's countdown under the crosshair.
 * The server sends each change with the ticks left, and the client counts them down.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class LooseHud {

    private static final ResourceLocation FULL = ResourceLocation.withDefaultNamespace("hud/heart/full"), HALF = ResourceLocation.withDefaultNamespace("hud/heart/half");
    private static final int FADE_TICKS = 40, WARN = 0xFFFF5555;

    private static float amount, need;
    private static int ticks, stand;

    private LooseHud() {
    }

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.PLAYER_HEALTH, Feedback.id("loose_health"), LooseHud::render);
    }

    public static void loose(float health, int left) {
        amount = health;
        ticks = left;
    }

    public static void stand(int left, float health) {
        stand = left;
        need = health;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive())
            ticks = stand = 0;
        if (mc.isPaused())
            return;
        ticks = Math.max(0, ticks - 1);
        stand = Math.max(0, stand - 1);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer())
            return;
        if (stand > 0) {
            float missing = Math.max(0f, need - mc.player.getHealth());
            g.drawCenteredString(mc.font, Component.translatable("hud.feedback.not_today", hearts(missing), String.format(java.util.Locale.ROOT, "%.1f", stand / 20f)),
                    g.guiWidth() / 2, g.guiHeight() / 2 + 30, WARN);
        }
        if (ticks > 0)
            hearts(g, mc);
    }

    /** {@code health} in hearts, by the half. */
    private static String hearts(float health) {
        int halves = Mth.ceil(health);
        return halves % 2 == 0 ? String.valueOf(halves / 2) : halves / 2 + ".5";
    }

    /** The hearts between the health there is and the health there would be, laid out as vanilla lays its own. */
    private static void hearts(GuiGraphics g, Minecraft mc) {
        float max = Math.max((float) mc.player.getAttributeValue(Attributes.MAX_HEALTH), mc.player.getHealth());
        int from = Mth.ceil(mc.player.getHealth()), to = Math.min(Mth.ceil(max), Mth.ceil(mc.player.getHealth() + amount));
        int rows = Mth.ceil((max + Mth.ceil(mc.player.getAbsorptionAmount())) / 2f / 10f), tall = Math.max(10 - (rows - 2), 3);
        int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - 39;
        float fade = Math.min(1f, ticks / (float) FADE_TICKS);
        float pulse = ClientSettings.reduceMotion() ? 0f : 0.12f * Mth.sin(ticks * 0.5f);
        RenderSystem.enableBlend();
        g.setColor(1f, 0.85f, 0.85f, Mth.clamp((0.5f + pulse) * fade, 0.12f, 1f));
        for (int h = from / 2; h * 2 < to; h++)
            g.blitSprite(to - h * 2 == 1 ? HALF : FULL, x + h % 10 * 8, y - h / 10 * tall, 9, 9);
        g.setColor(1f, 1f, 1f, 1f);
    }
}

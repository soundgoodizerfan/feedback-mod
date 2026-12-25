// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.lso;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.instrument.Instrument;
import io.github.soundgoodizerfan.feedback.instrument.Instruments;
import io.github.soundgoodizerfan.feedback.instrument.Quantity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import sfiomn.legendarysurvivaloverhaul.common.integration.curios.CuriosUtil;
import sfiomn.legendarysurvivaloverhaul.config.Config;
import sfiomn.legendarysurvivaloverhaul.util.AttachmentUtil;

/**
 * The body temperature as a figure, for a player who carries a Feedback temperature instrument. LSO's own icon stays and its
 * words need nothing; the number is what an instrument is for (philosophy 10). It is read to the instrument's step scaled to the
 * body's 0 to 40 ({@link LsoTuning#BODY_STEP_SHARE}) and never finer. With LSO's own thermometer worn, LSO draws its number
 * and this stays out of the way.
 */
final class LsoGauge {

    private LsoGauge() {
    }

    static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Feedback.id("lso_body_temperature"), LsoGauge::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || player.isCreative() || player.isSpectator() || !Config.Baked.temperatureEnabled
                || CuriosUtil.isThermometerEquipped)
            return;
        float body = AttachmentUtil.getTempAttachment(player).getTemperatureLevel();
        Instrument best = Instruments.reading(player, Quantity.TEMPERATURE, body);
        if (best == null)
            return;
        float step = best.resolution(Quantity.TEMPERATURE) * LsoTuning.BODY_STEP_SHARE;
        Component line = Component.translatable("hud.feedback.lso_body", Instruments.format(body, step));
        int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - 59;
        glyph(g, x, y - 2, Mth.clamp(body / 40f, 0f, 1f));
        g.drawString(mc.font, line, x + 9, y, 0xFFFFFF, true);
    }

    /** A mercury-column thermometer, 5 wide and 11 tall, the column filled to {@code level} (the body's 0 to 40 span). */
    private static void glyph(GuiGraphics g, int x, int y, float level) {
        int rim = 0xFF1A1E22, glass = 0xFFC4D0D8, mercury = 0xFFD83C3C;
        g.fill(x + 1, y, x + 4, y + 8, rim);
        g.fill(x, y + 7, x + 5, y + 11, rim);
        g.fill(x + 2, y + 1, x + 3, y + 8, glass);
        g.fill(x + 1, y + 8, x + 4, y + 10, mercury);
        int fill = Math.round(level * 7f);
        g.fill(x + 2, y + 8 - fill, x + 3, y + 8, mercury);
    }
}

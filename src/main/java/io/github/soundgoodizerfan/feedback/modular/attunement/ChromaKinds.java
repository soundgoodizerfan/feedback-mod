// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * {@code tint} (Chromatic, a purely cosmetic Apothic enchantment): the part's name turns through the hues of the spectrum, a full turn every few seconds.
 * It changes nothing a tool does; there is no machine reading, because a colour on a name moves no figure a machine has. Client only.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class ChromaKinds {

    /** Milliseconds for one turn round the hues. */
    private static final float TURN_MS = 6000f;

    private ChromaKinds() {
    }

    public static void register() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        if (event.getToolTip().isEmpty() || TideKinds.level(event.getItemStack(), "tint") <= 0)
            return;
        float hue = (System.currentTimeMillis() % (long) TURN_MS) / TURN_MS;
        event.getToolTip().set(0, event.getToolTip().get(0).copy().withStyle(Style.EMPTY.withColor(Mth.hsvToRgb(hue, 0.55f, 1f))));
    }
}

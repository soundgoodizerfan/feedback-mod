// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.botania;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** The mod-bus half of {@link BotaniaArmor} and {@link BotaniaExoflame}: capability registration. */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class BotaniaArmorCaps {

    private BotaniaArmorCaps() {
    }

    @SubscribeEvent
    public static void capabilities(RegisterCapabilitiesEvent event) {
        BotaniaArmor.register(event);
        BotaniaExoflame.register(event);
    }
}

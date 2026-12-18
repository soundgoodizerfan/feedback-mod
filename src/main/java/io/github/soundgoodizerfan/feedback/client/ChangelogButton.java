// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.ChangelogScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** The title screen's Changelog button ({@link ChangelogScreen}), added only when {@link ClientSettings#changelogButton} is on. A small bar at the top left. */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
public final class ChangelogButton {

    private ChangelogButton() {}

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen title) || !ClientSettings.changelogButton())
            return;
        event.addListener(Button.builder(Component.translatable("gui.feedback.changelog.button"),
                b -> Minecraft.getInstance().setScreen(new ChangelogScreen(title))).bounds(4, 4, 110, 20).build());
    }
}

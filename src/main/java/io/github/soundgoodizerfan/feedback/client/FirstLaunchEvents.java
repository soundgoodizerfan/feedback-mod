// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.PreferredConfigScreen;

import java.util.List;

import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * The two hooks of the first-launch preferred settings ({@link PreferredConfigs}): the screen in front of the first title screen, and the
 * built-in datapacks its Apply turned on.
 */
public final class FirstLaunchEvents {

    private FirstLaunchEvents() {}

    /** Shown at most once a run: Escape, Apply and Skip all answer it, but a title screen reopened later must not ask again. */
    private static boolean asked;

    @EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
    public static final class Title {
        private Title() {}

        @SubscribeEvent
        public static void onOpening(ScreenEvent.Opening event) {
            if (asked || !(event.getNewScreen() instanceof TitleScreen) || !ClientSettings.firstLaunch())
                return;
            List<PreferredConfigs.Entry> offered = PreferredConfigs.offered();
            if (offered.isEmpty())
                return;
            asked = true;
            event.setNewScreen(new PreferredConfigScreen(event.getNewScreen(), offered));
        }
    }

    /**
     * Every datapack-flag entry whose mods are loaded is offered as a built-in server-data pack ({@code resourcepacks/<pack>}), at the top
     * of the list. It is {@code required} (always active, in new and existing worlds) exactly when {@link ClientSettings#preferredPacks}
     * lists it; otherwise it stays an ordinary optional pack the player may enable in the Datapacks screen. A pack's {@code required} flag
     * is fixed when the pack is made, so Apply takes effect after a restart.
     */
    @EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Packs {
        private Packs() {}

        @SubscribeEvent
        public static void onAddPackFinders(AddPackFindersEvent event) {
            if (event.getPackType() != PackType.SERVER_DATA)
                return;
            for (PreferredConfigs.Entry e : PreferredConfigs.offered()) {
                if (e.kind() != PreferredConfigs.Kind.DATAPACK_FLAG)
                    continue;
                boolean on = ClientSettings.preferredPacks().contains(e.pack());
                event.addPackFinders(ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "resourcepacks/" + e.pack()), PackType.SERVER_DATA,
                        Component.translatable(e.titleKey()), PackSource.BUILT_IN, on, Pack.Position.TOP);
                Feedback.LOGGER.info("feedback/preferred: datapack {} registered, {}", e.pack(), on ? "always active" : "optional");
            }
        }
    }
}

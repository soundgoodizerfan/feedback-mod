// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.townstead;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Townstead (GPL-3.0, {@code com.aetherianartificer.townstead}, on top of MCA) beside Feedback: its villagers work Feedback's stations. This class
 * names nothing of Townstead's; what does is in {@code compat/townstead/api}, compile-only against a local jar and reached by reflection. Its data
 * is under {@code data/townstead} (read by nobody without it) and, where a file would also be read by MCA alone, in the built-in datapack
 * {@code resourcepacks/townstead}, which is only added here.
 *
 * <p>Read for interop only (tag ids, data formats, station adapter signatures); no code or asset is copied.
 */
public final class TownsteadCompat {

    public static final String MOD_ID = "townstead";

    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private TownsteadCompat() {
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /** Called once from {@code Feedback} when Townstead is loaded, on both sides. */
    public static void init(IEventBus modBus) {
        modBus.addListener(TownsteadCompat::addPack);
        try {
            Class.forName("io.github.soundgoodizerfan.feedback.compat.townstead.api.TownsteadApi").getMethod("init", IEventBus.class).invoke(null, modBus);
        } catch (ReflectiveOperationException | LinkageError e) {
            Feedback.LOGGER.warn("Townstead is present but its villagers cannot work Feedback's stations: {}", e.toString());
        }
    }

    private static void addPack(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA)
            event.addPackFinders(ResourceLocation.fromNamespaceAndPath(Feedback.MOD_ID, "resourcepacks/townstead"), PackType.SERVER_DATA,
                    Component.literal("Feedback: Townstead"), PackSource.BUILT_IN, true, Pack.Position.TOP);
    }

    /** Logs once that a hook took (its first use proves it applied; a hook that never logs did not). */
    public static void applied(String what) {
        if (SEEN.add(what))
            Feedback.LOGGER.info("townstead compat: hook took: {}", what);
    }
}

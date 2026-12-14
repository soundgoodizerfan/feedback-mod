// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonParser;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.type.HaftedLayers;
import io.github.soundgoodizerfan.feedback.modular.type.HaftedSolids;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * The 3D head files, {@code assets/feedback/hafted_head/<name>.json} ({@link HaftedSolids}): read from the resource manager the first time one
 * is asked for after a resource reload and kept. A file that does not parse is logged by name and counts as absent, so its head stays flat.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SolidHeads implements HaftedLayers.Solids {

    public static final SolidHeads INSTANCE = new SolidHeads();

    private static volatile Map<String, HaftedSolids.Def> loaded;

    private SolidHeads() {
    }

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) rm -> loaded = null);
    }

    /** The head file called {@code name} (as {@code hammer_mace}), or null when there is none. */
    public static HaftedSolids.Def get(String name) {
        Map<String, HaftedSolids.Def> all = loaded;
        if (all == null)
            loaded = all = load(Minecraft.getInstance().getResourceManager());
        return all.get(name);
    }

    @Override
    public boolean has(String name) {
        return get(name) != null;
    }

    private static Map<String, HaftedSolids.Def> load(ResourceManager rm) {
        Map<String, HaftedSolids.Def> out = new HashMap<>();
        rm.listResources("hafted_head", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            if (!id.getNamespace().equals(Feedback.MOD_ID))
                return;
            String path = id.getPath();
            String name = path.substring(path.lastIndexOf('/') + 1, path.length() - ".json".length());
            try (Reader reader = resource.openAsReader()) {
                out.put(name, HaftedSolids.parse(JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (Exception e) {
                Feedback.LOGGER.error("Hafted 3D head {} did not load, its head stays flat: {}", id, e.toString());
            }
        });
        return out;
    }
}

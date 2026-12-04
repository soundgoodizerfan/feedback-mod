// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * What the drafting boards had on them when last seen, kept by this client in {@code <game dir>/feedback/blueprint_drafts/}, one file
 * per world or server. Held in memory as boards change and written when a screen closes or the world is left.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID, value = Dist.CLIENT)
final class BlueprintDrafts {

    private static final Map<Path, CompoundTag> LOADED = new HashMap<>();
    private static final Set<Path> UNSAVED = new HashSet<>();

    private BlueprintDrafts() {
    }

    /** The file of the world being played. */
    static Path here() {
        Minecraft mc = Minecraft.getInstance();
        String world = "unknown";
        if (mc.getSingleplayerServer() != null)
            world = "world_" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        else if (mc.getCurrentServer() != null)
            world = "server_" + mc.getCurrentServer().ip;
        return mc.gameDirectory.toPath().resolve("feedback").resolve("blueprint_drafts")
                .resolve(world.replaceAll("[^A-Za-z0-9._-]", "_") + ".nbt");
    }

    /** The board saved under {@code bucket}; empty when there is none. */
    static CompoundTag get(Path file, String bucket) {
        return load(file).getCompound(bucket).copy();
    }

    static void put(Path file, String bucket, CompoundTag board) {
        CompoundTag all = load(file);
        if (board.equals(all.get(bucket)))
            return;
        all.put(bucket, board);
        UNSAVED.add(file);
    }

    private static CompoundTag load(Path file) {
        return LOADED.computeIfAbsent(file, f -> {
            if (!Files.exists(f))
                return new CompoundTag();
            try {
                CompoundTag read = NbtIo.read(f);
                Feedback.LOGGER.debug("Blueprint drafts read from {}", f);
                return read == null ? new CompoundTag() : read;
            } catch (IOException e) {
                Feedback.LOGGER.warn("Could not read blueprint drafts from {}", f, e);
                return new CompoundTag();
            }
        });
    }

    private static void flush() {
        for (Path file : UNSAVED)
            try {
                Files.createDirectories(file.getParent());
                NbtIo.write(LOADED.get(file), file);
                Feedback.LOGGER.debug("Blueprint drafts written to {}", file);
            } catch (IOException e) {
                Feedback.LOGGER.warn("Could not write blueprint drafts to {}", file, e);
            }
        UNSAVED.clear();
    }

    @SubscribeEvent
    private static void onClosing(ScreenEvent.Closing event) {
        flush();
    }

    @SubscribeEvent
    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        flush();
        LOADED.clear();
    }
}

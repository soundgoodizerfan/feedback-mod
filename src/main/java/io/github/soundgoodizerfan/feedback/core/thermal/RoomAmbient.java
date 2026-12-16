// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.thermal;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.longs.LongSet;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * The rooms a heat pump has closed off, by what the air in them is at. A pump reports its room here when it polls
 * (interior positions and the room's temperature) and takes it back when it is removed; {@link AmbientTable#at(Level, BlockPos)}
 * asks it whether a place is inside one. Server side only: nothing on the client simulates with it. Held in memory, never saved,
 * because a pump reports again on its first poll after a load.
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = io.github.soundgoodizerfan.feedback.Feedback.MOD_ID)
public final class RoomAmbient {

    private record Room(LongSet interior, float tu) {
    }

    private static final Map<ResourceKey<Level>, Map<Long, Room>> ROOMS = new HashMap<>();

    private RoomAmbient() {
    }

    /** The pump at {@code pump} reports a room of {@code interior} at {@code tu}. */
    public static void report(Level level, BlockPos pump, LongSet interior, float tu) {
        if (level.isClientSide)
            return;
        ROOMS.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(pump.asLong(), new Room(interior, tu));
    }

    public static void forget(Level level, BlockPos pump) {
        Map<Long, Room> rooms = ROOMS.get(level.dimension());
        if (rooms != null)
            rooms.remove(pump.asLong());
    }

    /** The temperature of the room that encloses {@code pos}, or null if no pump's room does. */
    @Nullable
    public static Float at(Level level, BlockPos pos) {
        Map<Long, Room> rooms = ROOMS.get(level.dimension());
        if (rooms == null || rooms.isEmpty())
            return null;
        long key = pos.asLong();
        for (Room room : rooms.values())
            if (room.interior().contains(key))
                return room.tu();
        return null;
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ROOMS.clear();
    }
}

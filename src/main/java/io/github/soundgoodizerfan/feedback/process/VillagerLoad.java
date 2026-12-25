// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Which loads at a cooking station a villager put there. A village cook collects only from these: a player's own food is never theirs to take, and
 * a villager never loads beside a player's. One bit per slot in the station's own saved data (a station with one load uses slot 0), so it survives a
 * reload and a restart; a load with no bit, the default, is not a villager's.
 *
 * <p>A station clears the bit whenever a slot is changed or emptied by anything but the village cook, and the cook sets it after its own call.
 * Slots with nothing in them never count as marked.
 */
public final class VillagerLoad {

    private static final String KEY = "FeedbackVillagerLoad";

    private VillagerLoad() {
    }

    /** Whether the load in {@code slot} of {@code station} was put there by a villager. */
    public static boolean is(BlockEntity station, int slot) {
        return (station.getPersistentData().getInt(KEY) >> slot & 1) != 0;
    }

    /** A villager put the load in {@code slot}. */
    public static void mark(BlockEntity station, int slot) {
        set(station, station.getPersistentData().getInt(KEY) | 1 << slot);
    }

    /** The load in {@code slot} is nobody's in particular again (taken out, replaced, or added to by a hand that is not a villager's). */
    public static void clear(BlockEntity station, int slot) {
        CompoundTag data = station.getPersistentData();
        if (data.contains(KEY))
            set(station, data.getInt(KEY) & ~(1 << slot));
    }

    private static void set(BlockEntity station, int bits) {
        CompoundTag data = station.getPersistentData();
        if (bits == 0)
            data.remove(KEY);
        else
            data.putInt(KEY, bits);
        station.setChanged();
    }
}

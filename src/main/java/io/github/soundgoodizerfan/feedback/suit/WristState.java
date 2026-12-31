// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.netty.buffer.ByteBuf;

/**
 * What an exo bracer remembers on its stack: which of its disks and modules are switched off, and what its Deadman blob is set to.
 *
 * @param off  a bit per thing switched off: {@link #disk} for the disk bays, {@link #module} for the module slots
 * @param line the share of health under which Deadman presses its key, percent
 * @param key  the cast key Deadman presses, 0 to 4
 */
public record WristState(int off, int line, int key) {

    public static final int DISKS = 3, MODULES = 2, LINE_MIN = 10, LINE_MAX = 90, LINE_STEP = 10, KEYS = 5;

    public static final WristState NEW = new WristState(0, 30, 0);

    public static final Codec<WristState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("off", 0).forGetter(WristState::off),
            Codec.intRange(LINE_MIN, LINE_MAX).optionalFieldOf("line", 30).forGetter(WristState::line),
            Codec.intRange(0, KEYS - 1).optionalFieldOf("key", 0).forGetter(WristState::key)
    ).apply(i, WristState::new));

    public static final StreamCodec<ByteBuf, WristState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WristState::off,
            ByteBufCodecs.VAR_INT, WristState::line,
            ByteBufCodecs.VAR_INT, WristState::key,
            WristState::new);

    /** The state on {@code bracer}, or a new one's. */
    public static WristState of(ItemStack bracer) {
        return bracer.getOrDefault(FDataComponents.WRIST.get(), NEW);
    }

    /** The switch bit of disk bay {@code i} (0 to 2, the order of the disk sockets). */
    public static int disk(int i) {
        return 1 << i;
    }

    /** The switch bit of module slot {@code i} (0 or 1, the order of the upgrade sockets). */
    public static int module(int i) {
        return 1 << DISKS + i;
    }

    /** Whether the thing behind switch {@code bit} is on. */
    public boolean on(int bit) {
        return (off & bit) == 0;
    }

    public WristState flip(int bit) {
        return new WristState(off ^ bit, line, key);
    }

    public WristState withLine(int percent) {
        return new WristState(off, Math.max(LINE_MIN, Math.min(LINE_MAX, percent)), key);
    }

    public WristState withKey(int k) {
        return new WristState(off, line, Math.floorMod(k, KEYS));
    }
}

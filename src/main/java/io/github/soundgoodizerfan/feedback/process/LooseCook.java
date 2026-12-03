// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How far a loose stack has cooked (see {@link LooseCooking}).
 *
 * @param done  share of the row's hold worked through, 0 to 1
 * @param peak  the hottest the stack was while it gained that, in Tu: which row ran, and whether it spoiled
 * @param until the game tick the share is counted up to
 */
public record LooseCook(float done, float peak, long until) {

    public static final Codec<LooseCook> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("done").forGetter(LooseCook::done),
            Codec.FLOAT.fieldOf("peak").forGetter(LooseCook::peak),
            Codec.LONG.fieldOf("until").forGetter(LooseCook::until)
    ).apply(i, LooseCook::new));

    public static final StreamCodec<ByteBuf, LooseCook> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, LooseCook::done,
            ByteBufCodecs.FLOAT, LooseCook::peak,
            ByteBufCodecs.VAR_LONG, LooseCook::until,
            LooseCook::new);
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The temperature swing a two-metal join is in: where it started from and the highest it has been since. */
public record HeatCycle(float low, float high) {

    public static final Codec<HeatCycle> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("low").forGetter(HeatCycle::low),
            Codec.FLOAT.fieldOf("high").forGetter(HeatCycle::high)
    ).apply(i, HeatCycle::new));

    public static final StreamCodec<ByteBuf, HeatCycle> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, HeatCycle::low,
            ByteBufCodecs.FLOAT, HeatCycle::high,
            HeatCycle::new);
}

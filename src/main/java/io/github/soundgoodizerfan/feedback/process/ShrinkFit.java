// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A hoop shrunk onto a part: the ring's metal and the interference strain it was fitted with (the share of its length it had
 * grown by when it went on, which it wants back as it cools). What the fit is worth now is {@code modular/item/ShrinkFits}.
 */
public record ShrinkFit(ResourceLocation ring, float strain) {

    public static final Codec<ShrinkFit> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("ring").forGetter(ShrinkFit::ring),
            Codec.FLOAT.fieldOf("strain").forGetter(ShrinkFit::strain)
    ).apply(i, ShrinkFit::new));

    public static final StreamCodec<ByteBuf, ShrinkFit> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, ShrinkFit::ring,
            ByteBufCodecs.FLOAT, ShrinkFit::strain,
            ShrinkFit::new);
}

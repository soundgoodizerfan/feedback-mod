// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How far a loose stack has cooked (see {@link LooseCooking}).
 *
 * @param done  share of the row's hold worked through, 0 to 1
 * @param peak  the hottest the stack was while it gained that, in Tu: which row ran, and whether it spoiled
 * @param until the game tick the share is counted up to
 * @param made  the item the row being worked makes; another row starts its own share
 */
public record LooseCook(float done, float peak, long until, String made) {

    public Tu peakTu() {
        return new Tu(peak);
    }

    public static final Codec<LooseCook> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("done").forGetter(LooseCook::done),
            Codec.FLOAT.fieldOf("peak").forGetter(LooseCook::peak),
            Codec.LONG.fieldOf("until").forGetter(LooseCook::until),
            Codec.STRING.fieldOf("made").forGetter(LooseCook::made)
    ).apply(i, LooseCook::new));

    public static final StreamCodec<ByteBuf, LooseCook> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, LooseCook::done,
            ByteBufCodecs.FLOAT, LooseCook::peak,
            ByteBufCodecs.VAR_LONG, LooseCook::until,
            ByteBufCodecs.STRING_UTF8, LooseCook::made,
            LooseCook::new);
}

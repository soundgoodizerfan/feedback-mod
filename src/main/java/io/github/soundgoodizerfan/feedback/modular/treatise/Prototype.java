// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The mark of a thing built without its volume. It is never taken off.
 *
 * @param volume the volume it was built without, as a school field ({@code "explosives:1"}).
 * @param life   ticks of real work left before it breaks.
 * @param proven the best notes quality it has proven its volume at, 0 for not yet.
 */
public record Prototype(String volume, int life, float proven) {

    public static final Codec<Prototype> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("volume").forGetter(Prototype::volume),
            Codec.INT.fieldOf("life").forGetter(Prototype::life),
            Codec.FLOAT.optionalFieldOf("proven", 0f).forGetter(Prototype::proven)).apply(i, Prototype::new));
}

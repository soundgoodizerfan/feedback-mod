// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.state;

import java.util.Locale;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * The closed vocabulary of combo states (skill rework spec 3.1): what a move needs, leaves or consumes on a body. A move, a modifier or the
 * world may put one on a body; nothing adds a ninth without a ruling. {@code BRACED} is on the fighter, the rest on a target ({@code AIRBORNE}
 * on either). The bit of each is its ordinal, for the synced mask. {@code letter} and {@code colour} (RGB) are its pip, the same over a body's
 * head, on the stamina bar and on the skill screen.
 */
public enum FightState implements StringRepresentable {
    STAGGERED('S', 0xE0A020), PINNED('P', 0x8B5E3C), AIRBORNE('A', 0x4FB6E8), MARKED('M', 0xD81B60),
    UNAWARE('U', 0x4CAF50), BRACED('B', 0x3F6FB5), HOT('H', 0xE8431F), DISORDERED('D', 0x8E44AD);

    public static final Codec<FightState> CODEC = StringRepresentable.fromEnum(FightState::values);
    public static final StreamCodec<ByteBuf, FightState> STREAM = ByteBufCodecs.idMapper(i -> values()[i], FightState::ordinal);

    public final String letter;
    public final int colour;

    FightState(char letter, int colour) {
        this.letter = String.valueOf(letter);
        this.colour = colour;
    }

    public int bit() {
        return 1 << ordinal();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}

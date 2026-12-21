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
 * on either). The bit of each is its ordinal, for the synced mask.
 */
public enum FightState implements StringRepresentable {
    STAGGERED, PINNED, AIRBORNE, MARKED, UNAWARE, BRACED, HOT, DISORDERED;

    public static final Codec<FightState> CODEC = StringRepresentable.fromEnum(FightState::values);
    public static final StreamCodec<ByteBuf, FightState> STREAM = ByteBufCodecs.idMapper(i -> values()[i], FightState::ordinal);

    public int bit() {
        return 1 << ordinal();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}

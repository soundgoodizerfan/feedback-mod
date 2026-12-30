// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.skill;

import java.util.Locale;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * A fighter's rule change (skill rework spec 5): learned with a level of a style ({@code "modifier": id}), equipped in the socket of its slot, one per
 * slot, so modifiers never stack. A modifier is a rule, not a stat, and a trade: every one costs something.
 */
public enum Modifier implements StringRepresentable {
    WIND_UP(Slot.FORM), REFLEX(Slot.FORM), NEIGHBOURS(Slot.FORM), EPICENTRE(Slot.FORM), HANDS_OFF(Slot.FORM),
    IRONFOOT(Slot.FOOTING), LOW_GUARD(Slot.FOOTING), HIGH_GROUND(Slot.FOOTING), DRIFTER(Slot.FOOTING), LIFELINE(Slot.FOOTING),
    BANKED(Slot.FLOW), MAILED(Slot.FLOW), FADE(Slot.FLOW), DUELIST(Slot.FLOW), CULL(Slot.FLOW), BLOOD_PRICE(Slot.FLOW);

    /** Form: what a cast is. Footing: how you hold ground. Flow: how casts and stamina come back. */
    public enum Slot {
        FORM, FOOTING, FLOW
    }

    public final Slot slot;

    Modifier(Slot slot) {
        this.slot = slot;
    }

    public static final Codec<Modifier> CODEC = StringRepresentable.fromEnum(Modifier::values);
    public static final StreamCodec<ByteBuf, Modifier> STREAM = ByteBufCodecs.idMapper(i -> values()[i], Modifier::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}

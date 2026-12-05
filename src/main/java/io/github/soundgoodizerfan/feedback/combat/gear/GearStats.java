// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.combat.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * What the deflector bracer is made of and what that made of it, kept on the stack. The materials ride
 * along so the tooltip and the tint can name them; nothing re-derives from them at runtime.
 *
 * @param window ticks added to the parry window
 * @param joint  fraction of the parrying weapon's joint rating added
 */
public record GearStats(ResourceLocation shell, ResourceLocation strap, float window, float joint) {

    public static final Codec<GearStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("shell").forGetter(GearStats::shell),
            ResourceLocation.CODEC.fieldOf("strap").forGetter(GearStats::strap),
            Codec.FLOAT.fieldOf("window").forGetter(GearStats::window),
            Codec.FLOAT.fieldOf("joint").forGetter(GearStats::joint)
    ).apply(i, GearStats::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GearStats> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, GearStats::shell, ResourceLocation.STREAM_CODEC, GearStats::strap,
            ByteBufCodecs.FLOAT, GearStats::window, ByteBufCodecs.FLOAT, GearStats::joint, GearStats::new);
}

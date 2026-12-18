// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.Map;
import java.util.TreeMap;

import com.mojang.serialization.Codec;

import net.minecraft.resources.ResourceLocation;

/**
 * What is dissolved in a {@code feedback:solution}: millibuckets of each ion by id, riding on the fluid stack as a data component the way a
 * crude's grade does (modelled on the crucible's {@link AlloyMix} ledger). Fluid stacks with different ledgers never stack, so pipes and plain tanks
 * carry one ledger each and never merge two; mixing happens in the reactor ({@link IonGrid}).
 */
public record IonLedger(Map<ResourceLocation, Integer> ions) {

    public static final IonLedger EMPTY = new IonLedger(Map.of());

    public static final Codec<IonLedger> CODEC = Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).xmap(IonLedger::new, IonLedger::ions);

    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, IonLedger> STREAM_CODEC =
            net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public int of(ResourceLocation ion) {
        return ions.getOrDefault(ion, 0);
    }

    /** A copy with {@code mb} more (or fewer, if negative) of {@code ion}; an ion at zero is dropped. */
    public IonLedger with(ResourceLocation ion, int mb) {
        Map<ResourceLocation, Integer> out = new TreeMap<>(ions);
        int now = out.getOrDefault(ion, 0) + mb;
        if (now <= 0)
            out.remove(ion);
        else
            out.put(ion, now);
        return new IonLedger(out);
    }

    public IonLedger plus(IonLedger other) {
        IonLedger out = this;
        for (var e : other.ions.entrySet())
            out = out.with(e.getKey(), e.getValue());
        return out;
    }

    public boolean isEmpty() {
        return ions.isEmpty();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.bimetallic;

import java.util.Map;
import java.util.OptionalDouble;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.ControlTuning;
import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The two metals a strip is bonded from. The strip bows by the difference of their thermal expansion times how far it has warmed, and
 * snaps over at one bend, so a pair that differs more trips cooler. Order does not matter: it only says which way the strip bows.
 */
public record Bimetal(ResourceLocation first, ResourceLocation second) {

    public static final Codec<Bimetal> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("first").forGetter(Bimetal::first),
            ResourceLocation.CODEC.fieldOf("second").forGetter(Bimetal::second)).apply(i, Bimetal::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Bimetal> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, Bimetal::first, ResourceLocation.STREAM_CODEC, Bimetal::second, Bimetal::new);

    /** What a strip with no metals recorded is made of. */
    public static final Bimetal DEFAULT = new Bimetal(Feedback.id("copper"), Feedback.id("wrought_iron"));

    /** The temperature the strip trips at, Tu; empty when the pair does not differ enough ever to bend it over. */
    public OptionalDouble tripTu(Map<ResourceLocation, Material> materials) {
        Material a = materials.get(first), b = materials.get(second);
        if (a == null || b == null || a.thermal().expansion().isEmpty() || b.thermal().expansion().isEmpty())
            return OptionalDouble.empty();
        float difference = Math.abs(a.thermal().expansion().get() - b.thermal().expansion().get());
        if (difference < ControlTuning.BIMETALLIC_MIN_DIFFERENCE)
            return OptionalDouble.empty();
        return OptionalDouble.of(ThermalTuning.AMBIENT_TU.value() + ControlTuning.BIMETALLIC_BEND / difference);
    }

    /** A strip of this pair. */
    public ItemStack stack() {
        ItemStack stack = new ItemStack(FItems.BIMETALLIC_STRIP.get());
        stack.set(FDataComponents.BIMETAL.get(), this);
        return stack;
    }
}

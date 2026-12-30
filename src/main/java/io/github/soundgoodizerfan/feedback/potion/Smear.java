// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.potion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * A sticky or springy stuff spread over a piece of gear: it touches in place of the gear's own material, spent by use.
 *
 * @param material the smeared material's id.
 * @param uses     uses left; at 0 the component is removed.
 */
public record Smear(ResourceLocation material, int uses) {

    /** The gear that takes a smear. */
    public static final TagKey<Item> SMEARABLE = TagKey.create(Registries.ITEM, Feedback.id("smearable"));

    public static final Codec<Smear> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("material").forGetter(Smear::material),
            Codec.INT.fieldOf("uses").forGetter(Smear::uses)
    ).apply(i, Smear::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Smear> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    /** Whether a surface of {@code material} holds what it touches. */
    public static boolean sticky(Material material) {
        return material != null && material.traits().contains(Material.Trait.STICKY);
    }

    /** Whether a surface of {@code material} throws back what it touches. */
    public static boolean springy(Material material) {
        return material != null && material.get(io.github.soundgoodizerfan.feedback.process.MaterialFacets.PERKS)
                .getOrDefault(Material.Perk.BOUNCE, 0) > 0;
    }
}

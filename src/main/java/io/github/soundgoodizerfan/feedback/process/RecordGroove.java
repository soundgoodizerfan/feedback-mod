// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * What a record stamper carries: the disc whose groove was grown into it, and the metal it was grown in. A component must compare by value
 * and never change, which a bare {@link ItemStack} does not, so the disc is copied on the way in and out (as {@link BuiltCircuit}). The whole
 * stack is kept, not the item id: a mod whose discs are one item with the song in a component copies as well as any other.
 */
public final class RecordGroove {

    public static final Codec<RecordGroove> CODEC = RecordCodecBuilder.create(i -> i.group(
            ItemStack.CODEC.fieldOf("disc").forGetter(RecordGroove::disc),
            ResourceLocation.CODEC.fieldOf("metal").forGetter(RecordGroove::metal)
    ).apply(i, RecordGroove::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, RecordGroove> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, RecordGroove::disc,
            ResourceLocation.STREAM_CODEC, RecordGroove::metal,
            RecordGroove::new);

    private final ItemStack disc;
    private final ResourceLocation metal;

    public RecordGroove(ItemStack disc, ResourceLocation metal) {
        this.disc = disc.copyWithCount(1);
        this.metal = metal;
    }

    /** A fresh disc with this groove in it. */
    public ItemStack disc() {
        return disc.copy();
    }

    public ResourceLocation metal() {
        return metal;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof RecordGroove g && metal.equals(g.metal) && ItemStack.matches(disc, g.disc);
    }

    @Override
    public int hashCode() {
        return 31 * ItemStack.hashItemAndComponents(disc) + metal.hashCode();
    }
}

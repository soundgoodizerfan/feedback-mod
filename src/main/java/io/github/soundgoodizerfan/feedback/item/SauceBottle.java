// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * What is in a sauce bottle: one ladled sauce serving, and how many servings of it are left.
 *
 * @param sauce    the serving as it came from the pot or the bowl, with its own components
 * @param servings how much of a serving is inside, 0 to {@code ModularTuning.SAUCE_BOTTLE_SERVINGS}
 */
public record SauceBottle(ItemStack sauce, float servings) {

    public static final Codec<SauceBottle> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("sauce").forGetter(SauceBottle::sauce),
            Codec.FLOAT.fieldOf("servings").forGetter(SauceBottle::servings)
    ).apply(instance, SauceBottle::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SauceBottle> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, SauceBottle::sauce,
            ByteBufCodecs.FLOAT, SauceBottle::servings,
            SauceBottle::new);
}

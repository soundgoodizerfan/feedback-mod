// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

/**
 * What a dish was before it became one of ours ({@code modular/prep/ForeignDishes}): the other mod's item, whose name, hunger, saturation and effects the
 * dish keeps in proportion to how much of the original food still lies on it.
 *
 * @param item  the item it was; an id, so a stack outlives the mod
 * @param foods the foods it came with, material to amount in whole foods
 * @param bare  it came with no container of its own, so none is left when it is eaten
 * @param soup  it is a soup or a stew, though its foods lie in it whole
 */
public record HostDish(ResourceLocation item, Map<ResourceLocation, Float> foods, boolean bare, boolean soup) {

    public static final Codec<HostDish> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(HostDish::item),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.FLOAT).fieldOf("foods").forGetter(HostDish::foods),
            Codec.BOOL.optionalFieldOf("bare", false).forGetter(HostDish::bare),
            Codec.BOOL.optionalFieldOf("soup", false).forGetter(HostDish::soup)
    ).apply(i, HostDish::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, HostDish> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, HostDish::item,
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.FLOAT), HostDish::foods,
            ByteBufCodecs.BOOL, HostDish::bare,
            ByteBufCodecs.BOOL, HostDish::soup,
            HostDish::new);

    public HostDish {
        foods = Map.copyOf(foods);
    }

    /** The share of the original food in {@code now}, 0 to 1. What was added since counts for nothing, so a steak swapped for a berry is a steak gone. */
    public float left(Map<ResourceLocation, Float> now) {
        float all = 0f, kept = 0f;
        for (Map.Entry<ResourceLocation, Float> e : foods.entrySet()) {
            all += e.getValue();
            kept += Math.min(e.getValue(), now.getOrDefault(e.getKey(), 0f));
        }
        return all <= 0f ? 0f : kept / all;
    }

    /** Whether {@code now} is exactly the food it came with: only then is it still the dish its name says. */
    public boolean intact(Map<ResourceLocation, Float> now) {
        return now.keySet().equals(foods.keySet()) && foods.entrySet().stream().allMatch(e -> Math.abs(e.getValue() - now.get(e.getKey())) < 0.01f);
    }

    public Optional<Item> host() {
        return BuiltInRegistries.ITEM.getOptional(item);
    }

    /** What the item gave as its mod made it; empty when the mod is gone. */
    public Optional<FoodProperties> food() {
        return host().map(i -> i.components().get(DataComponents.FOOD));
    }
}

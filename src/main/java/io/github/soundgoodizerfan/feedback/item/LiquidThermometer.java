// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.item;

import java.util.Map;
import java.util.OptionalDouble;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FItems;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The liquid and the glass a liquid thermometer is built of. The liquid's freezing and boiling points set where it reads, the glass's service
 * temperature caps it, and how far the liquid out-expands the glass sets how fine the column is.
 */
public record LiquidThermometer(ResourceLocation liquid, ResourceLocation glass) {

    public static final Codec<LiquidThermometer> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("liquid").forGetter(LiquidThermometer::liquid),
            ResourceLocation.CODEC.fieldOf("glass").forGetter(LiquidThermometer::glass)).apply(i, LiquidThermometer::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, LiquidThermometer> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, LiquidThermometer::liquid, ResourceLocation.STREAM_CODEC, LiquidThermometer::glass, LiquidThermometer::new);

    /** What a thermometer with nothing recorded is built of. */
    public static final LiquidThermometer DEFAULT = new LiquidThermometer(
            io.github.soundgoodizerfan.feedback.Feedback.id("mercury"), io.github.soundgoodizerfan.feedback.Feedback.id("glass"));

    /** The coldest the column reads, Tu: the liquid's melting point. Empty for a pair that cannot be built. */
    public OptionalDouble low(Map<ResourceLocation, Material> materials) {
        Material liquid = materials.get(this.liquid);
        return valid(materials) && liquid.thermal().meltingPoint().isPresent()
                ? OptionalDouble.of(liquid.thermal().meltingPoint().get().value()) : OptionalDouble.empty();
    }

    /** The hottest the column reads, Tu: the liquid's boiling point or the glass's service temperature, whichever is lower. */
    public OptionalDouble high(Map<ResourceLocation, Material> materials) {
        Material liquid = materials.get(this.liquid), glass = materials.get(this.glass);
        if (!valid(materials) || liquid.thermal().boilingPoint().isEmpty() || glass.thermal().serviceTemperature().isEmpty())
            return OptionalDouble.empty();
        return OptionalDouble.of(Math.min(liquid.thermal().boilingPoint().get().value(), glass.thermal().serviceTemperature().get().value()));
    }

    /** The step of the scale, Tu, to the nearest half and never under a half; empty when the liquid does not out-expand its glass. */
    public OptionalDouble resolution(Map<ResourceLocation, Material> materials) {
        if (!valid(materials))
            return OptionalDouble.empty();
        float gap = materials.get(liquid).thermal().expansion().get() - materials.get(glass).thermal().expansion().get();
        if (gap <= 0f)
            return OptionalDouble.empty();
        return OptionalDouble.of(Math.max(0.5, Math.round(ItemTuning.LIQUID_THERMOMETER_K / gap * 2f) / 2.0));
    }

    /** Whether the pair can be built: a liquid with a range and an expansion, a glass with an expansion and a service temperature, a column that rises. */
    private boolean valid(Map<ResourceLocation, Material> materials) {
        Material liquid = materials.get(this.liquid), glass = materials.get(this.glass);
        return liquid != null && glass != null && glass.kind().filter(k -> k == Material.Kind.GLASS).isPresent()
                && liquid.thermal().expansion().isPresent() && glass.thermal().expansion().isPresent()
                && liquid.thermal().meltingPoint().isPresent() && liquid.thermal().boilingPoint().isPresent()
                && liquid.thermal().expansion().get() > glass.thermal().expansion().get();
    }

    /** Whether the column reads {@code truth}: inside the range, and the pair is buildable. */
    public boolean covers(Map<ResourceLocation, Material> materials, float truth) {
        OptionalDouble low = low(materials), high = high(materials);
        return low.isPresent() && high.isPresent() && resolution(materials).isPresent() && truth >= low.getAsDouble() && truth <= high.getAsDouble();
    }

    /** Whether the pair can be built at all: the recipe's gate. */
    public boolean buildable(Map<ResourceLocation, Material> materials) {
        OptionalDouble low = low(materials), high = high(materials);
        return resolution(materials).isPresent() && low.isPresent() && high.isPresent() && high.getAsDouble() > low.getAsDouble();
    }

    public ItemStack stack() {
        ItemStack stack = new ItemStack(FItems.LIQUID_THERMOMETER.get());
        stack.set(FDataComponents.LIQUID_THERMOMETER.get(), this);
        return stack;
    }
}

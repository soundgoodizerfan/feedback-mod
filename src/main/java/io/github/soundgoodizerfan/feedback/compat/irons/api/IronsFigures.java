// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.compat.irons.api;

import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;

/** Finds the Iron's attributes behind the ids {@code modular/bake/MagicGear} reads a spellbook's or staff's figures in. */
final class IronsFigures {

    private IronsFigures() {
    }

    /** Hands {@code out} each attribute of {@code shares} that is registered and worth anything. */
    static void each(Map<String, Double> shares, BiConsumer<Holder<Attribute>, Double> out) {
        shares.forEach((id, amount) -> {
            if (Math.abs(amount) > 1.0E-4)
                attribute(id).ifPresent(attribute -> out.accept(attribute, amount));
        });
    }

    static Optional<Holder.Reference<Attribute>> attribute(String id) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(id));
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;

/**
 * The mix a powder material is the stock of, stated on the powder's own file ({@code powder} facet): the fuel and oxidiser whose figures its
 * chamber figures belong to, and the share of burn promoter (sulfur) in it. Every other mix's figures are read against these
 * ({@code weapon/Powder}), so the stock mix gives the material's own figures and no id is named in code.
 */
public record PowderReference(ResourceLocation fuel, ResourceLocation oxidiser, float promoterShare) {
    public static final Codec<PowderReference> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("fuel").forGetter(PowderReference::fuel),
            ResourceLocation.CODEC.fieldOf("oxidiser").forGetter(PowderReference::oxidiser),
            Codec.floatRange(0f, 1f).fieldOf("promoter_share").forGetter(PowderReference::promoterShare)).apply(i, PowderReference::new));
}

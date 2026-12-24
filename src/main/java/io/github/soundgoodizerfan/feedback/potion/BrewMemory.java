// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.potion;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The last good brew a player made in one stand, as the hands did it: each ingredient in the order it went in, how far it was stirred in, the
 * heat of the pot when the brew was cooked and the effect it landed on. The stand keeps it with the block; a dud never replaces it. A helper
 * (a villager) repeats exactly this through the stand's own stir and brew code, so the result lands where the player's did.
 *
 * @param steps   the ingredients in order; the last may be part way through.
 * @param heat    the pot's temperature (Tu) when it was cooked.
 * @param effect  the effect the brew landed on (its name is what the stand says it remembers).
 */
public record BrewMemory(List<Step> steps, float heat, ResourceLocation effect) {

    /** One ingredient: a single unit of the stack as it went in (its cut included), the fraction of its curve that was stirred in, and how rotten it was then. */
    public record Step(ItemStack stack, float stirred, float rot) {

        public static final Codec<Step> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.STRICT_CODEC.fieldOf("stack").forGetter(Step::stack),
                Codec.FLOAT.fieldOf("stirred").forGetter(Step::stirred),
                Codec.FLOAT.fieldOf("rot").forGetter(Step::rot)).apply(i, Step::new));
    }

    public static final Codec<BrewMemory> CODEC = RecordCodecBuilder.create(i -> i.group(
            Step.CODEC.listOf().fieldOf("steps").forGetter(BrewMemory::steps),
            Codec.FLOAT.fieldOf("heat").forGetter(BrewMemory::heat),
            ResourceLocation.CODEC.fieldOf("effect").forGetter(BrewMemory::effect)).apply(i, BrewMemory::new));

    /** How far from the remembered heat (Tu) a pot may be and still be the same heat: the pot is pinned at boiling with water in, so a fire hot enough reads as one heat. */
    public static final float HEAT_SLACK = 5f;

    /** The pace a helper stirs at (0 to 1): the memory keeps how far, not how fast. shortcut: one steady pace, when the pace of a player's stirring is worth keeping. */
    public static final float REPLAY_PACE = 0.5f;

    /** Whether a pot at {@code temperature} is at the heat this brew was made at. */
    public boolean heatMatches(float temperature) {
        return Math.abs(temperature - heat) <= HEAT_SLACK;
    }

    /** The translation key of the effect it remembers. */
    public String effectKey() {
        return net.minecraft.Util.makeDescriptionId("effect", effect);
    }
}

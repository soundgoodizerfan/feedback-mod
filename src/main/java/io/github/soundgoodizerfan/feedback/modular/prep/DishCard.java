// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * A recipe card: a blueprint for food, written in kinds and never in item ids. It holds the dish type, the kind of each piece laid, the
 * process grades and composition of the dish it was written from (cook, char, salt, smoke and the shares, the {@link DishProfile#AXES}) and
 * the cuisine. A card never refuses anything: held in the off hand while plating it says which kinds are still missing, and in the Prep
 * Table's slot it dims the foods it does not ask for.
 *
 * @param type    the dish type the card was written for.
 * @param kinds   the kind of each piece of food, bottom first. A shaped container is not listed.
 * @param profile the target figures by {@link Fig} name, the axes of {@link DishProfile#AXES}.
 * @param cuisine the {@code CUISINE_*} figure name the dish leaned to, empty for none.
 * @param title   what the dish was called; empty when written from a dish with no name.
 */
public record DishCard(ResourceLocation type, List<Material.Kind> kinds, Map<String, Float> profile, String cuisine, String title) {

    public static final Codec<DishCard> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("type").forGetter(DishCard::type),
            Material.Kind.CODEC.listOf().fieldOf("kinds").forGetter(DishCard::kinds),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("profile", Map.of()).forGetter(DishCard::profile),
            Codec.STRING.optionalFieldOf("cuisine", "").forGetter(DishCard::cuisine),
            Codec.STRING.optionalFieldOf("title", "").forGetter(DishCard::title)).apply(i, DishCard::new));

    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, DishCard> STREAM_CODEC =
            net.minecraft.network.codec.ByteBufCodecs.fromCodec(CODEC);

    /** The kinds the card asks for that {@code has} does not cover, piece for piece. */
    public List<Material.Kind> missing(List<Material.Kind> has) {
        List<Material.Kind> out = new ArrayList<>(kinds);
        has.forEach(out::remove);
        return out;
    }

    /**
     * Writes a card from a finished dish, as the player's act of writing it down: the kind each food part was, the figures it reads now and
     * the cuisine it leans to. Null when the stack is no dish or has no food part.
     */
    public static DishCard from(net.minecraft.world.item.ItemStack dish, Level level, String title) {
        GearBuild design = DishBake.buildOf(dish);
        ModularFigures figures = design == null ? null : DishProfile.read(dish, level);
        if (figures == null)
            return null;
        List<Material.Kind> kinds = Plating.kinds(dish, level);
        if (kinds.isEmpty())
            return null;
        Map<String, Float> profile = new java.util.LinkedHashMap<>();
        for (DishProfile.Axis axis : DishProfile.AXES)
            profile.put(axis.fig().name(), figures.get(axis.fig()));
        Fig lean = DishProfile.cuisine(figures);
        return new DishCard(design.type(), kinds, profile, lean == null ? "" : lean.name(), title);
    }

    /** The target in adjectives, one line per axis that is not at the bottom of its span: the same words the tasting spoon says. */
    public List<Component> target() {
        List<Component> out = new ArrayList<>();
        for (DishProfile.Axis axis : DishProfile.AXES) {
            float v = profile.getOrDefault(axis.fig().name(), 0f);
            int band = Math.min(3, Math.max(0, (int) ((v - axis.lo()) / Math.max(1e-3f, axis.hi() - axis.lo()) * 4f)));
            if (band == 0)
                continue;
            String name = axis.fig().name().toLowerCase(Locale.ROOT);
            out.add(Component.translatable("tooltip.feedback.tasting.line", Component.translatable("village.feedback.noun." + name),
                    Component.translatable("village.feedback.term." + name + "." + band)));
        }
        return out;
    }
}

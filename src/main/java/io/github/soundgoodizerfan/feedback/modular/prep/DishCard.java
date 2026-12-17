// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.prep;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * A recipe card: a blueprint for food, written in kinds and never in item ids. It holds the layout (the dish type, and the kind of food each
 * food slot took), the process grades and composition of the dish it was written from (cook, char, salt, smoke and the shares, the
 * {@link DishProfile#AXES}) and the cuisine. The Prep Table never refuses a legal composition because of a card: a card in its slot only
 * narrows the fan to parts of the card's kinds, picks the card's dish type and tells the target in adjectives.
 *
 * @param type    the dish type the card was written for.
 * @param slots   one entry per food slot: the role and the kind of food that filled it. A container is not listed.
 * @param profile the target figures by {@link Fig} name, the axes of {@link DishProfile#AXES}.
 * @param cuisine the {@code CUISINE_*} figure name the dish leaned to, empty for none.
 * @param title   what the dish was called; empty when written from a dish with no name.
 */
public record DishCard(ResourceLocation type, List<Slot> slots, Map<String, Float> profile, String cuisine, String title) {

    /** A food slot of the card: the role and what kind of food it takes. */
    public record Slot(String role, Material.Kind kind) {
        static final Codec<Slot> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("role").forGetter(Slot::role),
                Material.Kind.CODEC.fieldOf("kind").forGetter(Slot::kind)).apply(i, Slot::new));
    }

    public static final Codec<DishCard> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("type").forGetter(DishCard::type),
            Slot.CODEC.listOf().fieldOf("slots").forGetter(DishCard::slots),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("profile", Map.of()).forGetter(DishCard::profile),
            Codec.STRING.optionalFieldOf("cuisine", "").forGetter(DishCard::cuisine),
            Codec.STRING.optionalFieldOf("title", "").forGetter(DishCard::title)).apply(i, DishCard::new));

    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, DishCard> STREAM_CODEC =
            net.minecraft.network.codec.ByteBufCodecs.fromCodec(CODEC);

    /** Whether a part of this material kind fits some food slot of the card. */
    public boolean takes(Material.Kind kind) {
        for (Slot s : slots)
            if (s.kind() == kind)
                return true;
        return false;
    }

    /**
     * Writes a card from a finished dish, as the player's act of writing it down: the kind each food part was, the figures it reads now and
     * the cuisine it leans to. Null when the stack is no dish or has no food part.
     */
    public static DishCard from(net.minecraft.world.item.ItemStack dish, Level level, String title) {
        GearBuild design = DishBake.buildOf(dish);
        GearData data = GearData.known();
        GearType type = design == null ? null : data.dishes().get(design.type());
        ModularFigures figures = DishProfile.read(dish, level);
        if (type == null || figures == null || !DishProfile.is(dish))
            return null;
        List<Slot> slots = new ArrayList<>();
        for (Map.Entry<String, List<GearBuild.Fill>> socket : design.sockets().entrySet())
            for (GearBuild.Fill p : socket.getValue()) {
                if (DishBake.shell(type, socket.getKey(), p, data))
                    continue;
                Material m = MaterialTable.get().materials().get(p.material());
                if (m != null && !m.get(MaterialFacets.FOOD).isEmpty() && m.kind().isPresent())
                    slots.add(new Slot(socket.getKey(), m.kind().get()));
            }
        if (slots.isEmpty())
            return null;
        Map<String, Float> profile = new java.util.LinkedHashMap<>();
        for (DishProfile.Axis axis : DishProfile.AXES)
            profile.put(axis.fig().name(), figures.get(axis.fig()));
        Fig lean = DishProfile.cuisine(figures);
        return new DishCard(design.type(), slots, profile, lean == null ? "" : lean.name(), title);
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

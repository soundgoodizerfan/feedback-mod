// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The cavity a mold carries: the shape of a thing pressed into clay (or poured round in metal), kept as a copy of that thing. No mold
 * shape is authored or registered: whatever the player presses is the shape, and what it makes, how much melt it takes and whether it
 * sets as dust all follow from it.
 *
 * <p>A <em>part</em> (a pickaxe head, a blade) is kept with the {@link MadeOf} it was pressed with, so a cast comes out the same part in
 * the melt's metal, with the same variant and the same axes (blade width, barb, tines): only the as-built axes are carried, never the
 * forge work, attunements or live state of the pattern. A <em>plain form</em> (an ingot, a rod, a bullet) is kept as the item and cast
 * as that form of the melt's material.
 *
 * <p>Idea taken from Tinkers' Construct (MIT; design only, no code or assets): a blank is pressed with a pattern that comes back, and the
 * recipe is found at the first pour with the amount set from it. Rejected there: a registered cast item per shape, a pattern mapped to a
 * fixed result, a flat fluid cost per type and a hand-typed cooling time.
 *
 * @param pattern the pressed thing, count 1.
 * @param forming a metal mold still setting round its own pattern: what it makes is the mold itself, not a cast of the pattern.
 */
public record Impression(ItemStack pattern, boolean forming) {

    public static final Codec<Impression> CODEC = RecordCodecBuilder.create(i -> i.group(
            ItemStack.CODEC.fieldOf("pattern").forGetter(Impression::pattern),
            Codec.BOOL.optionalFieldOf("forming", false).forGetter(Impression::forming)
    ).apply(i, Impression::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Impression> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, Impression::pattern,
            ByteBufCodecs.BOOL, Impression::forming,
            Impression::new);

    /** The impression of one thing, if it is something a mold can take: a part, or a form of a material. */
    public static Optional<Impression> of(ItemStack thing) {
        if (thing.isEmpty() || thing.getItem() instanceof io.github.soundgoodizerfan.feedback.item.MoldItem)
            return Optional.empty();
        ItemStack one = thing.copyWithCount(1);
        one.remove(FDataComponents.TEMPERATURE.get());
        one.remove(FDataComponents.HEATED_AT.get());
        Impression impression = new Impression(one, false);
        return impression.isPart() || impression.located().isPresent() ? Optional.of(impression) : Optional.empty();
    }

    public boolean isPart() {
        return pattern.getItem() instanceof ModularPartItem && pattern.has(FModular.FILL.get());
    }

    private Optional<Material.Located> located() {
        return Material.find(MaterialTable.get().materials(), pattern);
    }

    /** The form a plain pattern is ({@code ingot}, {@code rod}, {@code dust}); a part's is its own item name. */
    public String form() {
        if (isPart())
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(pattern.getItem()).getPath();
        return located().map(Material.Located::form).orElse("ingot");
    }

    /** How many of a plain form one pour makes: a form smaller than an ingot comes several to the pour. */
    public int count() {
        if (isPart())
            return 1;
        int mb = formMb(form());
        return mb >= FormType.DEFAULT_MB ? 1 : Math.max(1, FormType.DEFAULT_MB / mb);
    }

    /** The melt the cavity takes, in mB: the stock a part is made of times its cells, or the plain form's own volume times how many a pour makes. */
    public int volume() {
        if (isPart()) {
            GearBuild.Fill made = pattern.get(FModular.FILL.get());
            return Math.max(1, made.count()) * formMb(made.stock());
        }
        return count() * formMb(form());
    }

    /** A pattern of dust is shattered by water into dust, never left to set on its own (atomising). */
    public boolean quenched() {
        return !isPart() && form().equals("dust");
    }

    private static int formMb(String form) {
        FormType type = FormItems.types().get(form);
        return type == null ? FormType.DEFAULT_MB : type.mb();
    }

    /** What a pour of this melt sets into: the same part in its metal, or the same form of it. Empty where the melt has no such thing. */
    public Optional<ItemStack> resultIn(ResourceLocation meltId, Material melt) {
        if (isPart()) {
            if (melt.kind().filter(k -> k == Material.Kind.METAL).isEmpty() || !melt.items(meltId).containsKey("ingot"))
                return Optional.empty();
            GearBuild.Fill made = pattern.get(FModular.FILL.get());
            if (!shapeAdmits(made.variant(), melt))
                return Optional.empty();
            ItemStack out = new ItemStack(pattern.getItem(), 1);
            java.util.Map<String, ResourceLocation> cast = new java.util.HashMap<>();
            made.materials().keySet().forEach(n -> cast.put(n, meltId));
            out.set(FModular.FILL.get(), new GearBuild.Fill(made.part(), made.variant(), cast, made.form(), made.count(), made.axes(), 1f, 0));
            return Optional.of(out);
        }
        var item = melt.items(meltId).get(form());
        return item == null ? Optional.empty() : Optional.of(new ItemStack(item, count()));
    }

    /** Whether the shape this part pattern was made in takes the melt: a cloth shape's impression cannot be cast in metal, nor one with a slot the melt cannot fill. */
    private boolean shapeAdmits(String variant, Material melt) {
        String item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(pattern.getItem()).toString();
        for (GearPart part : GearData.known().parts().values()) {
            if (!part.item().equals(item) && !part.item().equals(item.substring(item.indexOf(':') + 1)))
                continue;
            for (GearPart.Material m : part.materials().values()) {
                if (!m.variants().isEmpty() && !m.variants().contains(variant))
                    continue;
                boolean kind = m.kinds().isEmpty() || melt.kind().filter(k -> m.kinds().contains(k.name().toLowerCase(java.util.Locale.ROOT))).isPresent();
                if (!kind || !m.fixed().isEmpty() || !MaterialNeeds.hasAll(melt, m.needs()))
                    return false;
            }
        }
        return true;
    }

    public Impression forming(boolean f) {
        return new Impression(pattern, f);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Impression i && i.forming == forming && ItemStack.isSameItemSameComponents(pattern, i.pattern);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashItemAndComponents(pattern) * 31 + (forming ? 1 : 0);
    }
}

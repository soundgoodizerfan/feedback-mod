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
 * The cavity a mold carries: the shape of a thing pressed into clay (or poured round in metal), never its material. No mold
 * shape is authored or registered: whatever the player presses is the shape, and what it makes, how much melt it takes and whether it
 * sets as dust all follow from it.
 *
 * <p>A <em>part</em> (a pickaxe head, a blade) is kept as a copy with every material slot set to {@link #SHAPE}, so a cast comes out the
 * same part in the melt's metal, with the same variant and the same axes (blade width, barb, tines): only the as-built axes are carried,
 * never the pattern's material, forge work, attunements or live state. A <em>plain form</em> (an ingot, a rod, a bullet) is kept as the
 * form's name and cast as that form of the melt's material. Two molds of one shape are the same item and stack, whatever pressed them.
 *
 * <p>Idea taken from Tinkers' Construct (MIT; design only, no code or assets): a blank is pressed with a pattern that comes back, and the
 * recipe is found at the first pour with the amount set from it. Rejected there: a registered cast item per shape, a pattern mapped to a
 * fixed result, a flat fluid cost per type and a hand-typed cooling time.
 *
 * @param form    the plain form pressed ({@code ingot}, {@code rod}); for a part, its item name.
 * @param part    the pressed part with its materials set to {@link #SHAPE}, count 1; empty for a plain form.
 * @param forming a metal mold still setting round its own pattern: what it makes is the mold itself, not a cast of the pattern.
 */
public record Impression(String form, ItemStack part, boolean forming) {

    /** The material every slot of a kept part reads: a part's shape has none of its own. */
    public static final ResourceLocation SHAPE = io.github.soundgoodizerfan.feedback.Feedback.id("shape");

    public static final Codec<Impression> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("form").forGetter(Impression::form),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("part", ItemStack.EMPTY).forGetter(Impression::part),
            Codec.BOOL.optionalFieldOf("forming", false).forGetter(Impression::forming)
    ).apply(i, Impression::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Impression> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Impression::form,
            ItemStack.OPTIONAL_STREAM_CODEC, Impression::part,
            ByteBufCodecs.BOOL, Impression::forming,
            Impression::new);

    /** A plain form's cavity (an ingot, a rod), as a creative tab or a pressed form makes it. */
    public static Impression ofForm(String form) {
        return new Impression(form, ItemStack.EMPTY, false);
    }

    /** The impression of one thing, if it is something a mold can take: a part, or a form of a material. Only its shape is kept. */
    public static Optional<Impression> of(ItemStack thing) {
        if (thing.isEmpty() || thing.getItem() instanceof io.github.soundgoodizerfan.feedback.item.MoldItem)
            return Optional.empty();
        GearBuild.Fill made = thing.get(FModular.FILL.get());
        if (thing.getItem() instanceof ModularPartItem && made != null) {
            ItemStack shape = new ItemStack(thing.getItem());
            java.util.Map<String, ResourceLocation> none = new java.util.HashMap<>();
            made.materials().keySet().forEach(n -> none.put(n, SHAPE));
            shape.set(FModular.FILL.get(), new GearBuild.Fill(made.part(), made.variant(), none, made.form(), made.count(), made.axes(), 1f, 0));
            return Optional.of(new Impression(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(thing.getItem()).getPath(), shape, false));
        }
        return Material.find(MaterialTable.get().materials(), thing).map(l -> ofForm(l.form()));
    }

    public boolean isPart() {
        return !part.isEmpty();
    }

    /** The shape's own name with no material: "Ingot", "Pickaxe Head", a variant's name. */
    public net.minecraft.network.chat.Component name() {
        GearBuild.Fill made = part.get(FModular.FILL.get());
        String key = made != null && !made.variant().isEmpty() && !isStandard(made) ? "modular.feedback.variant." + made.variant() : "form.feedback." + form;
        // shortcut: resolved in the current language at call time, as FormBlock.name reads it; a server-built name stays in its language.
        String bare = net.minecraft.locale.Language.getInstance().getOrDefault(key).replace("%s", "").trim().replaceAll("\\s+", " ");
        return net.minecraft.network.chat.Component.literal(bare.isEmpty() ? form : bare);
    }

    private static boolean isStandard(GearBuild.Fill made) {
        var gp = GearData.known().parts().get(made.part());
        return gp != null && !gp.variants().isEmpty() && gp.variants().get(0).name().equals(made.variant());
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
            GearBuild.Fill made = part.get(FModular.FILL.get());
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
            GearBuild.Fill made = part.get(FModular.FILL.get());
            if (!shapeAdmits(made.variant(), melt))
                return Optional.empty();
            ItemStack out = new ItemStack(part.getItem(), 1);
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
        String item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(part.getItem()).toString();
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
        return new Impression(form, part, f);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Impression i && i.forming == forming && i.form.equals(form) && ItemStack.isSameItemSameComponents(part, i.part);
    }

    @Override
    public int hashCode() {
        return (form.hashCode() * 31 + ItemStack.hashItemAndComponents(part)) * 31 + (forming ? 1 : 0);
    }
}

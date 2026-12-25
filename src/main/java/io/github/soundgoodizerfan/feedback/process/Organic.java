// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceLocation;

/**
 * What one organic material can become, from {@code data/<namespace>/organic/<id>.json} (the id is the fluid's, or for a solid the name of the
 * material). The file holds only the links of the chain (this alcohol oxidises to that aldehyde); {@link OrganicRules} reads the group tags of
 * the fluid ({@code feedback:group/alcohol} and the rest) to decide which rule applies, and makes the rows.
 *
 * @param item        the solid form when the material is an item (paper for cellulose), absent for a fluid.
 * @param sites       how many hydroxyl, ring or other sites a nitration or an oxidation has to work on: more sites, a stronger nitro product.
 * @param oxidisesTo  the next rung of the oxidation ladder (alcohol to aldehyde to acid; the top rung burns to carbon dioxide and water).
 * @param nitratesTo  what nitric acid in sulfuric acid makes of it (a fluid, or an item when this is a solid).
 * @param epoxidises  the epoxide an alkene makes with oxygen.
 * @param hydratesTo  what an epoxide makes with water.
 * @param at          the characteristic temperature of each chain step by name ({@code oxidise}, {@code nitrate}, {@code hydrogenate}, {@code epoxidise}, {@code hydrate}).
 * @param halogenates a halogenation of it.
 * @param cracks      what heat splits it into.
 * @param ferments    what a culture makes of the solid in water (or a rendering does of fat).
 * @param polymerises the addition polymer an alkene chains into.
 * @param condenses   the condensation polymer a diacid makes with any diol, water off.
 * @param saltItem    the item an acid's salt is when lye hydrolyses its ester (stearic acid: soap).
 */
public record Organic(ResourceLocation id, Optional<ResourceLocation> item, int sites, Optional<ResourceLocation> oxidisesTo,
                      Optional<ResourceLocation> nitratesTo, Optional<ResourceLocation> epoxidises, Optional<ResourceLocation> hydratesTo,
                      Map<String, Float> at, Optional<Halogenation> halogenates, List<Crack> cracks, Optional<Fermentation> ferments, Optional<ResourceLocation> saltItem,
                      Optional<Polymerisation> polymerises, Optional<Condensation> condenses) {

    /** A yeast or a culture turns the solid in water to fluids, in a narrow warm window. */
    public record Fermentation(int waterMb, List<ThermalProcess.Amount> out, float min, float at, float max, float tpu) {
        public static final Codec<Fermentation> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 10000).fieldOf("water_mb").forGetter(Fermentation::waterMb),
                ThermalProcess.Amount.CODEC.listOf().fieldOf("out").forGetter(Fermentation::out),
                Codec.FLOAT.fieldOf("min").forGetter(Fermentation::min),
                Codec.FLOAT.fieldOf("at").forGetter(Fermentation::at),
                Codec.FLOAT.fieldOf("max").forGetter(Fermentation::max),
                Codec.FLOAT.fieldOf("tpu").forGetter(Fermentation::tpu)
        ).apply(i, Fermentation::new));
    }


    /**
     * Monomer chaining into a polymer: {@code inMb} of the monomer (and the {@code with} fluids, a water emulsion) make {@code out} fluids and/or
     * the {@code item}; a catalyst bed and pressure as the file says. A condensation is the same with a second monomer and water in {@code out}.
     */
    public record Polymerisation(int inMb, List<ThermalProcess.Amount> with, List<ThermalProcess.Amount> out, Optional<net.minecraft.world.item.ItemStack> item,
                                 float min, float at, float max, float tpu, float spoil, int pu, Optional<ResourceLocation> catalyst, float heat,
                                 List<ThermalProcess.Amount> over) {
        public static final Codec<Polymerisation> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 10000).fieldOf("in_mb").forGetter(Polymerisation::inMb),
                ThermalProcess.Amount.CODEC.listOf().optionalFieldOf("with", List.of()).forGetter(Polymerisation::with),
                ThermalProcess.Amount.CODEC.listOf().optionalFieldOf("out", List.of()).forGetter(Polymerisation::out),
                net.minecraft.world.item.ItemStack.CODEC.optionalFieldOf("item").forGetter(Polymerisation::item),
                Codec.FLOAT.fieldOf("min").forGetter(Polymerisation::min),
                Codec.FLOAT.fieldOf("at").forGetter(Polymerisation::at),
                Codec.FLOAT.fieldOf("max").forGetter(Polymerisation::max),
                Codec.FLOAT.fieldOf("tpu").forGetter(Polymerisation::tpu),
                Codec.FLOAT.optionalFieldOf("spoil", Float.MAX_VALUE).forGetter(Polymerisation::spoil),
                Codec.intRange(0, 8).optionalFieldOf("pu", 0).forGetter(Polymerisation::pu),
                ResourceLocation.CODEC.optionalFieldOf("catalyst").forGetter(Polymerisation::catalyst),
                Codec.FLOAT.optionalFieldOf("heat", 0f).forGetter(Polymerisation::heat),
                ThermalProcess.Amount.CODEC.listOf().optionalFieldOf("over_tu", List.of()).forGetter(Polymerisation::over)
        ).apply(i, Polymerisation::new));
    }

    /** The same shape, read for a diacid: {@code inMb} of it and of each diol. */
    public record Condensation(Polymerisation step) {
        public static final Codec<Condensation> CODEC = Polymerisation.CODEC.xmap(Condensation::new, Condensation::step);
    }

    /** {@code steps} of the halogen replace {@code steps} hydrogens: the organic gives {@code to}, and the halogen's acid comes off. */
    public record Halogenation(ResourceLocation with, ResourceLocation to, ResourceLocation gives, int steps, float min, float at, float max,
                               float heat, int light, int pu) {
        public static final Codec<Halogenation> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("with").forGetter(Halogenation::with),
                ResourceLocation.CODEC.fieldOf("to").forGetter(Halogenation::to),
                ResourceLocation.CODEC.fieldOf("gives").forGetter(Halogenation::gives),
                Codec.intRange(1, 8).fieldOf("steps").forGetter(Halogenation::steps),
                Codec.FLOAT.fieldOf("min").forGetter(Halogenation::min),
                Codec.FLOAT.fieldOf("at").forGetter(Halogenation::at),
                Codec.FLOAT.fieldOf("max").forGetter(Halogenation::max),
                Codec.FLOAT.optionalFieldOf("heat", 0f).forGetter(Halogenation::heat),
                Codec.intRange(0, 15).optionalFieldOf("light", 0).forGetter(Halogenation::light),
                Codec.intRange(0, 8).optionalFieldOf("pu", 0).forGetter(Halogenation::pu)
        ).apply(i, Halogenation::new));
    }

    /** One way heat splits it: {@code inMb} of the material makes {@code out}. */
    public record Crack(int inMb, List<ThermalProcess.Amount> out, float min, float at, float max, Optional<ResourceLocation> catalyst, float heat,
                        float spoil, boolean fouls) {
        public static final Codec<Crack> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(1, 10000).fieldOf("in_mb").forGetter(Crack::inMb),
                ThermalProcess.Amount.CODEC.listOf().fieldOf("out").forGetter(Crack::out),
                Codec.FLOAT.fieldOf("min").forGetter(Crack::min),
                Codec.FLOAT.fieldOf("at").forGetter(Crack::at),
                Codec.FLOAT.fieldOf("max").forGetter(Crack::max),
                ResourceLocation.CODEC.optionalFieldOf("catalyst").forGetter(Crack::catalyst),
                Codec.FLOAT.optionalFieldOf("heat", 0f).forGetter(Crack::heat),
                Codec.FLOAT.optionalFieldOf("spoil", Float.MAX_VALUE).forGetter(Crack::spoil),
                Codec.BOOL.optionalFieldOf("fouls", false).forGetter(Crack::fouls)
        ).apply(i, Crack::new));
    }

    public static final Codec<Organic> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(Organic::id),
            ResourceLocation.CODEC.optionalFieldOf("item").forGetter(Organic::item),
            Codec.intRange(0, 16).optionalFieldOf("sites", 1).forGetter(Organic::sites),
            ResourceLocation.CODEC.optionalFieldOf("oxidises_to").forGetter(Organic::oxidisesTo),
            ResourceLocation.CODEC.optionalFieldOf("nitrates_to").forGetter(Organic::nitratesTo),
            ResourceLocation.CODEC.optionalFieldOf("epoxidises_to").forGetter(Organic::epoxidises),
            ResourceLocation.CODEC.optionalFieldOf("hydrates_to").forGetter(Organic::hydratesTo),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT).optionalFieldOf("at", Map.of()).forGetter(Organic::at),
            Halogenation.CODEC.optionalFieldOf("halogenates").forGetter(Organic::halogenates),
            Crack.CODEC.listOf().optionalFieldOf("cracks", List.of()).forGetter(Organic::cracks),
            Fermentation.CODEC.optionalFieldOf("ferments").forGetter(Organic::ferments),
            ResourceLocation.CODEC.optionalFieldOf("salt_item").forGetter(Organic::saltItem),
            Polymerisation.CODEC.optionalFieldOf("polymerises").forGetter(Organic::polymerises),
            Condensation.CODEC.optionalFieldOf("condenses").forGetter(Organic::condenses)
    ).apply(i, Organic::new));
}

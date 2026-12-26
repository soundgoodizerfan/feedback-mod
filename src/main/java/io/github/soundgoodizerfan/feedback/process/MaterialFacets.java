// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import com.mojang.serialization.Codec;
import io.github.soundgoodizerfan.feedback.core.unit.Ru;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.modular.attunement.AttunementElement;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The facets this mod's own domains hang on a {@link Material}, each declared once and read with {@code material.get(FACET)}. The core record keeps
 * only what every process reads (hardness, temperature window, forms, density, kind, traits, colour, the thermal, mechanical, molten, separation,
 * electrical and corrosion groups); everything a single domain reads is here. A new figure is one line here and one reader: no constructor,
 * no codec and no accessor to edit. {@link #init} declares them all and, for a mod that is loaded, that mod's own facets.
 */
public final class MaterialFacets {

    private MaterialFacets() {
    }

    private static boolean done;

    /** Declares every facet. Idempotent; the mod constructor calls it before any material is read, and the facet codec calls it again as a guard. */
    public static synchronized void init() {
        if (done)
            return;
        done = true;
        // Facets of a compat mod register only with that mod: a key whose facet is not registered is ignored when a file is read.
        if (net.neoforged.fml.ModList.get() != null && net.neoforged.fml.ModList.get().isLoaded("irons_spellbooks"))
            io.github.soundgoodizerfan.feedback.compat.irons.IronsFacets.register();
    }

    private static MaterialFacet<Optional<Float>> floating(String key, float lo, float hi) {
        return MaterialFacet.register(key, Codec.floatRange(lo, hi).optionalFieldOf(key), Optional.empty());
    }

    private static <T> MaterialFacet<Optional<T>> some(String key, Codec<T> codec) {
        return MaterialFacet.register(key, codec.optionalFieldOf(key), Optional.empty());
    }

    // --- chemistry and hazard ---

    /** How harmful it is swallowed: a log-compressed index of the real oral LD50; 0 harmless. */
    public static final MaterialFacet<Optional<Float>> TOXICITY = floating("toxicity", 0f, Float.MAX_VALUE);
    /** The pH of a working aqueous solution, 0 to 14; absent for a fluid that is not a water solution (a sealed battery tells its electrolyte by that). */
    public static final MaterialFacet<Optional<Float>> PH = floating("ph", 0f, 14f);

    /** How hard {@code m} eats flesh and metal on contact: its pH's distance from neutral, 0 for one with no pH. */
    public static float corrosivity(Material m) {
        return m.get(PH).map(ph -> Math.abs(ph - 7f)).orElse(0f);
    }

    /** The dose rate one ingot's volume of it gives at point blank, in Ru. */
    public static final MaterialFacet<Optional<Ru>> RADIOACTIVITY = some("radioactivity", Units.codec(Ru::new));
    /** How acidic an oxide is, 0 to 1 (silica 1): an acidic oxide melts with a basic one into slag ({@link ChemistryRules}); a metal oxide's basicity is read from its cation. */
    public static final MaterialFacet<Optional<Float>> ACIDITY = floating("acidity", 0f, 1f);
    /** Share of a fuel that is sulfur (0 to 1), from what it is made of: burning it gives sulfur dioxide ({@code core/hazard/Combustion}). Coke and charcoal have it cooked out. */
    public static final MaterialFacet<Optional<Float>> SULFUR_CONTENT = floating("sulfur_content", 0f, 1f);
    /** How strongly it oxidises, 0 to 10, as an anion's `oxidiser` does: it drives the oxidation ladder (blaze powder, like a chlorate). */
    public static final MaterialFacet<Optional<Float>> OXIDISER = floating("oxidiser", 0f, 10f);
    /** How much a share of it speeds a powder's burn, per unit share (sulfur 1): the mixture rules take it as the third part of a powder and {@code weapon/Powder} reads it. */
    public static final MaterialFacet<Optional<Float>> BURN_PROMOTER = floating("burn_promoter", 0f, 10f);
    /** On a powder material: the stock mix its chamber figures belong to ({@link PowderReference}). */
    public static final MaterialFacet<Optional<PowderReference>> POWDER = some("powder", PowderReference.CODEC);
    /** The molten fluid it forms with a soda and a lime (silica: molten glass): {@link ChemistryRules}'s glass rule. */
    public static final MaterialFacet<Optional<ResourceLocation>> GLASS_FORMER = some("glass_former", ResourceLocation.CODEC);
    /** What a piece of it does when added to a process: quench, draft, purify. */
    public static final MaterialFacet<Optional<Material.Additive>> ADDITIVE = some("additive", Material.Additive.CODEC);
    /** What a bed of it does as a catalyst. */
    public static final MaterialFacet<Optional<Material.Catalyst>> CATALYST = some("catalyst", Material.Catalyst.CODEC);
    /** What it does as a plant on the brewing stand's map. */
    public static final MaterialFacet<Optional<Material.Potion>> POTION = some("potion", Material.Potion.CODEC);
    /** How it meets neutrons in a reactor core. */
    public static final MaterialFacet<Optional<Material.Neutron>> NEUTRON = some("neutron", Material.Neutron.CODEC);

    // --- light, optics and signals ---

    /** Block light a lit lamp panel of this phosphor gives at full. */
    public static final MaterialFacet<Optional<Integer>> LUMINANCE = some("luminance", Codec.intRange(0, 15));
    /** Whether it glows under an electric current. */
    public static final MaterialFacet<Boolean> PHOSPHOR = MaterialFacet.register("phosphor", Codec.BOOL.optionalFieldOf("phosphor", false), false);
    /** How much light a metre of a fibre drawn from it loses, dB per metre. */
    public static final MaterialFacet<Optional<Float>> ATTENUATION = floating("attenuation", 0f, Float.MAX_VALUE);
    /** How strongly it bends light, 1 to about 2.5; absent for an opaque material. */
    public static final MaterialFacet<Optional<Float>> REFRACTIVE_INDEX = floating("refractive_index", 1f, 10f);

    // --- making and working ---

    /** Coarse quality, 1 to 5, of a screw, bolt or rivet made of it. */
    public static final MaterialFacet<Optional<Integer>> FASTENER = some("fastener", Codec.intRange(1, 5));
    /** The temperature (Tu) at which a shape-memory metal returns to its set shape. */
    public static final MaterialFacet<Optional<Float>> TRANSITION = floating("transition", -273f, Float.MAX_VALUE);
    /** The metal body a converted vanilla tool or armour of this crystal is set in. */
    public static final MaterialFacet<Optional<ResourceLocation>> SET_IN = some("set_in", ResourceLocation.CODEC);
    /** How much of the crust it is, in parts per million; sets a vein's default weight. */
    public static final MaterialFacet<Optional<Float>> ABUNDANCE = floating("abundance", 0f, 1_000_000f);
    /** The metals this material is an ore of, each with how many ingots one piece yields. */
    public static final MaterialFacet<Map<ResourceLocation, Float>> BEARS = MaterialFacet.register("bears",
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.FLOAT).optionalFieldOf("bears", Map.of()), Map.of());
    /** The ion-grid anion this mineral is the salt of with its {@code bears} metal (a sulfide ore: {@code feedback:sulfide}); {@link ChemistryRules#oreRoasting} reads it. */
    public static final MaterialFacet<Optional<ResourceLocation>> ANION = some("anion", ResourceLocation.CODEC);
    /** How much carbon an iron-like metal takes into solution, 0 to 1: a carbon coat grown on it (diamond by CVD) dissolves into it ({@link io.github.soundgoodizerfan.feedback.modular.item.ModularStacks#fired}). An alloy states none and reads its composition's share. */
    public static final MaterialFacet<Optional<Float>> CARBON_SOLUBILITY = floating("carbon_solubility", 0f, 1f);
    /** An alloy's constituent materials and their shares. */
    public static final MaterialFacet<Map<ResourceLocation, Float>> COMPOSITION = MaterialFacet.register("composition",
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.FLOAT).optionalFieldOf("composition", Map.of()), Map.of());
    /** Current a conductor of it carries before it melts, as a fraction of copper's. */
    public static final MaterialFacet<Optional<Float>> AMPACITY = some("ampacity", Codec.FLOAT);
    /** What burning it does, in a fire and in a chamber. */
    public static final MaterialFacet<Optional<Material.Combustion>> COMBUSTION = some("combustion", Material.Combustion.CODEC);
    /** What it is as food. */
    public static final MaterialFacet<Optional<Material.Food>> FOOD = some("food", Material.Food.CODEC);
    /** Foreign items that are this material in a form, by form name. */
    public static final MaterialFacet<Map<String, List<String>>> ACCEPTS = MaterialFacet.register("accepts",
            Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("accepts", Map.of()), Map.of());
    /** The name it goes by in the common tags, when not the end of its id. */
    public static final MaterialFacet<Optional<String>> TAG = some("tag", Codec.STRING);
    /** Whether a part of it takes dye; absent, whether it is cloth. */
    public static final MaterialFacet<Optional<Boolean>> DYEABLE = some("dyeable", Codec.BOOL);
    /** What a part of it does to a blow, by perk and level. */
    public static final MaterialFacet<Map<Material.Perk, Integer>> PERKS = MaterialFacet.register("perks",
            Codec.unboundedMap(Material.Perk.CODEC, Codec.intRange(1, 5)).optionalFieldOf("perks", Map.of()), Map.of());

    // --- attunement, magic and experience ---

    /** Where and how it takes an attunement; absent, every material can be attuned by the default figures. */
    public static final MaterialFacet<Optional<Material.Attuning>> ATTUNING = some("attuning", Material.Attuning.CODEC);
    /** Where it leans on each element's pair, -100 to 100. */
    public static final MaterialFacet<Map<AttunementElement, Integer>> ATTUNING_ELEMENTS = MaterialFacet.register("attuning_elements",
            Codec.unboundedMap(AttunementElement.CODEC, Codec.intRange(-100, 100)).optionalFieldOf("attuning_elements", Map.of()), Map.of());
    /** The elements it takes no part in. */
    public static final MaterialFacet<List<AttunementElement>> NULL_ELEMENTS = MaterialFacet.register("null_elements",
            AttunementElement.CODEC.listOf().optionalFieldOf("null_elements", List.of()), List.of());
    /** How much mana a magic part of it holds. */
    public static final MaterialFacet<Optional<Float>> MANA_CAPACITY = floating("mana_capacity", 0f, 100f);
    /** How fast it passes mana. */
    public static final MaterialFacet<Optional<Float>> MANA_FLOW = floating("mana_flow", 0f, 100f);
    /** How ordered and binding its structure is, 0 to 1. */
    public static final MaterialFacet<Optional<Float>> STRUCTURAL_ORDER = floating("structural_order", 0f, 1f);
    /** How much of a soul persists in it, 0 to 1. */
    public static final MaterialFacet<Optional<Float>> SOUL = floating("soul", 0f, 1f);
    /** Whether it holds experience like a crystal even when it is not one. */
    public static final MaterialFacet<Boolean> STORES_XP = MaterialFacet.register("stores_xp", Codec.BOOL.optionalFieldOf("stores_xp", false), false);

    // --- relics ---

    /** The shaped part this is, when the file is a relic. */
    public static final MaterialFacet<Optional<Material.Relic>> RELIC = some("relic", Material.Relic.CODEC);
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.process.ThermalProcess.Amount;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The functional-group rules: rows made from the group tags ({@code feedback:group/alcohol} and the rest, fluid and item) and the links of the
 * {@link OrganicTable}. Oxidation ladder (an oxidiser's strength shifts the window down), hydrogenation (the ladder run backwards),
 * esterification (any acid with any alcohol), nitration, halogenation, cracking, epoxidation and hydration. Nothing here names a product; the
 * organic files do, and a group tag decides which rule a material is open to.
 */
public final class OrganicRules {

    /** Temperature an oxidiser's strength takes off an oxidation's window, per point. */
    public static final float OXIDISER_SHIFT = 15f;
    /** Share of a feed that a step turns into its product (the rest is lost to side reactions). */
    private static final int YIELD_PERCENT = 80;
    private static final int UNIT_MB = 100;
    private static final ResourceLocation WATER = ResourceLocation.withDefaultNamespace("water");
    private static final ResourceLocation CARBON_DIOXIDE = id("carbon_dioxide");

    private OrganicRules() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("feedback", path);
    }

    private static Amount fluid(String path, int mb) {
        return new Amount(id(path), mb);
    }

    private static boolean inFluidGroup(ResourceLocation fluid, String group) {
        return BuiltInRegistries.FLUID.get(fluid).builtInRegistryHolder().is(TagKey.create(Registries.FLUID, id("group/" + group)));
    }

    private static boolean inItemGroup(Item item, String group) {
        return item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, id("group/" + group)));
    }

    private static List<ResourceLocation> members(String group) {
        List<ResourceLocation> out = new ArrayList<>();
        BuiltInRegistries.FLUID.getTagOrEmpty(TagKey.create(Registries.FLUID, id("group/" + group))).forEach(h -> {
            // The tag holds both the source and its flowing form; a row is for the source.
            ResourceLocation key = BuiltInRegistries.FLUID.getKey(h.value());
            if (!key.getPath().endsWith("_flowing") && !out.contains(key))
                out.add(key);
        });
        return out;
    }

    private static float at(Organic o, String step, float fallback) {
        return o.at().getOrDefault(step, fallback);
    }

    private static ThermalProcess process(List<Ingredient> inputs, float min, float opt, float max, float tpu, float maxRate, float spoil, ItemStack result,
                                          ThermalProcess.Reaction reaction) {
        return new ThermalProcess(inputs, new Tu(min), new Tu(opt), new Tu(max), tpu, new TuRate(maxRate), result, new Tu(spoil), ItemStack.EMPTY,
                net.neoforged.neoforge.fluids.FluidStack.EMPTY, false, Optional.of(reaction), false, Optional.empty(), ThermalProcess.Special.NONE);
    }

    private static ThermalProcess.Reaction reaction(List<Amount> in, List<Amount> out, Optional<Pu> minPu, Optional<Pu> optPu, Optional<TagKey<Item>> catalyst,
                                                    List<Amount> overTu, float heat, Optional<Amount> medium, int light) {
        return new ThermalProcess.Reaction(in, out, minPu, optPu, catalyst, catalyst.isPresent() ? 0.2f : 0f, overTu, Optional.of(heat), List.of(), 0f, medium, light);
    }

    private static Optional<TagKey<Item>> catalyst(Optional<ResourceLocation> tag) {
        return tag.map(t -> TagKey.create(Registries.ITEM, t));
    }

    /** An oxidiser: its strength, what it costs a batch, and the catalyst it needs. */
    private record Oxidiser(float strength, List<Amount> fluids, List<Ingredient> items, Optional<TagKey<Item>> catalyst, List<Amount> spent) {}

    /**
     * Every material with an {@code oxidiser} figure ({@link MaterialFacets#OXIDISER}, in its file) is one. A gas (boiling under 0 Tu) is thin and
     * needs a catalyst bed to oxidise anything; a liquid acid does not, and is spent into water; a solid is one piece of feed.
     */
    private static List<Oxidiser> oxidisers(Map<ResourceLocation, Material> materials) {
        List<Oxidiser> out = new ArrayList<>();
        materials.forEach((mid, m) -> {
            Optional<Float> strength = m.get(MaterialFacets.OXIDISER);
            if (strength.isEmpty() || strength.get() <= 0f)
                return;
            if (m.kind().filter(k -> k == Material.Kind.FLUID).isPresent()) {
                boolean gas = m.thermal().boilingPoint().map(b -> b.value() < 0f).orElse(false);
                out.add(gas ? new Oxidiser(strength.get(), List.of(new Amount(mid, 150)), List.of(),
                        Optional.of(TagKey.create(Registries.ITEM, id("oxidation_catalysts"))), List.of())
                        : new Oxidiser(strength.get(), List.of(new Amount(mid, 60)), List.of(), Optional.empty(), List.of(fluid("water", 30))));
            } else if (!m.items(mid).isEmpty()) {
                out.add(new Oxidiser(strength.get(), List.of(), List.of(ChemistryRules.of(mid, List.of())), Optional.empty(), List.of()));
            }
        });
        return out;
    }

    public static void rows(IonTable ions, List<ThermalProcess> out) {
        OrganicTable table = OrganicTable.get();
        if (table.all().isEmpty())
            return;
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        List<Oxidiser> oxidisers = oxidisers(materials);
        for (Organic o : table.all()) {
            oxidation(table, o, oxidisers, out);
            hydrogenation(table, o, out);
            nitration(o, out);
            halogenation(o, out);
            cracking(o, out);
            epoxidation(o, out);
            hydration(o, out);
            fermentation(o, out);
            polymerisation(o, out);
        }
        condensation(table, out);
        esterification(out);
        hydrolysis(table, out);
    }

    /** Alcohol, aldehyde and aromatic methyl groups climb the ladder: each oxidiser that fits, one row; over-oxidation is the next rung. */
    private static void oxidation(OrganicTable table, Organic o, List<Oxidiser> oxidisers, List<ThermalProcess> out) {
        if (o.oxidisesTo().isEmpty() || !(inFluidGroup(o.id(), "alcohol") || inFluidGroup(o.id(), "aldehyde") || inFluidGroup(o.id(), "aromatic")
                || inFluidGroup(o.id(), "acid")))
            return;
        ResourceLocation to = o.oxidisesTo().get();
        boolean top = table.find(to).map(n -> n.oxidisesTo().isEmpty()).orElse(true);
        for (Oxidiser ox : oxidisers) {
            float opt = at(o, "oxidise", 200f) - OXIDISER_SHIFT * ox.strength();
            List<Amount> in = new ArrayList<>(List.of(new Amount(o.id(), UNIT_MB)));
            in.addAll(ox.fluids());
            List<Amount> made = new ArrayList<>(to.equals(CARBON_DIOXIDE) ? List.of(new Amount(CARBON_DIOXIDE, YIELD_PERCENT), fluid("water", 40))
                    : List.of(new Amount(to, YIELD_PERCENT)));
            made.addAll(ox.spent());
            List<Amount> over = to.equals(CARBON_DIOXIDE) ? List.of()
                    : table.find(to).flatMap(Organic::oxidisesTo).map(next -> next.equals(CARBON_DIOXIDE)
                            ? List.of(new Amount(CARBON_DIOXIDE, YIELD_PERCENT), fluid("water", 40)) : List.of(new Amount(next, YIELD_PERCENT)))
                    .orElse(List.of(new Amount(CARBON_DIOXIDE, YIELD_PERCENT), fluid("water", 40)));
            out.add(process(ox.items(), opt - 30, opt, opt + 30, 250, 6, opt + 190, ItemStack.EMPTY,
                    reaction(in, made, Optional.empty(), Optional.empty(), ox.catalyst(), over, 10, Optional.empty(), 0)));
        }
    }

    /** The ladder backwards: an aldehyde or an acid takes hydrogen at pressure and goes down a rung. */
    private static void hydrogenation(OrganicTable table, Organic o, List<ThermalProcess> out) {
        if (o.oxidisesTo().isEmpty())
            return;
        table.find(o.oxidisesTo().get()).ifPresent(upper -> {
            if (!(inFluidGroup(upper.id(), "aldehyde") || inFluidGroup(upper.id(), "acid")))
                return;
            float at = at(upper, "hydrogenate", 170f);
            out.add(process(List.of(), at - 30, at, at + 40, 200, 6, at + 200, ItemStack.EMPTY,
                    reaction(List.of(new Amount(upper.id(), UNIT_MB), fluid("hydrogen", UNIT_MB)),
                            List.of(new Amount(o.id(), YIELD_PERCENT)), Optional.of(new Pu(1)), Optional.of(new Pu(2)), Optional.empty(), List.of(), 4, Optional.empty(), 0)));
        });
    }

    /** Nitric acid in a sulfuric acid medium nitrates an alcohol or an aromatic, a solid cellulose too; more sites, more nitro product. */
    private static void nitration(Organic o, List<ThermalProcess> out) {
        if (o.nitratesTo().isEmpty())
            return;
        float at = at(o, "nitrate", 20f);
        Optional<Amount> medium = Optional.of(fluid("sulfuric_acid", 50));
        List<Amount> water = List.of(fluid("water", 20 * o.sites()));
        if (o.item().isPresent()) {
            Item item = BuiltInRegistries.ITEM.get(o.item().get());
            Item product = BuiltInRegistries.ITEM.get(o.nitratesTo().get());
            if (!inItemGroup(item, "alcohol") || !inItemGroup(product, "nitro"))
                return;
            out.add(process(List.of(Ingredient.of(item)), at - 10, at, at + 20, 100, Float.MAX_VALUE, Float.MAX_VALUE, new ItemStack(product),
                    reaction(List.of(fluid("nitric_acid", UNIT_MB)), water, Optional.empty(), Optional.empty(), Optional.empty(), List.of(), 0, medium, 0)));
            return;
        }
        if (!(inFluidGroup(o.id(), "alcohol") || inFluidGroup(o.id(), "aromatic")) || !inFluidGroup(o.nitratesTo().get(), "nitro"))
            return;
        List<Amount> made = new ArrayList<>(List.of(new Amount(o.nitratesTo().get(), 29 + 17 * o.sites())));
        made.addAll(water);
        out.add(process(List.of(), at - 10, at, at + 20, 300, Float.MAX_VALUE, at + 30, ItemStack.EMPTY,
                reaction(List.of(new Amount(o.id(), UNIT_MB), fluid("nitric_acid", UNIT_MB)), made, Optional.empty(), Optional.empty(), Optional.empty(), List.of(), 0, medium, 0)));
    }

    /** A halogen replaces hydrogens on an alkane, an alkene (ethylene to vinyl chloride) or a halide; the halogen's acid comes off. */
    private static void halogenation(Organic o, List<ThermalProcess> out) {
        if (o.halogenates().isEmpty() || !(inFluidGroup(o.id(), "alkane") || inFluidGroup(o.id(), "alkene") || inFluidGroup(o.id(), "halide")))
            return;
        Organic.Halogenation h = o.halogenates().get();
        int mb = UNIT_MB * h.steps();
        out.add(process(List.of(), h.min(), h.at(), h.max(), 150, Float.MAX_VALUE, Float.MAX_VALUE, ItemStack.EMPTY,
                reaction(List.of(new Amount(o.id(), UNIT_MB), new Amount(h.with(), mb)), List.of(new Amount(h.to(), UNIT_MB), new Amount(h.gives(), mb)),
                        h.pu() > 0 ? Optional.of(new Pu(h.pu())) : Optional.empty(), h.pu() > 0 ? Optional.of(new Pu(h.pu() + 1)) : Optional.empty(),
                        Optional.empty(), List.of(), h.heat(), Optional.empty(), h.light())));
    }

    /** Heat splits an alkane or a halide; a catalyst bed fouls on the heavy feed. */
    private static void cracking(Organic o, List<ThermalProcess> out) {
        if (o.cracks().isEmpty() || !(inFluidGroup(o.id(), "alkane") || inFluidGroup(o.id(), "halide")))
            return;
        for (Organic.Crack c : o.cracks()) {
            List<Amount> in = List.of(new Amount(o.id(), c.inMb()));
            out.add(process(List.of(), c.min(), c.at(), c.max(), 300, 8, c.spoil(), ItemStack.EMPTY,
                    reaction(in, c.out(), Optional.empty(), Optional.empty(), catalyst(c.catalyst()), c.fouls() ? in : List.of(), c.heat(), Optional.empty(), 0)));
        }
    }

    /** An alkene and oxygen over a silver-type catalyst make an epoxide. */
    private static void epoxidation(Organic o, List<ThermalProcess> out) {
        if (o.epoxidises().isEmpty() || !inFluidGroup(o.id(), "alkene"))
            return;
        float at = at(o, "epoxidise", 250f);
        out.add(process(List.of(), at - 30, at, at + 30, 200, 6, at + 200, ItemStack.EMPTY,
                reaction(List.of(new Amount(o.id(), UNIT_MB), fluid("oxygen", 50)), List.of(new Amount(o.epoxidises().get(), YIELD_PERCENT)), Optional.empty(), Optional.empty(),
                        Optional.of(TagKey.create(Registries.ITEM, id("epoxidation_catalysts"))), List.of(), 10, Optional.empty(), 0)));
    }

    /** A fermentable solid (the item tag {@code feedback:group/fermentable}) in water, in the culture's narrow warm window, makes its fluids. */
    private static void fermentation(Organic o, List<ThermalProcess> out) {
        if (o.ferments().isEmpty() || o.item().isEmpty() || !(inItemGroup(BuiltInRegistries.ITEM.get(o.item().get()), "fermentable") || inItemGroup(BuiltInRegistries.ITEM.get(o.item().get()), "renderable")))
            return;
        Organic.Fermentation f = o.ferments().get();
        out.add(process(List.of(Ingredient.of(BuiltInRegistries.ITEM.get(o.item().get()))), f.min(), f.at(), f.max(), f.tpu(), Float.MAX_VALUE, Float.MAX_VALUE, ItemStack.EMPTY, // by-item-ok: sugar and wheat are vanilla items named by the organic file, not material forms
                reaction(List.of(new Amount(WATER, f.waterMb())), f.out(), Optional.empty(), Optional.empty(), Optional.empty(), List.of(), 0, Optional.empty(), 0)));
    }

    /** An alkene chains into its addition polymer: the monomer (and a water emulsion, for PTFE), pressure and a catalyst bed as the file says. */
    private static void polymerisation(Organic o, List<ThermalProcess> out) {
        if (o.polymerises().isEmpty() || !inFluidGroup(o.id(), "alkene"))
            return;
        Organic.Polymerisation p = o.polymerises().get();
        List<Amount> in = new ArrayList<>(List.of(new Amount(o.id(), p.inMb())));
        in.addAll(p.with());
        out.add(chain(in, p));
    }

    /** A diacid with any diol, water off: the condensation polymer the diacid's file names (terephthalic acid: polyester). */
    private static void condensation(OrganicTable table, List<ThermalProcess> out) {
        for (ResourceLocation diacid : members("diacid")) {
            Optional<Organic.Condensation> c = table.find(diacid).flatMap(Organic::condenses);
            if (c.isEmpty())
                continue;
            for (ResourceLocation diol : members("diol")) {
                Organic.Polymerisation p = c.get().step();
                List<Amount> in = new ArrayList<>(List.of(new Amount(diacid, p.inMb()), new Amount(diol, p.inMb())));
                in.addAll(p.with());
                out.add(chain(in, p));
            }
        }
    }

    private static ThermalProcess chain(List<Amount> in, Organic.Polymerisation p) {
        ItemStack result = p.item().orElse(ItemStack.EMPTY);
        return process(List.of(), p.min(), p.at(), p.max(), p.tpu(), 6, p.spoil(), result,
                reaction(in, p.out(), p.pu() > 0 ? Optional.of(new Pu(p.pu())) : Optional.empty(), p.pu() > 0 ? Optional.of(new Pu(p.pu() * 2)) : Optional.empty(),
                        catalyst(p.catalyst()), p.over(), p.heat(), Optional.empty(), 0));
    }

    /** An epoxide opens with water. */
    private static void hydration(Organic o, List<ThermalProcess> out) {
        if (o.hydratesTo().isEmpty() || !inFluidGroup(o.id(), "epoxide"))
            return;
        float at = at(o, "hydrate", 140f);
        out.add(process(List.of(), at - 40, at, at + 40, 150, 6, at + 160, ItemStack.EMPTY,
                reaction(List.of(new Amount(o.id(), UNIT_MB), new Amount(WATER, UNIT_MB)), List.of(new Amount(o.hydratesTo().get(), UNIT_MB)), Optional.empty(), Optional.empty(),
                        Optional.empty(), List.of(), 6, Optional.empty(), 0)));
    }

    /** Any acid with any alcohol, water off; a sulfuric acid medium is the catalyst. The ester is named from both. */
    private static void esterification(List<ThermalProcess> out) {
        for (ResourceLocation acid : members("acid"))
            for (ResourceLocation alcohol : members("alcohol"))
                out.add(process(List.of(), 60, 80, 120, 120, Float.MAX_VALUE, 300, ItemStack.EMPTY,
                        reaction(List.of(new Amount(acid, UNIT_MB), new Amount(alcohol, UNIT_MB)), List.of(Amount.ester(YIELD_PERCENT, acid, alcohol), fluid("water", 20)),
                                Optional.empty(), Optional.empty(), Optional.empty(), List.of(), 2, Optional.of(fluid("sulfuric_acid", 50)), 0)));
    }

    /** Esterification backwards: an ester with lye gives its alcohol back and the acid's salt (soap, for the fatty acid), water-free; the ester is the pair it was made of. */
    private static void hydrolysis(OrganicTable table, List<ThermalProcess> out) {
        for (ResourceLocation acid : members("acid")) {
            ItemStack salt = table.find(acid).flatMap(Organic::saltItem).flatMap(BuiltInRegistries.ITEM::getOptional).map(ItemStack::new).orElse(ItemStack.EMPTY);
            for (ResourceLocation alcohol : members("alcohol"))
                out.add(process(List.of(), 60, 80, 110, 120, Float.MAX_VALUE, 300, salt,
                        reaction(List.of(Amount.ester(UNIT_MB, acid, alcohol), fluid("lye", 50)), List.of(new Amount(alcohol, YIELD_PERCENT)),
                                Optional.empty(), Optional.empty(), Optional.empty(), List.of(), 2, Optional.empty(), 0)));
        }
    }
}

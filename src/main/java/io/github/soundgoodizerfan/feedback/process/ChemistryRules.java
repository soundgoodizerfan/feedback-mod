// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The chemistry rule families that act on items, made into reaction rows the way {@code ThermalProcessTable.bearerMelts} makes melts: from the ion
 * files and the material files, never one row per reagent. The reactor runs them like any authored reaction row; the ion grid
 * ({@link IonGrid}) handles what fluids do to each other. Four rules:
 * <ul>
 * <li><b>Dissolving</b>: a salt's dust in water gives its pair's solution ({@link #DISSOLVE_MB} of it per dust).
 * <li><b>Leaching</b>: an ore that bears a metal, in a strong acid, gives the metal's salt in solution (the amount is the ore ladder's leach
 * recovery) if that salt stays dissolved and the metal is not a noble one; a pair the metal has no rule for is not made.
 * <li><b>Decomposing</b>: a salt's dust heated past its anion's {@code decomposes_at}, moved by how stable the cation's oxide is, gives the oxide
 * and the anion's gases.
 * <li><b>Redox</b>: an oxide with a reducer whose own oxide line is lower at the temperature gives the metal; the crossing of the lines is the
 * temperature the row opens at (carbon wins over zinc oxide near a thousand degrees and over alumina never in a furnace).
 * </ul>
 * Authored reaction rows that already take an ore are kept and the rule leaves that ore alone (they are the exceptions).
 */
public final class ChemistryRules {

    /** mB of solution a dust makes in water. */
    public static final int DISSOLVE_MB = IonGrid.DUST_MB;
    /** A metal below this in the series needs more than an acid. */
    public static final float NOBLE = -1f;
    /** The least acid strength of an acid that leaches an ore. */
    public static final float STRONG_ACID = 8f;
    public static final int ACID_MB = 150;
    public static final int REDUCER_MB = 300;
    /** Hottest a furnace-side reaction row opens at. */
    public static final float REDOX_CEILING = 2200f;

    /** The reagents the rules take from the world rather than from a file: water the solvent, air's oxygen, the hydrogen a cathode gives, the slag an acid and base melt into. */
    private static final ResourceLocation WATER = ResourceLocation.withDefaultNamespace("water");
    private static final ResourceLocation OXYGEN = ResourceLocation.fromNamespaceAndPath("feedback", "oxygen");
    private static final ResourceLocation HYDROGEN = ResourceLocation.fromNamespaceAndPath("feedback", "hydrogen");
    private static final ResourceLocation SLAG = ResourceLocation.fromNamespaceAndPath("feedback", "molten_slag");
    /** The potential (volts) water itself splits at: the anode's share of every electrolysis in water. */
    public static final float WATER_SPLITS = 1.23f;
    /** Cell gaps (volts) up to which a low and a middle band drives the electrolysis; above, a high one. */
    public static final float LV_GAP = 1.5f, MV_GAP = 4f;

    private ChemistryRules() {}

    public static List<ThermalProcess> rows(List<ThermalProcess> authored) {
        IonTable table = IonTable.get();
        if (table.cations().isEmpty())
            return List.of();
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        List<ThermalProcess> out = new ArrayList<>();
        dissolving(table, materials, out);
        leaching(table, materials, authored, out);
        decomposing(table, materials, out);
        redox(table, materials, out);
        displacing(table, materials, out);
        solutionRedox(table, materials, out);
        OrganicRules.rows(table, out);
        roasting(table, materials, out);
        oreRoasting(table, materials, authored, out);
        glassColour(table, materials, out);
        slagging(table, materials, out);
        sodaLimeGlass(table, materials, out);
        pigments(table, materials, out);
        return out;
    }

    private static Ingredient dust(ResourceLocation material) {
        return new MaterialIngredient(Optional.of("dust"), Optional.empty(), Optional.empty(), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                Optional.of(material), List.of()).toVanilla();
    }

    static Ingredient of(ResourceLocation material, List<String> forms) {
        return new MaterialIngredient(Optional.empty(), Optional.empty(), Optional.empty(), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                Optional.of(material), forms).toVanilla();
    }

    private static ThermalProcess row(List<Ingredient> inputs, float min, float optimal, float max, float tpu, ItemStack result,
                                      ThermalProcess.Reaction reaction) {
        return new ThermalProcess(inputs, new Tu(min), new Tu(optimal), new Tu(max), tpu, new TuRate(Float.MAX_VALUE), result, new Tu(Float.MAX_VALUE),
                ItemStack.EMPTY, net.neoforged.neoforge.fluids.FluidStack.EMPTY, false, Optional.of(reaction), false, Optional.empty(), ThermalProcess.Special.NONE);
    }

    private static ThermalProcess rowSpoiling(List<Ingredient> inputs, float min, float optimal, float max, float tpu, float spoil, ItemStack result,
                                              ThermalProcess.Reaction reaction) {
        return new ThermalProcess(inputs, new Tu(min), new Tu(optimal), new Tu(max), tpu, new TuRate(Float.MAX_VALUE), result, new Tu(spoil),
                ItemStack.EMPTY, net.neoforged.neoforge.fluids.FluidStack.EMPTY, false, Optional.of(reaction), false, Optional.empty(), ThermalProcess.Special.NONE);
    }

    private static ThermalProcess.Reaction reaction(List<ThermalProcess.Amount> in, List<ThermalProcess.Amount> out, float heat) {
        return new ThermalProcess.Reaction(in, out, Optional.empty(), Optional.empty(), Optional.empty(), 0f, List.of(), Optional.of(heat), List.of(), 0f);
    }

    /** What a pair is as an output: its stock fluid if the world has one, else a saturated solution of its ions. */
    private static ThermalProcess.Amount made(IonTable table, IonTable.Pair pair, int mb) {
        var stock = table.fluidOf(pair.cation(), pair.anion());
        if (stock.isPresent())
            return new ThermalProcess.Amount(stock.get(), mb);
        return ThermalProcess.Amount.solution(mb, IonLedger.EMPTY.with(pair.cation().id(), IonMixing.PER_MB).with(pair.anion().id(), IonMixing.PER_MB));
    }

    private static boolean has(ResourceLocation item) {
        return BuiltInRegistries.ITEM.containsKey(item);
    }

    private static void dissolving(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        for (IonTable.Pair p : table.pairs()) {
            if (IonGrid.isHydrogen(p.cation()) || !IonGrid.dissolves(p.cation(), p.anion()) || !materials.containsKey(p.salt()))
                continue;
            out.add(row(List.of(of(p.salt(), List.of())), 20, 60, 100, 100, ItemStack.EMPTY,
                    reaction(List.of(new ThermalProcess.Amount(WATER, DISSOLVE_MB)), List.of(made(table, p, DISSOLVE_MB)), 0f)));
        }
    }

    private static void leaching(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> authored, List<ThermalProcess> out) {
        var hydrogen = table.cations().stream().filter(IonGrid::isHydrogen).findFirst();
        if (hydrogen.isEmpty())
            return;
        materials.forEach((id, material) -> {
            var best = material.get(MaterialFacets.BEARS).entrySet().stream().max(Map.Entry.comparingByValue());
            if (best.isEmpty() || material.traits().contains(Material.Trait.REFRACTORY))
                return;
            var metal = table.cations().stream().filter(c -> c.material().filter(best.get().getKey()::equals).isPresent()).findFirst();
            if (metal.isEmpty() || IonSeries.reactivity(metal.get(), materials) < NOBLE)
                return;
            var items = material.items(id);
            for (String form : List.of("concentrate", "calcine", "tailings")) {
                Item item = items.get(form);
                // a sulfide roasts before it leaches ({@link #oreRoasting}); its concentrate is not leached as it is
                if (item == null || covered(authored, new ItemStack(item)) || form.equals("concentrate") && material.get(MaterialFacets.ANION).isPresent())
                    continue;
                float recovery = form.equals("tailings") ? OreLadder.TAILINGS_LEACH : OreLadder.LEACH;
                int mb = Math.round(FormType.DEFAULT_MB * OreLadder.ORE_CONTENT * best.get().getValue() * recovery);
                for (Ion acid : table.anions()) {
                    if (acid.anion().get().acidStrength() < STRONG_ACID || table.fluidOf(hydrogen.get(), acid).isEmpty())
                        continue;
                    IonTable.Pair pair = new IonTable.Pair(metal.get(), acid);
                    if (!IonGrid.dissolves(pair.cation(), pair.anion()))
                        continue;
                    out.add(row(List.of(of(id, List.of(form))), 60, 90, 125, 300,
                            form.equals("tailings") ? ItemStack.EMPTY : new ItemStack(io.github.soundgoodizerfan.feedback.registry.FItems.SILICATE_SLAG.get()),
                            reaction(List.of(new ThermalProcess.Amount(table.fluidOf(hydrogen.get(), acid).get(), ACID_MB)), List.of(made(table, pair, mb)), 4f)));
                }
            }
        });
    }

    private static boolean covered(List<ThermalProcess> authored, ItemStack stack) {
        for (ThermalProcess row : authored)
            if (row.reaction().isPresent() && !row.inputs().isEmpty() && row.inputs().get(0).test(stack))
                return true;
        return false;
    }

    private static void decomposing(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        for (IonTable.Pair p : table.pairs()) {
            var anion = p.anion().anion().get();
            Optional<ResourceLocation> oxide = SaltMaterials.oxideId(p.cation());
            if (IonGrid.isHydrogen(p.cation()) || anion.decomposesAt().isEmpty() || oxide.isEmpty() || !materials.containsKey(p.salt()) || !materials.containsKey(oxide.get()))
                continue;
            Item item = FormItems.itemId(oxide.get(), "dust") == null ? null : BuiltInRegistries.ITEM.getOptional(FormItems.itemId(oxide.get(), "dust")).orElse(null);
            if (item == null)
                continue;
            float shift = (-p.cation().cation().get().oxide().at(0f) - 400f) * 0.5f;
            float at = Math.max(60f, anion.decomposesAt().get().value() + shift);
            List<ThermalProcess.Amount> gases = new ArrayList<>();
            for (Ion.Gas gas : anion.decomposesTo())
                gases.add(new ThermalProcess.Amount(gas.fluid(), Math.max(1, gas.mb() * IonGrid.DUST_MB / 100)));
            out.add(row(List.of(of(p.salt(), List.of())), at, at + 40f, Float.MAX_VALUE, 200, new ItemStack(item), reaction(List.of(), gases, 0f)));
        }
    }

    private static void redox(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        List<Ion> reducers = new ArrayList<>();
        for (Ion e : table.elements())
            if (e.reducer().isPresent())
                reducers.add(e);
        for (Ion metal : table.cations()) {
            Optional<ResourceLocation> oxideId = SaltMaterials.oxideId(metal);
            if (oxideId.isEmpty() || metal.material().isEmpty() || !materials.containsKey(metal.material().get()) || !materials.containsKey(oxideId.get()))
                continue;
            Item ingot = materials.get(metal.material().get()).items(metal.material().get()).get("ingot");
            var oxideItem = BuiltInRegistries.ITEM.getOptional(FormItems.itemId(oxideId.get(), "dust"));
            if (ingot == null || oxideItem.isEmpty())
                continue;
            for (Ion reducer : reducers) {
                if (reducer.id().equals(metal.id()))
                    continue;
                Ion.Oxide mine = reducer.cation().get().oxide();
                Ion.Oxide theirs = metal.cation().get().oxide();
                // The reducer wins where its oxide line is below the metal's: d(T) = dg + ds*T < 0.
                float dg = mine.stability() - theirs.stability();
                float ds = mine.slope() - theirs.slope();
                float from;
                float to = Float.MAX_VALUE;
                if (ds < 0f)
                    from = Math.max(0f, -dg / ds);
                else if (dg < 0f) {
                    from = 0f;
                    to = ds > 0f ? -dg / ds : Float.MAX_VALUE;
                } else
                    continue;
                from = Math.max(from, 150f);
                if (from > REDOX_CEILING || to <= from)
                    continue;
                List<Ingredient> inputs = new ArrayList<>();
                inputs.add(dust(oxideId.get()));
                List<ThermalProcess.Amount> fluidsIn = new ArrayList<>();
                List<ThermalProcess.Amount> fluidsOut = new ArrayList<>();
                var feed = reducer.reducer().get();
                feed.fluidIn().ifPresent(f -> fluidsIn.add(new ThermalProcess.Amount(f, REDUCER_MB)));
                feed.fluidOut().ifPresent(f -> fluidsOut.add(new ThermalProcess.Amount(f, REDUCER_MB)));
                if (feed.itemTag().isPresent())
                    inputs.add(Ingredient.of(TagKey.create(Registries.ITEM, feed.itemTag().get())));
                else if (feed.fluidIn().isEmpty())
                    inputs.add(dust(reducer.material().get()));
                out.add(row(inputs, from, from + 100f, to, 300, new ItemStack(ingot), reaction(fluidsIn, fluidsOut, 4f)));
            }
        }
    }

    /** Hydrogen's reactivity is 0; a metal at or above this displaces it from water as well as from an acid (sodium). */
    public static final float WATER_LINE = 2.5f;
    /** mB of solution a piece of metal makes in an acid. */
    public static final int DISPLACE_MB = 250;
    public static final int HYDROGEN_MB = 100;
    /** mB of a metal's solution that gives one nugget when a reducer takes the metal out of it. */
    public static final int PLATE_MB = 144;
    /**
     * Reactivity above which a metal stays in water and the cathode gives hydrogen instead (aluminium, magnesium, the alkalis). Below it the water's
     * overvoltage lets the metal plate out, which is why zinc, iron, nickel and cobalt can be electrowon from sulfate at all.
     */
    public static final float PLATING_LINE = 1.2f;

    /** The metal a solution of this cation gives up: its own, unless the file names another (cast iron dissolves, pure iron plates out). */
    private static Optional<ResourceLocation> plated(Ion metal) {
        return metal.cation().get().plates().or(metal::material);
    }

    /** What a piece of the metal leaves undissolved, if the file names it (graphite from cast iron). */
    private static ItemStack residue(Ion metal) {
        return metal.cation().get().residue().flatMap(BuiltInRegistries.ITEM::getOptional).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private static Optional<Item> piece(Map<ResourceLocation, Material> materials, ResourceLocation material, String form) {
        Material m = materials.get(material);
        return m == null ? Optional.empty() : Optional.ofNullable(m.items(material).get(form));
    }

    private static ThermalProcess.Amount hydrogen(int mb) {
        return new ThermalProcess.Amount(HYDROGEN, mb);
    }

    /** A metal above hydrogen in the series displaces it: from a strong acid (giving its salt), and, well above, from water (giving its hydroxide). */
    private static void displacing(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        var h = table.cations().stream().filter(IonGrid::isHydrogen).findFirst();
        if (h.isEmpty())
            return;
        for (Ion metal : table.cations()) {
            if (metal.material().isEmpty() || IonGrid.isHydrogen(metal) || IonSeries.reactivity(metal, materials) <= 0f)
                continue;
            for (String form : List.of("nugget", "swarf", "dust", "ingot")) {
                var item = piece(materials, metal.material().get(), form);
                if (item.isEmpty())
                    continue;
                Ingredient in = new MaterialIngredient(Optional.of(form), Optional.empty(), Optional.empty(), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                        metal.material(), List.of()).toVanilla();
                if (IonSeries.reactivity(metal, materials) >= WATER_LINE) {
                    for (Ion hydroxide : table.anions())
                        if (hydroxide.name().equals("hydroxide") && IonGrid.dissolves(metal, hydroxide))
                            out.add(row(List.of(in), 0, 20, 100, 100, ItemStack.EMPTY,
                                    reaction(List.of(new ThermalProcess.Amount(WATER, DISPLACE_MB)),
                                            List.of(made(table, new IonTable.Pair(metal, hydroxide), DISPLACE_MB), hydrogen(HYDROGEN_MB)), 6f)));
                    continue;
                }
                for (Ion acid : table.anions()) {
                    var stock = table.fluidOf(h.get(), acid);
                    if (acid.anion().get().acidStrength() < STRONG_ACID || stock.isEmpty() || !IonGrid.dissolves(metal, acid))
                        continue;
                    out.add(row(List.of(in), 40, 70, 110, 200, residue(metal),
                            reaction(List.of(new ThermalProcess.Amount(stock.get(), ACID_MB)),
                                    List.of(made(table, new IonTable.Pair(metal, acid), DISPLACE_MB), hydrogen(HYDROGEN_MB)), 3f)));
                }
            }
        }
    }

    /**
     * A metal taken out of its solution: hydrogen does it for a metal below hydrogen (copper, silver, gold), and a more reactive metal does it for any
     * (zinc dust in copper sulfate, cementation); the reducer goes into solution in its place. The metal comes out as a nugget.
     */
    private static void solutionRedox(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        var h = table.cations().stream().filter(IonGrid::isHydrogen).findFirst();
        if (h.isEmpty())
            return;
        for (Ion metal : table.cations()) {
            if (metal.material().isEmpty() || IonGrid.isHydrogen(metal))
                continue;
            var nugget = piece(materials, plated(metal).get(), "nugget");
            if (nugget.isEmpty())
                continue;
            for (Ion anion : table.anions()) {
                var feed = table.fluidOf(metal, anion);
                if (feed.isEmpty() || !IonGrid.dissolves(metal, anion))
                    continue;
                ThermalProcess.Amount in = new ThermalProcess.Amount(feed.get(), PLATE_MB);
                if (IonSeries.reactivity(metal, materials) < 0f) {
                    var acid = table.fluidOf(h.get(), anion);
                    out.add(row(List.of(), 20, 60, 100, 200, new ItemStack(nugget.get()),
                            reaction(List.of(in, hydrogen(200)), acid.map(a -> List.of(new ThermalProcess.Amount(a, PLATE_MB))).orElse(List.of()), 2f)));
                }
                for (Ion reducer : table.cations()) {
                    if (reducer == metal || reducer.material().isEmpty() || IonGrid.isHydrogen(reducer)
                            || IonSeries.reactivity(reducer, materials) <= IonSeries.reactivity(metal, materials) || IonSeries.reactivity(reducer, materials) >= WATER_LINE
                            || !IonGrid.dissolves(reducer, anion) || piece(materials, reducer.material().get(), "dust").isEmpty())
                        continue;
                    out.add(row(List.of(dust(reducer.material().get())), 20, 60, 100, 200, new ItemStack(nugget.get()),
                            reaction(List.of(in), List.of(made(table, new IonTable.Pair(reducer, anion), PLATE_MB)), 2f)));
                }
            }
        }
    }

    /**
     * Current through a stock pair's solution (reuses {@link Electrolysis}): at the anode the anion's element (oxygen from water when it has none);
     * at the cathode the metal plates out as nuggets below {@link #PLATING_LINE}, and above it hydrogen comes off and the hydroxide stays. A melt of a
     * salt above the line gives the metal instead, hot enough to melt the salt. A fluid an authored row already splits is left to it.
     */
    public static List<ThermalProcess> electrolysis(List<Electrolysis> authored) {
        IonTable table = IonTable.get();
        List<ThermalProcess> out = new ArrayList<>();
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        for (IonTable.Pair p : table.pairs()) {
            var fluid = table.fluidOf(p.cation(), p.anion());
            if (fluid.isEmpty() || IonGrid.isHydrogen(p.cation()) || p.cation().material().isEmpty())
                continue;
            net.minecraft.world.level.material.Fluid feed = BuiltInRegistries.FLUID.get(fluid.get());
            if (authored.stream().anyMatch(e -> e.splits(new net.neoforged.neoforge.fluids.FluidStack(feed, 1))))
                continue;
            ResourceLocation anode = p.anion().anion().get().element().orElse(OXYGEN);
            var anodeProduct = new Electrolysis.Product(anode, 1, Electrolysis.Electrode.ANODE);
            var nugget = piece(materials, plated(p.cation()).get(), "nugget");
            float reactivity = IonSeries.reactivity(p.cation(), materials);
            // The cell must beat the gap between water splitting at the anode and the cation's own reduction at the cathode.
            var band = bandFor(WATER_SPLITS + reactivity);
            var ingredient = net.neoforged.neoforge.fluids.crafting.FluidIngredient.single(feed);
            if (reactivity < PLATING_LINE && nugget.isPresent())
                out.add(electrolysisRow(new Electrolysis(ingredient, band, List.of(anodeProduct),
                        Optional.empty(), 1, false, 0f, Optional.empty(),
                        Optional.of(new Electrolysis.Deposit(BuiltInRegistries.ITEM.getKey(nugget.get()), 16)))));
            else if (reactivity >= PLATING_LINE) {
                Optional<Electrolysis.Residue> residue = table.anions().stream().filter(a -> a.name().equals("hydroxide"))
                        .map(a -> p.cation().fluidWith().get(a.id())).filter(java.util.Objects::nonNull).findFirst().map(f -> new Electrolysis.Residue(f, 1, 1));
                out.add(electrolysisRow(new Electrolysis(ingredient, band,
                        List.of(new Electrolysis.Product(HYDROGEN, 1, Electrolysis.Electrode.CATHODE), anodeProduct),
                        Optional.empty(), 1, false, 0f, residue, Optional.empty())));
                // The melt: the pair's salt held molten, the metal at the cathode.
                var molten = BuiltInRegistries.FLUID.getOptional(ResourceLocation.fromNamespaceAndPath("feedback", "molten_" + p.cation().material().get().getPath()));
                var salt = materials.get(p.salt());
                if (molten.isPresent() && salt != null && salt.thermal().meltingPoint().isPresent())
                    out.add(electrolysisRow(new Electrolysis(ingredient, band,
                            List.of(new Electrolysis.Product(BuiltInRegistries.FLUID.getKey(molten.get()), 1, Electrolysis.Electrode.CATHODE), anodeProduct),
                            Optional.empty(), 1, true, salt.thermal().meltingPoint().get().value(), Optional.empty(), Optional.empty())));
            }
        }
        return out;
    }

    /** A salt of an anion that roasts (a sulfide) in air gives its oxide and the anion's roast gas (sulfur dioxide, which the ion grid turns to acid in water). */
    private static void roasting(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        for (Ion anion : table.anions()) {
            if (anion.anion().get().roastsTo().isEmpty())
                continue;
            for (Ion metal : table.cations()) {
                var oxideId = SaltMaterials.oxideId(metal);
                ResourceLocation salt = new IonTable.Pair(metal, anion).salt();
                if (oxideId.isEmpty() || !materials.containsKey(salt) || !has(FormItems.itemId(salt, "dust")))
                    continue;
                var oxide = BuiltInRegistries.ITEM.getOptional(FormItems.itemId(oxideId.get(), "dust"));
                if (oxide.isEmpty())
                    continue;
                out.add(row(List.of(dust(salt)), 500, 700, 900, 200, new ItemStack(oxide.get()),
                        reaction(List.of(new ThermalProcess.Amount(OXYGEN, 100)),
                                List.of(new ThermalProcess.Amount(anion.anion().get().roastsTo().get(), 100)), 8f)));
            }
        }
    }

    /**
     * A sulfide ore's concentrate roasted in air gives its calcine (the ore's roasted form, which the leach takes), the anion's roast gas, the
     * anion's element as a byproduct (sulfur) and each metal beside the main one in {@code bears} as nuggets, a tenth of an ingot per point of
     * share. Past the band the batch is ruined. The calcine is the rung's own recovery, so the route gains nothing over the ladder. A concentrate an authored row
     * already takes (smelts, thermites, and roasts whose products carry more than the grid can say) is left to it.
     */
    private static void oreRoasting(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> authored, List<ThermalProcess> out) {
        materials.forEach((id, material) -> {
            var anion = material.get(MaterialFacets.ANION).flatMap(table::find).flatMap(a -> a.anion().isPresent() ? Optional.of(a) : Optional.empty());
            if (anion.isEmpty() || anion.get().anion().get().roastsTo().isEmpty() || material.get(MaterialFacets.BEARS).isEmpty())
                return;
            var items = material.items(id);
            Item concentrate = items.get("concentrate"), calcine = items.get("calcine");
            if (concentrate == null || calcine == null || covered(authored, new ItemStack(concentrate)))
                return;
            List<ThermalProcess.Byproduct> by = new ArrayList<>();
            anion.get().material().flatMap(m -> piece(materials, m, "lump")).ifPresent(s -> by.add(new ThermalProcess.Byproduct(new ItemStack(s), 1f)));
            ResourceLocation main = material.get(MaterialFacets.BEARS).entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey();
            material.get(MaterialFacets.BEARS).forEach((metal, share) -> {
                if (!metal.equals(main))
                    piece(materials, metal, "nugget").ifPresent(n -> by.add(new ThermalProcess.Byproduct(new ItemStack(n, Math.max(1, Math.round(share * 10f))), 1f)));
            });
            out.add(rowSpoiling(List.of(of(id, List.of("concentrate"))), 500, 700, 900, 200, 1000, new ItemStack(calcine),
                    new ThermalProcess.Reaction(List.of(new ThermalProcess.Amount(OXYGEN, 100)),
                            List.of(new ThermalProcess.Amount(anion.get().anion().get().roastsTo().get(), 100)), Optional.empty(), Optional.empty(),
                            Optional.empty(), 0f, List.of(), Optional.empty(), by, 0f)));
        });
    }

    /** A coloured cation's oxide stirred into a molten glass stains it the dye nearest the cation's colour (cobalt blue, copper green, iron amber). */
    private static void glassColour(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        var glasses = materials.values().stream().flatMap(m -> m.get(MaterialFacets.GLASS_FORMER).stream()).distinct().toList();
        for (Ion metal : table.cations()) {
            var oxideId = SaltMaterials.oxideId(metal);
            if (oxideId.isEmpty() || !materials.containsKey(oxideId.get()) || !has(FormItems.itemId(oxideId.get(), "dust")))
                continue;
            var dye = nearestDye(metal.colour());
            if (dye == null)
                continue;
            var glass = BuiltInRegistries.ITEM.getOptional(ResourceLocation.withDefaultNamespace(dye.getName() + "_stained_glass"));
            if (glass.isEmpty())
                continue;
            for (ResourceLocation molten : glasses)
                out.add(row(List.of(dust(oxideId.get())), 1000, 1200, 1500, 100, new ItemStack(glass.get()),
                        reaction(List.of(new ThermalProcess.Amount(molten, 144)), List.of(), 0f)));
        }
    }

    /**
     * An acidic oxide (silica: sand) melted with a basic one (lime, soda: the oxide of a reactive metal) is slag; the stronger the base the lower the
     * melt, which is why a flux is added. The slag is the mod's own {@code molten_slag}.
     */
    private static void slagging(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        for (var acid : materials.entrySet()) {
            float acidity = acid.getValue().get(MaterialFacets.ACIDITY).orElse(0f);
            if (acidity <= 0f)
                continue;
            for (Ion metal : table.cations()) {
                var oxideId = SaltMaterials.oxideId(metal);
                float base = IonSeries.basicity(metal, materials);
                if (oxideId.isEmpty() || base < 0.3f || !materials.containsKey(oxideId.get()) || !has(FormItems.itemId(oxideId.get(), "dust")))
                    continue;
                float opt = 1500f - 300f * base * acidity;
                out.add(row(List.of(of(acid.getKey(), List.of()), dust(oxideId.get())), opt - 150f, opt, opt + 200f, 200, ItemStack.EMPTY,
                        reaction(List.of(), List.of(new ThermalProcess.Amount(SLAG, 144)), 0f)));
            }
        }
    }

    /**
     * A glass former (silica) melted with a soda and a lime gives its molten glass 200 Tu cooler than alone, the flux's gas off. Roles from the grid, not ids: a
     * soda is the dissolving carbonate-like salt of a strong base (a weak anion that decomposes), a lime the oxide of a strong base whose salt with that anion does not dissolve.
     */
    private static void sodaLimeGlass(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        for (var former : materials.entrySet()) {
            var molten = former.getValue().get(MaterialFacets.GLASS_FORMER);
            if (molten.isEmpty())
                continue;
            for (Ion flux : table.anions()) {
                var a = flux.anion().get();
                if (a.decomposesAt().isEmpty() || a.decomposesTo().isEmpty() || a.acidStrength() >= IonGrid.WEAK_LINE)
                    continue;
                for (Ion alkali : table.cations()) {
                    ResourceLocation soda = new IonTable.Pair(alkali, flux).salt();
                    if (IonSeries.reactivity(alkali, materials) < WATER_LINE || !IonGrid.dissolves(alkali, flux) || !materials.containsKey(soda) || !has(FormItems.itemId(soda, "dust")))
                        continue;
                    for (Ion earth : table.cations()) {
                        var lime = SaltMaterials.oxideId(earth);
                        if (lime.isEmpty() || earth == alkali || IonSeries.reactivity(earth, materials) < WATER_LINE || IonGrid.dissolves(earth, flux)
                                || !materials.containsKey(lime.get()) || !has(FormItems.itemId(lime.get(), "dust")))
                            continue;
                        List<ThermalProcess.Amount> products = new ArrayList<>(List.of(new ThermalProcess.Amount(molten.get(), 144)));
                        for (Ion.Gas gas : a.decomposesTo())
                            products.add(new ThermalProcess.Amount(gas.fluid(), gas.mb()));
                        out.add(row(List.of(of(former.getKey(), List.of()), dust(soda), dust(lime.get())), 1000, 1200, 1500, 200, ItemStack.EMPTY,
                                reaction(List.of(), products, 0f)));
                    }
                }
            }
        }
    }

    /** The glass-colour mapping again for dyes: ground and wetted, a coloured cation's oxide is the vanilla dye nearest its colour. */
    private static void pigments(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        for (Ion metal : table.cations()) {
            var oxideId = SaltMaterials.oxideId(metal);
            if (oxideId.isEmpty() || !materials.containsKey(oxideId.get()) || !has(FormItems.itemId(oxideId.get(), "dust")))
                continue;
            var dye = nearestDye(metal.colour());
            if (dye == null)
                continue;
            var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.withDefaultNamespace(dye.getName() + "_dye"));
            if (item.isPresent())
                out.add(row(List.of(dust(oxideId.get())), 10, 30, 90, 100, new ItemStack(item.get(), 2),
                        reaction(List.of(new ThermalProcess.Amount(WATER, 100)), List.of(), 0f)));
        }
    }

    /** The dye nearest an RGB colour, or null for a colour too grey to stain. */
    private static net.minecraft.world.item.DyeColor nearestDye(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 60)
            return null;
        net.minecraft.world.item.DyeColor best = null;
        long near = Long.MAX_VALUE;
        for (var dye : net.minecraft.world.item.DyeColor.values()) {
            int c = dye.getTextureDiffuseColor();
            long d = sq(r - (c >> 16 & 255)) + sq(g - (c >> 8 & 255)) + sq(b - (c & 255));
            if (d < near) {
                near = d;
                best = dye;
            }
        }
        return best;
    }

    private static long sq(int v) {
        return (long) v * v;
    }

    /** The voltage band that clears a cell's gap in volts: the noble metals from a low one, the alkalis from a high one. */
    static io.github.soundgoodizerfan.feedback.core.unit.VoltageBand bandFor(float gap) {
        return gap <= LV_GAP ? io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.LV
                : gap <= MV_GAP ? io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.MV : io.github.soundgoodizerfan.feedback.core.unit.VoltageBand.HV;
    }

    private static ThermalProcess electrolysisRow(Electrolysis e) {
        return new ThermalProcess(List.of(), new Tu(0), new Tu(0), new Tu(Float.MAX_VALUE), -1f, new TuRate(Float.MAX_VALUE), ItemStack.EMPTY,
                new Tu(Float.MAX_VALUE), ItemStack.EMPTY, net.neoforged.neoforge.fluids.FluidStack.EMPTY, false, Optional.empty(), false, Optional.empty(),
                new ThermalProcess.Special(Optional.empty(), false, Optional.empty(), Optional.of(e), Optional.empty(), Optional.empty(), Optional.empty(), false));
    }
}

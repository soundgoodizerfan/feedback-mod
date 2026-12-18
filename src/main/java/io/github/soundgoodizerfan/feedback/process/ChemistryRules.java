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
    public static final float NOBLE = -3.5f;
    /** The least acid strength of an acid that leaches an ore. */
    public static final float STRONG_ACID = 8f;
    public static final int ACID_MB = 150;
    public static final int REDUCER_MB = 300;
    /** Hottest a furnace-side reaction row opens at. */
    public static final float REDOX_CEILING = 2200f;
    private static final TagKey<Item> CARBON = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("minecraft", "coals"));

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
        return out;
    }

    private static Ingredient dust(ResourceLocation material) {
        return new MaterialIngredient(Optional.of("dust"), Optional.empty(), Optional.empty(), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                Optional.of(material), List.of()).toVanilla();
    }

    private static Ingredient of(ResourceLocation material, List<String> forms) {
        return new MaterialIngredient(Optional.empty(), Optional.empty(), Optional.empty(), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                Optional.of(material), forms).toVanilla();
    }

    private static ThermalProcess row(List<Ingredient> inputs, float min, float optimal, float max, float tpu, ItemStack result,
                                      ThermalProcess.Reaction reaction) {
        return new ThermalProcess(inputs, new Tu(min), new Tu(optimal), new Tu(max), tpu, new TuRate(Float.MAX_VALUE), result, new Tu(Float.MAX_VALUE),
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
                    reaction(List.of(new ThermalProcess.Amount(ResourceLocation.withDefaultNamespace("water"), DISSOLVE_MB)), List.of(made(table, p, DISSOLVE_MB)), 0f)));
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
            if (metal.isEmpty() || metal.get().cation().get().reactivity() < NOBLE)
                return;
            var items = material.items(id);
            for (String form : List.of("concentrate", "calcine", "tailings")) {
                Item item = items.get(form);
                if (item == null || covered(authored, new ItemStack(item)))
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
            float at = Math.max(60f, anion.decomposesAt().get() + shift);
            List<ThermalProcess.Amount> gases = new ArrayList<>();
            for (Ion.Gas gas : anion.decomposesTo())
                gases.add(new ThermalProcess.Amount(gas.fluid(), Math.max(1, gas.mb() * IonGrid.DUST_MB / 100)));
            out.add(row(List.of(of(p.salt(), List.of())), at, at + 40f, Float.MAX_VALUE, 200, new ItemStack(item), reaction(List.of(), gases, 0f)));
        }
    }

    private static void redox(IonTable table, Map<ResourceLocation, Material> materials, List<ThermalProcess> out) {
        List<Ion> reducers = new ArrayList<>();
        for (Ion e : table.elements())
            if (e.id().getPath().equals("hydrogen") || e.id().getPath().equals("carbon") || e.id().getPath().equals("aluminium"))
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
                switch (reducer.id().getPath()) {
                    case "hydrogen" -> {
                        fluidsIn.add(new ThermalProcess.Amount(ResourceLocation.fromNamespaceAndPath("feedback", "hydrogen"), REDUCER_MB));
                        fluidsOut.add(new ThermalProcess.Amount(ResourceLocation.fromNamespaceAndPath("feedback", "steam"), REDUCER_MB));
                    }
                    case "carbon" -> {
                        inputs.add(Ingredient.of(CARBON));
                        fluidsOut.add(new ThermalProcess.Amount(ResourceLocation.fromNamespaceAndPath("feedback", "carbon_dioxide"), REDUCER_MB));
                    }
                    default -> {
                        inputs.add(dust(reducer.material().get()));
                    }
                }
                out.add(row(inputs, from, from + 100f, to, 300, new ItemStack(ingot), reaction(fluidsIn, fluidsOut, 4f)));
            }
        }
    }
}

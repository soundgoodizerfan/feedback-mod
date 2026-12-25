// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Every {@link Mixture} from {@code data/<namespace>/mixture/*.json}, synced to the client for the recipe browser. */
public class MixtureTable extends DataTable<Mixture> {

    private static final MixtureTable INSTANCE = new MixtureTable();

    private Set<ResourceLocation> dispersed = Set.of();

    private MixtureTable() {
        super("mixture", Mixture.CODEC, Mixture.CODEC, "mixture rows");
    }

    public static MixtureTable get() {
        return INSTANCE;
    }

    @Override
    protected void loaded(List<Mixture> rows) {
        Set<ResourceLocation> grit = new HashSet<>();
        for (Mixture row : rows)
            if (row.hasFluidResult())
                row.parts().forEach((id, range) -> {
                    if (range.dispersed())
                        grit.add(id);
                });
        dispersed = Set.copyOf(grit);
    }

    /** The materials some melt row names as a dispersed solid: stock of one stirred into a melt joins its ledger as a suspended solid. Worked out when the rows load. */
    public Set<ResourceLocation> dispersed() {
        return dispersed;
    }

    // --- powders by rule -------------------------------------------------------------------------

    /** Oxygen a unit mass of fuel wants, in the units of a material's {@code oxygen_balance}: fitted so that saltpetre (+2) with a tenth sulfur (-1) is balanced at 75% (black powder). */
    public static final float FUEL_DEMAND = 28f / 3f;
    /** The width either side of the balanced share of oxidiser that still burns as a powder. */
    private static final float OXIDISER_WIDTH = 0.1f;
    /** The window of fuel any powder takes, as a share of the whole. */
    /** The least share of a nitro powder in a mix that still burns as it. */
    private static final float NITRO_MIN = 0.6f;
    private static final float FUEL_MIN = 0.05f, FUEL_MAX = 0.25f;

    private List<Mixture> derived = List.of();
    private Object derivedFor = null;
    private List<Mixture> derivedFrom = null;

    /** The authored rows, then a powder row for every pair of a solid fuel and a solid oxidiser (a material that carries more oxygen than its own fuel needs). */
    @Override
    public List<Mixture> entries() {
        List<Mixture> authored = super.entries();
        Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
        if (derivedFor != materials || derivedFrom != authored) {
            derived = powders(materials);
            derivedFor = materials;
            derivedFrom = authored;
        }
        if (derived.isEmpty())
            return authored;
        List<Mixture> all = new ArrayList<>(authored);
        all.addAll(derived);
        return all;
    }

    private static List<Mixture> powders(Map<ResourceLocation, Material> materials) {
        var stock = io.github.soundgoodizerfan.feedback.weapon.Powder.stock(materials);
        var promoter = materials.entrySet().stream().filter(e -> e.getValue().get(MaterialFacets.BURN_PROMOTER).isPresent())
                .min(Map.Entry.comparingByKey());
        if (stock.isEmpty() || promoter.isEmpty())
            return List.of();
        var dust = stock.get().getValue().items(stock.get().getKey()).get("dust");
        if (dust == null)
            return List.of();
        ItemStack result = new ItemStack(dust);
        ResourceLocation sulfur = promoter.get().getKey();
        float sulfurNeed = Math.abs(promoter.get().getValue().get(MaterialFacets.COMBUSTION).map(Material.Combustion::oxygenBalance).orElse(-1f));
        float share = stock.get().getValue().get(MaterialFacets.POWDER).get().promoterShare();
        List<ResourceLocation> oxidisers = new ArrayList<>(), fuels = new ArrayList<>();
        materials.forEach((id, m) -> {
            switch (io.github.soundgoodizerfan.feedback.core.hazard.Combustion.role(m)) {
                case OXIDISER -> oxidisers.add(id);
                case FUEL -> fuels.add(id);
                default -> {
                }
            }
        });
        List<Mixture> out = new ArrayList<>();
        // A nitrated fuel carries its own oxygen: it with any fuel as a diluent is its own powder (figures thinned in Powder.of).
        for (var e : materials.entrySet()) {
            var item = e.getValue().items(e.getKey()).get("dust");
            if (item == null || e.getValue().propellant().isEmpty() || !item.builtInRegistryHolder().is(net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ITEM, ResourceLocation.fromNamespaceAndPath("feedback", "group/nitro"))))
                continue;
            for (ResourceLocation fuel : fuels)
                out.add(new Mixture(Map.of(e.getKey(), new Mixture.Range(NITRO_MIN, 1f, false), fuel, new Mixture.Range(0f, 1f - NITRO_MIN, false)), 0.1f,
                        new ItemStack(item), net.neoforged.neoforge.fluids.FluidStack.EMPTY,
                        new io.github.soundgoodizerfan.feedback.core.unit.Tu(-Float.MAX_VALUE), new io.github.soundgoodizerfan.feedback.core.unit.Tu(Float.MAX_VALUE), false));
        }
        for (ResourceLocation ox : oxidisers) {
            float balance = materials.get(ox).get(MaterialFacets.COMBUSTION).get().oxygenBalance();
            float centre = (FUEL_DEMAND * (1f - share) + share * sulfurNeed) / (balance + FUEL_DEMAND);
            float lo = Math.max(0f, centre - OXIDISER_WIDTH), hi = Math.min(1f, centre + OXIDISER_WIDTH);
            for (ResourceLocation fuel : fuels)
                out.add(new Mixture(Map.of(ox, new Mixture.Range(lo, hi, false), fuel, new Mixture.Range(FUEL_MIN, FUEL_MAX, false),
                        sulfur, new Mixture.Range(0f, 0.2f, false)), 0.1f, result, net.neoforged.neoforge.fluids.FluidStack.EMPTY,
                        new io.github.soundgoodizerfan.feedback.core.unit.Tu(-Float.MAX_VALUE), new io.github.soundgoodizerfan.feedback.core.unit.Tu(Float.MAX_VALUE), false));
        }
        return out;
    }
}

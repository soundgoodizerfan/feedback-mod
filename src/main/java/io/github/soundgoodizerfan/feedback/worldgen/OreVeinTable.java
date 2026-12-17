// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.worldgen;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;

import net.minecraft.resources.ResourceLocation;

/**
 * Loads every {@link OreVein} from {@code data/<namespace>/ore_vein/*.json} (mechanics §9.2).
 * Server-only: worldgen runs on the server; the resolved table is copied to clients for the recipe browser.
 *
 * <p>A file that sets no {@code weight} is drawn by the abundance of the material its ore belongs to. Material and vein
 * tables reload in no fixed order, so the figure is worked out on first use after either changed, not at load.
 */
public class OreVeinTable extends DataTable<OreVein> {

    /** Weight per tenfold of abundance (ppm); with a deposit's {@code share} it is the whole conversion. Invented. */
    public static final float WEIGHT_PER_DECADE = 6f;

    private static final OreVeinTable INSTANCE = new OreVeinTable();

    private volatile Resolved resolved;

    /** The deposits with their draw weights, and the loaded-materials generation they were worked out against. */
    private record Resolved(int generation, List<OreVein> entries, Map<ResourceLocation, OreVein> byId) {}

    private OreVeinTable() {
        super("ore_vein", OreVein.CODEC, OreVein.CODEC, "ore veins");
    }

    public static OreVeinTable get() {
        return INSTANCE;
    }

    @Override
    protected void loaded(List<OreVein> rows) {
        resolved = null;
    }

    /** Every deposit, each carrying the weight it is drawn by; a deposit with no weight and no material abundance is left out. */
    @Override
    public List<OreVein> entries() {
        return resolve().entries();
    }

    /** The deposit a file id names, or null. */
    public OreVein byId(ResourceLocation id) {
        return resolve().byId().get(id);
    }

    private Resolved resolve() {
        Resolved r = resolved;
        int generation = MaterialTable.generation();
        if (r != null && r.generation() == generation)
            return r;
        synchronized (this) {
            r = resolved;
            if (r != null && r.generation() == generation)
                return r;
            Map<ResourceLocation, Float> abundanceByOre = new HashMap<>();
            for (Material m : MaterialTable.get().materials().values())
                if (m.get(MaterialFacets.ABUNDANCE).isPresent()) {
                    ResourceLocation ore = m.forms().get("ore");
                    if (ore != null)
                        abundanceByOre.put(ore, m.get(MaterialFacets.ABUNDANCE).get());
                }
            Map<ResourceLocation, Material> materials = MaterialTable.get().materials();
            List<OreVein> list = new ArrayList<>();
            Map<ResourceLocation, OreVein> byId = new HashMap<>();
            List<OreVein> rows = raw();
            List<ResourceLocation> from = ids();
            for (int i = 0; i < rows.size(); i++) {
                ResourceLocation id = from.get(i);
                OreVein vein = rows.get(i);
                int weight = vein.weight();
                if (weight <= 0) {
                    Float ppm = vein.material().map(m -> materials.get(m)).filter(java.util.Objects::nonNull)
                            .flatMap(m -> m.get(MaterialFacets.ABUNDANCE)).orElse(abundanceByOre.get(vein.ore()));
                    if (ppm == null) {
                        Feedback.LOGGER.error("Ore vein {} sets no weight and its material has no abundance (ore {})", id, vein.ore());
                        continue;
                    }
                    weight = Math.max(1, Math.round(WEIGHT_PER_DECADE * (float) Math.log10(1.0 + ppm) * vein.share()));
                }
                OreVein v = vein.resolved(id, weight);
                list.add(v);
                byId.put(id, v);
            }
            r = new Resolved(generation, List.copyOf(list), Map.copyOf(byId));
            resolved = r;
            return r;
        }
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import io.github.soundgoodizerfan.feedback.core.DataTable;

import net.minecraft.resources.ResourceLocation;

/** Every {@link Ion} from {@code data/<namespace>/ion/*.json}, mirrored to the client (the solution tint and the recipe browser read it there). */
public class IonTable extends DataTable<Ion> {

    private static final IonTable INSTANCE = new IonTable();

    private Map<ResourceLocation, Ion> byId = Map.of();
    private List<Ion> cations = List.of();
    private List<Ion> anions = List.of();
    /** Every cation including a reducer that forms no salts (carbon): the oxide lines of the redox rule. */
    private List<Ion> elements = List.of();
    /** Stock fluid by id to the pair it is. */
    private Map<ResourceLocation, Pair> stock = Map.of();

    /** A cation and an anion. */
    public record Pair(Ion cation, Ion anion) {
        /** The salt's material id: {@code copper_sulfate_salt}. */
        public ResourceLocation salt() {
            return SaltMaterials.saltId(cation, anion);
        }
    }

    private IonTable() {
        super("ion", Ion.CODEC, Ion.CODEC, "ions");
    }

    public static IonTable get() {
        return INSTANCE;
    }

    @Override
    protected boolean mirrored() {
        return true;
    }

    @Override
    protected JsonElement prepare(ResourceLocation id, JsonElement file) {
        if (file.isJsonObject() && !file.getAsJsonObject().has("id")) {
            JsonObject copy = file.getAsJsonObject().deepCopy();
            copy.addProperty("id", id.toString());
            return copy;
        }
        return file;
    }

    @Override
    protected void loaded(List<Ion> rows) {
        Map<ResourceLocation, Ion> all = new LinkedHashMap<>();
        rows.forEach(r -> all.put(r.id(), r));
        byId = Map.copyOf(all);
        cations = rows.stream().filter(i -> i.isCation() && i.ionic()).toList();
        elements = rows.stream().filter(Ion::isCation).toList();
        anions = rows.stream().filter(i -> i.anion().isPresent()).toList();
        Map<ResourceLocation, Pair> fluids = new LinkedHashMap<>();
        for (Ion c : cations)
            c.fluidWith().forEach((partner, fluid) -> {
                Ion a = byId.get(partner);
                if (a != null && a.anion().isPresent())
                    fluids.put(fluid, new Pair(c, a));
            });
        stock = Map.copyOf(fluids);
    }

    public Optional<Ion> find(ResourceLocation id) {
        return Optional.ofNullable(byId.get(id));
    }

    public List<Ion> cations() {
        return cations;
    }

    /** Every element with an oxide line, salt-forming or not. */
    public List<Ion> elements() {
        return elements;
    }

    public List<Ion> anions() {
        return anions;
    }

    /** The pair a stock fluid is the solution of (hydrochloric acid is hydrogen with chloride), if it is one. */
    public Optional<Pair> pairOf(ResourceLocation fluid) {
        return Optional.ofNullable(stock.get(fluid));
    }

    /** The stock fluid of a pair, if the world already has one. */
    public Optional<ResourceLocation> fluidOf(Ion cation, Ion anion) {
        return Optional.ofNullable(cation.fluidWith().get(anion.id()));
    }

    /** Whether a fluid takes part in the grid: a stock pair fluid or a {@code feedback:solution}. */
    public boolean isIonic(ResourceLocation fluid) {
        return stock.containsKey(fluid) || fluid.equals(io.github.soundgoodizerfan.feedback.Feedback.id("solution"));
    }

    /** Every pair, in file order: the cations down, the anions across. */
    public List<Pair> pairs() {
        List<Pair> out = new ArrayList<>();
        for (Ion c : cations)
            for (Ion a : anions)
                out.add(new Pair(c, a));
        return out;
    }
}

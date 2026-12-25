// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;

import io.github.soundgoodizerfan.feedback.Feedback;

import io.github.soundgoodizerfan.feedback.core.unit.Tu;
import io.github.soundgoodizerfan.feedback.core.unit.TuRate;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Loads every {@link ThermalProcess} from {@code data/<namespace>/thermal_process/*.json}.
 *
 * <h2>A second table, not a second recipe system</h2>
 * Deliberately shaped exactly like {@link DeformationTable} and deliberately separate from it.
 * Separate because they answer different questions about the same material -- what it does under
 * a hammer, and what it does in a fire -- and folding them into one "process" type would mean a
 * single record carrying every field either could want, most of them absent. Shaped the same
 * because the next one, whatever it is, should cost an afternoon.
 */
public class ThermalProcessTable extends io.github.soundgoodizerfan.feedback.core.DataTable<ThermalProcess> {

    private static final ThermalProcessTable INSTANCE = new ThermalProcessTable();

    private List<ThermalProcess> authored = List.of();
    private List<PhaseChange> phases = List.of();
    private List<ThermalProcess> phaseRows = List.of();
    private List<ThermalProcess> quenchRows = List.of();
    private List<ThermalProcess> dipRows = List.of();
    private List<Dip> dips = List.of();
    private List<ThermalProcess> electrolysisRows = List.of();
    private List<ThermalProcess> authoredElectrolysis = List.of();
    private List<Electrolysis> electrolyses = List.of();
    private List<ThermalProcess> entries = List.of();
    /** Candidate rows of {@link #entries()} by first-input item; rebuilt with it (a datapack or material reload sets {@code dirty}). */
    private Index index = new Index(List.of());
    private boolean dirty = true;

    private ThermalProcessTable() {
        super("thermal_process", ThermalProcess.CODEC, ThermalProcess.STREAM_CODEC, "thermal process entries");
    }

    public static ThermalProcessTable get() {
        return INSTANCE;
    }

    /** What the client's recipe browser is sent (see {@link #syncEntries()}). */
    @Override
    protected List<?> syncRows() {
        return syncEntries();
    }

    @Override
    protected void loaded(List<ThermalProcess> rows) {
        // Rows arrive in file-id order, which must not depend on HashMap iteration: find takes the first match, and contents satisfying a
        // two-input process (iron + coal) also satisfy any one-input process among them, so the more specific is sorted first below.
        List<ThermalProcess> loaded = new ArrayList<>(rows);
        var tableMaterials = MaterialTable.get().materials();
        List<PhaseChange> boils = new ArrayList<>();
        List<ThermalProcess> boilRows = new ArrayList<>();
        loaded.removeIf(row -> {
            row.phase().ifPresent(p -> {
                boils.add(PhaseChange.of(row, p, tableMaterials));
                boilRows.add(row);
            });
            return row.phase().isPresent();
        });
        List<ThermalProcess> quenches = new ArrayList<>();
        loaded.removeIf(row -> {
            if (row.quench())
                quenches.add(row);
            return row.quench();
        });
        quenchRows = List.copyOf(quenches);
        List<ThermalProcess> dipping = new ArrayList<>();
        loaded.removeIf(row -> {
            if (row.dip().isPresent())
                dipping.add(row);
            return row.dip().isPresent();
        });
        dipRows = List.copyOf(dipping);
        dips = dipping.stream().map(r -> r.dip().get()).toList();
        List<ThermalProcess> splitting = new ArrayList<>();
        loaded.removeIf(row -> {
            if (row.electrolysis().isPresent())
                splitting.add(row);
            return row.electrolysis().isPresent();
        });
        authoredElectrolysis = List.copyOf(splitting);
        electrolysisRows = authoredElectrolysis;
        electrolyses = splitting.stream().map(r -> r.electrolysis().get()).toList();
        phases = List.copyOf(boils);
        phaseRows = List.copyOf(boilRows);
        List<ThermalProcess> sorted = new ArrayList<>(loaded);
        sorted.sort(Comparator.comparingInt((ThermalProcess p) -> p.inputs().size()).reversed());
        authored = List.copyOf(sorted);
        dirty = true;
    }

    void invalidate() {
        dirty = true;
    }

    /** The authored processes, then a melt for every ore (a material that {@code bears} a metal) that none of them already covers. */
    public List<ThermalProcess> entries() {
        if (dirty) {
            dirty = false;
            List<ThermalProcess> all = new ArrayList<>(authored);
            Index authoredIndex = new Index(authored);
            all.addAll(bearerMelts(authoredIndex));
            List<ThermalProcess> chemistry = ChemistryRules.rows(authored);
            Feedback.LOGGER.info("Chemistry rules made {} reaction rows", chemistry.size());
            all.addAll(chemistry);
            List<ThermalProcess> splitting = ChemistryRules.electrolysis(authoredElectrolysis.stream().map(r -> r.electrolysis().get()).toList());
            Feedback.LOGGER.info("Chemistry rules made {} electrolysis rows: {}", splitting.size(), splitting.stream().map(r -> r.electrolysis().get().feed().toString()).toList());
            electrolysisRows = java.util.stream.Stream.concat(authoredElectrolysis.stream(), splitting.stream()).toList();
            electrolyses = electrolysisRows.stream().map(r -> r.electrolysis().get()).toList();
            all.addAll(metalMelts(authoredIndex));
            entries = List.copyOf(all);
            index = new Index(entries);
            Feedback.LOGGER.debug("Thermal process index built: {} rows, {} keyed items, {} always-checked", entries.size(), index.byItem.size(), index.always.length);
        }
        return entries;
    }

    /**
     * An ore smelts into the metal it bears: every item the bearer is, a melt at
     * its own melting point if its file gives one, else the metal's, yielding the metal's molten
     * fluid by the largest share of {@code bears}. A bearer whose metal has no molten fluid yet
     * melts into nothing, and is logged once.
     */
    private static List<ThermalProcess> bearerMelts(Index authored) {
        List<ThermalProcess> out = new ArrayList<>();
        var materials = MaterialTable.get().materials();
        materials.forEach((id, material) -> {
            var best = material.get(MaterialFacets.BEARS).entrySet().stream().max(java.util.Map.Entry.comparingByValue());
            if (best.isEmpty() || material.traits().contains(Material.Trait.REFRACTORY))
                return;
            // A native-metal ore (it bears itself) keeps its authored melts for the raw rock; only the ladder's forms are derived.
            boolean selfBearing = best.get().getKey().equals(id);
            var metalId = best.get().getKey();
            var metal = materials.get(metalId);
            var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID
                    .getOptional(metalId.withPath("molten_" + metalId.getPath()));
            if (metal == null || fluid.isEmpty() || metal.thermal().meltingPoint().isEmpty()) {
                Feedback.LOGGER.warn("{} bears {} but that has no molten fluid or melting point; it will not smelt", id, metalId);
                return;
            }
            // One melt per rung of the ore ladder (OreLadder.recovery): a crushed or separated form pays more metal than the raw
            // rock, tailings less. Every form of a rung is one form-agnostic row, so a finer form melts sooner; a form some
            // authored row already takes keeps to that row.
            java.util.Map<Float, List<String>> rungs = new java.util.TreeMap<>();
            // by-item-ok: finds which forms of the ore ladder no authored row takes; the rows made are form-agnostic MaterialIngredients
            material.items(id).forEach((form, item) -> {
                if (selfBearing && !OreLadder.LADDER_FORMS.contains(form) || !isRock(form))
                    return;
                // Only a row that takes the item on its own covers it: a bloom needs charcoal beside the ore, and the bare ore still melts.
                if (!authored.takesAlone(new ItemStack(item)))
                    rungs.computeIfAbsent(OreLadder.recovery(form), k -> new ArrayList<>()).add(form);
            });
            Tu melt = material.thermal().meltingPoint().orElse(metal.thermal().meltingPoint().get());
            // A bearer whose second-largest metal is iron (chalcopyrite's iron) sheds it as iron slag, not as its own tailings.
            boolean ironSecond = material.get(MaterialFacets.BEARS).entrySet().stream().filter(e -> !e.getKey().equals(metalId))
                    .max(java.util.Map.Entry.comparingByValue()).map(e -> e.getKey().getPath().equals("iron")).orElse(false);
            rungs.forEach((recovery, forms) -> out.add(new ThermalProcess(List.of(
                    new MaterialIngredient(Optional.empty(), Optional.empty(), Optional.empty(), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                            Optional.of(id), forms.size() == material.items(id).size() ? List.of() : List.copyOf(forms)).toVanilla()),
                    melt, melt, new Tu(Float.MAX_VALUE), ProcessTuning.MELT_HOLD_TPU, new TuRate(Float.MAX_VALUE), id.getPath().equals("silicate_slag") ? ItemStack.EMPTY : ironSecond ? OreLadder.ironSlag(recovery) : OreLadder.slag(recovery, material.items(id)),
                    new Tu(Float.MAX_VALUE), ItemStack.EMPTY,
                    new net.neoforged.neoforge.fluids.FluidStack(fluid.get(),
                            Math.round(FormType.DEFAULT_MB * best.get().getValue() * OreLadder.ORE_CONTENT * recovery)),
                    false)));
            // Reduced with carbon under a shut lid (the airless route): the same melt, one carbon beside the ore, a better rung of the ladder.
            // Tailings keep only the open melt.
            rungs.forEach((recovery, forms) -> {
                if (recovery < OreLadder.MELT)
                    return;
                float sealed = OreLadder.sealed(forms.get(0));
                out.add(new ThermalProcess(List.of(
                        new MaterialIngredient(Optional.empty(), Optional.empty(), Optional.empty(), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                                Optional.of(id), forms.size() == material.items(id).size() ? List.of() : List.copyOf(forms)).toVanilla(),
                        net.minecraft.world.item.crafting.Ingredient.of(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                                Feedback.id("steel_carbon")))),
                        melt, melt, new Tu(Float.MAX_VALUE), ProcessTuning.MELT_HOLD_TPU, new TuRate(Float.MAX_VALUE),
                        id.getPath().equals("silicate_slag") ? ItemStack.EMPTY : ironSecond ? OreLadder.ironSlag(recovery) : OreLadder.slag(recovery, material.items(id)),
                        new Tu(Float.MAX_VALUE), ItemStack.EMPTY,
                        new net.neoforged.neoforge.fluids.FluidStack(fluid.get(),
                                Math.round(FormType.DEFAULT_MB * best.get().getValue() * OreLadder.ORE_CONTENT * sealed)),
                        false, Optional.empty(), true, Optional.empty(), ThermalProcess.Special.NONE));
            });
        });
        return out;
    }

    /**
     * Whether a form of a bearer is the rock (as dug, crushed, ground or separated) and not stock made from the metal: a native metal
     * that bears another (iron bears pig iron) keeps its own ingots and plates out of the bearer melt.
     */
    private static boolean isRock(String form) {
        var type = io.github.soundgoodizerfan.feedback.registry.FormItems.types().get(form);
        return form.startsWith("raw") || form.endsWith("ore") || form.equals("dust") || OreLadder.LADDER_FORMS.contains(form)
                || type != null && type.bearing();
    }

    /**
     * A metal with a {@code molten_<id>} fluid melts from every form it has (ingot, nugget, plate, block, scrap, swarf, dust...) at its
     * own melting point into that form's volume, unless an authored process already takes that item. This is what lets a
     * metal be added without a melt file.
     */
    private static List<ThermalProcess> metalMelts(Index authored) {
        List<ThermalProcess> out = new ArrayList<>();
        MaterialTable.get().materials().forEach((id, material) -> {
            var melt = material.thermal().meltingPoint();
            var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID
                    .getOptional(id.withPath("molten_" + id.getPath()));
            if (melt.isEmpty() || fluid.isEmpty())
                return;
            // Scrap and swarf are the metal again, in the volume their form type names.
            // A crystal is only ever another mod's item (an essentia crystal), named under accepts.
            // Every form the material has melts back into its volume (a nugget 16 mB, a block 1296): the generated form types, scrap and
            // swarf, and dust. Ore stages keep their own ladder rows (bearerMelts) and a made part its own row below.
            var forms = new java.util.LinkedHashSet<>(List.of("ingot", "scrap", "swarf", "dust", "crystal"));
            material.items(id).keySet().stream().filter(f -> {
                var type = io.github.soundgoodizerfan.feedback.registry.FormItems.types().get(f);
                return type != null && !type.part() && !type.bearing() && !type.roasted() && !f.startsWith("raw") && !f.endsWith("ore");
            }).forEach(forms::add);
            for (String form : forms) {
                var item = material.items(id).get(form);
                if (item == null && !(form.equals("crystal") && material.get(MaterialFacets.ACCEPTS).containsKey(form))
                        || item != null && authored.takesAlone(new ItemStack(item)))
                    continue;
                // By material and form, not by our item: another mod's ingot tagged c:ingots/<material> melts as ours does.
                out.add(new ThermalProcess(List.of(new MaterialIngredient(Optional.of(form), Optional.empty(), Optional.empty(),
                        Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, Optional.of(id), List.of()).toVanilla()),
                        melt.get(), melt.get(), new Tu(Float.MAX_VALUE), meltHold(form), new TuRate(Float.MAX_VALUE), ItemStack.EMPTY,
                        new Tu(Float.MAX_VALUE), ItemStack.EMPTY,
                        new net.neoforged.neoforge.fluids.FluidStack(fluid.get(), melted(form)),
                        false));
            }
            // A whole made part melts back too: the vessel takes the volume the part holds (ThermalVesselCore) less PART_REMELT_LOSS.
            List<String> partForms = material.items(id).keySet().stream()
                    .filter(f -> io.github.soundgoodizerfan.feedback.registry.FormItems.types().get(f) != null
                            && io.github.soundgoodizerfan.feedback.registry.FormItems.types().get(f).part()).toList();
            if (!partForms.isEmpty())
                out.add(new ThermalProcess(List.of(
                        new MaterialIngredient(Optional.empty(), Optional.empty(), Optional.empty(), Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                                Optional.of(id), partForms).toVanilla()),
                        melt.get(), melt.get(), new Tu(Float.MAX_VALUE), meltHold("ingot"), new TuRate(Float.MAX_VALUE), ItemStack.EMPTY,
                        new Tu(Float.MAX_VALUE), ItemStack.EMPTY,
                        new net.neoforged.neoforge.fluids.FluidStack(fluid.get(), Math.round(FormType.DEFAULT_MB
                                * (1f - io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.PART_REMELT_LOSS))),
                        false));
        });
        return out;
    }

    /** The mB one item of {@code form} pours when melted: its volume, less the share swarf loses to oxide. */
    private static int melted(String form) {
        int mb = io.github.soundgoodizerfan.feedback.registry.FormItems.volume(form);
        return form.equals("swarf") ? Math.round(mb * (1f - io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning.SWARF_REMELT_LOSS)) : mb;
    }

    /**
     * The hold of a derived melt of one piece of {@code form}: {@link ProcessTuning#MELT_HOLD_TPU} for an ingot's volume, in proportion to the
     * piece's volume, shortened by the form's grain exactly as any form-agnostic row is ({@link FormType#holdFactor}): a block
     * takes nine ingots' time, a dust a fraction of one. At least one TPu, so a melt always takes a tick in the band.
     */
    static float meltHold(String form) {
        var type = io.github.soundgoodizerfan.feedback.registry.FormItems.types().get(form);
        float grain = type == null ? 1f : type.grain();
        float volume = io.github.soundgoodizerfan.feedback.registry.FormItems.volume(form) / (float) FormType.DEFAULT_MB;
        return Math.max(1f, ProcessTuning.MELT_HOLD_TPU * volume * FormType.holdFactor(grain));
    }

    /** What the client's recipe browser is sent: the rows of {@link #entries()} and the phase rows. */
    public List<ThermalProcess> syncEntries() {
        List<ThermalProcess> all = new ArrayList<>(entries());
        all.addAll(phaseRows);
        all.addAll(quenchRows);
        all.addAll(dipRows);
        all.addAll(electrolysisRows);
        CastingTable.get().entries().forEach(c -> all.add(ThermalProcess.freezing(c)));
        return all;
    }

    /**
     * The one-input row {@code stack} runs on its own in a vessel at {@code temperature}: an authored row if any takes it, else the cooking
     * recipes of the recipe manager as rows ({@link VanillaFallback#rowsFor}). Of several, the one this heat suits best, the shorter hold on a tie.
     */
    public Optional<ThermalProcess> findSingle(net.minecraft.world.level.Level level, ItemStack stack, Tu temperature, boolean airless) {
        if (stack.isEmpty())
            return Optional.empty();
        ThermalProcess best = null;
        float bestSuit = -1f;
        entries();
        // Candidates in original row order, so ties keep the first row exactly as a full scan does.
        var candidates = index.candidates(List.of(stack));
        for (int i = candidates.nextSetBit(0); i >= 0; i = candidates.nextSetBit(i + 1)) {
            ThermalProcess row = index.rows.get(i);
            if (row.inputs().size() == 1 && !row.isReaction() && (airless || !row.airless()) && row.inputs().get(0).test(stack)) {
                float suit = row.suitability(temperature);
                // On a tie (two bands of one input, both silent at this heat) the row whose band begins nearest below the heat rules,
                // so a batch hotter than a lower row's band is held by the row above it, never spoiled by the one below.
                if (best == null || suit > bestSuit || suit == bestSuit && row.minTemperature().value() <= temperature.value()
                        && row.minTemperature().value() > best.minTemperature().value()) {
                    best = row;
                    bestSuit = suit;
                }
            }
        }
        if (best != null)
            return Optional.of(best);
        for (ThermalProcess row : VanillaFallback.rowsFor(level, stack)) {
            float suit = row.suitability(temperature);
            if (best == null || suit > bestSuit || suit == bestSuit && row.requiredTpu() < best.requiredTpu()) {
                best = row;
                bestSuit = suit;
            }
        }
        return Optional.ofNullable(best);
    }

    /** Every electrolysis: current through a liquid. */
    public List<Electrolysis> electrolyses() {
        entries();
        return electrolyses;
    }

    /** The row that splits {@code liquid}, if any. */
    public Optional<Electrolysis> electrolysisOf(net.neoforged.neoforge.fluids.FluidStack liquid) {
        entries();
        return liquid.isEmpty() ? Optional.empty() : electrolyses.stream().filter(e -> e.splits(liquid)).findFirst();
    }

    /** Every dip: an item meeting a bath. */
    public List<Dip> dips() {
        return dips;
    }

    /** The imbue entry that lets {@code held} soak in a potion, if any. */
    public Optional<Dip> findImbue(ItemStack held) {
        return held.isEmpty() ? Optional.empty() : dips.stream().filter(d -> d.imbue().isPresent() && d.input().test(held)).findFirst();
    }

    /** The dip {@code held} takes in a bath of {@code fluid} at {@code vesselTemperature}, if any. */
    public Optional<Dip> findDip(net.neoforged.neoforge.fluids.FluidStack fluid, ItemStack held, Tu vesselTemperature) {
        if (fluid.isEmpty() || held.isEmpty())
            return Optional.empty();
        return dips.stream().filter(entry -> entry.matches(fluid, held, vesselTemperature)).findFirst();
    }

    /** The quench an item at its current heat takes in water, if any: it must be at or above the row's {@code min_temperature}. */
    public Optional<ThermalProcess> findQuench(ItemStack stack) {
        return findQuench(stack, null);
    }

    /** The quench {@code stack} takes in {@code medium} (a fluid id; null is water). */
    public Optional<ThermalProcess> findQuench(ItemStack stack, net.minecraft.resources.ResourceLocation medium) {
        for (ThermalProcess row : quenchRows)
            if (java.util.Objects.equals(row.medium().orElse(null), medium) && row.inputs().stream().anyMatch(i -> i.test(stack)))
                return Optional.of(row);
        return Optional.empty();
    }

    /** Every phase row: a liquid boiling to its gas at the row's boiling point, the gas condensing back. */
    public List<PhaseChange> phases() {
        return phases;
    }

    /** What {@code liquid} boils into, if anything. */
    public Optional<PhaseChange> boiling(net.neoforged.neoforge.fluids.FluidStack liquid) {
        return liquid.isEmpty() ? Optional.empty() : phases.stream().filter(e -> e.boils(liquid)).findFirst();
    }

    /** What {@code gas} condenses into, if anything. */
    public Optional<PhaseChange> condensing(net.neoforged.neoforge.fluids.FluidStack gas) {
        return gas.isEmpty() ? Optional.empty() : phases.stream().filter(e -> e.condenses(gas)).findFirst();
    }

    /** Every reaction row (spec 7): the ones a reactor reads and a crucible never does. */
    public List<ThermalProcess> reactions() {
        return entries().stream().filter(ThermalProcess::isReaction).toList();
    }

    /** The process these contents satisfy, if any. */
    public Optional<ThermalProcess> find(List<ItemStack> contents, boolean airless) {
        int held = 0;
        for (ItemStack stack : contents)
            if (!stack.isEmpty())
                held++;
        // Rows are ordered most inputs first, and a row cannot match with more inputs than there are stacks: skip those without the backtracking search.
        entries();
        // Only rows whose first input can take some content, in the original row order: the same first match as scanning every row.
        var candidates = index.candidates(contents);
        for (int i = candidates.nextSetBit(0); i >= 0; i = candidates.nextSetBit(i + 1)) {
            ThermalProcess entry = index.rows.get(i);
            if (entry.inputs().size() <= held && !entry.isReaction() && (airless || !entry.airless()) && match(entry.inputs(), contents) != null)
                return Optional.of(entry);
        }
        return Optional.empty();
    }

    /**
     * Rows by the items their first input names. An ingredient that is not a plain item list (a custom one: material forms, component tests)
     * and a row with no inputs are kept in {@code always} and tried for every stack, so the index only ever skips rows that cannot match.
     */
    private static final class Index {
        final List<ThermalProcess> rows;
        final Map<net.minecraft.world.item.Item, int[]> byItem = new java.util.HashMap<>();
        final int[] always;

        Index(List<ThermalProcess> rows) {
            this.rows = rows;
            Map<net.minecraft.world.item.Item, it.unimi.dsi.fastutil.ints.IntArrayList> keyed = new java.util.HashMap<>();
            it.unimi.dsi.fastutil.ints.IntArrayList free = new it.unimi.dsi.fastutil.ints.IntArrayList();
            for (int i = 0; i < rows.size(); i++) {
                var inputs = rows.get(i).inputs();
                if (inputs.isEmpty() || inputs.get(0).isCustom()) {
                    free.add(i);
                    continue;
                }
                java.util.Set<net.minecraft.world.item.Item> seen = new java.util.HashSet<>();
                for (ItemStack stack : inputs.get(0).getItems())
                    if (seen.add(stack.getItem()))
                        keyed.computeIfAbsent(stack.getItem(), k -> new it.unimi.dsi.fastutil.ints.IntArrayList()).add(i);
            }
            keyed.forEach((item, list) -> byItem.put(item, list.toIntArray()));
            always = free.toIntArray();
        }

        /** Row indices that might take one of {@code stacks}, as a set so iteration is in row order. */
        java.util.BitSet candidates(List<ItemStack> stacks) {
            java.util.BitSet out = new java.util.BitSet(rows.size());
            for (int i : always)
                out.set(i);
            for (ItemStack stack : stacks) {
                int[] hit = stack.isEmpty() ? null : byItem.get(stack.getItem());
                if (hit != null)
                    for (int i : hit)
                        out.set(i);
            }
            return out;
        }

        /** Whether some one-input row takes {@code stack} on its own. */
        boolean takesAlone(ItemStack stack) {
            var candidates = candidates(List.of(stack));
            for (int i = candidates.nextSetBit(0); i >= 0; i = candidates.nextSetBit(i + 1))
                if (rows.get(i).inputs().size() == 1 && rows.get(i).inputs().get(0).test(stack))
                    return true;
            return false;
        }
    }

    /**
     * Which slot satisfies which input, or null if the contents do not satisfy it.
     *
     * <h3>Why this backtracks rather than matching greedily</h3>
     * Greedy is correct for the slice -- iron and charcoal share no tag -- and wrong the first
     * time two inputs overlap, which is exactly the sort of thing a datapack author does without
     * warning. A process wanting "any ingot" and "any copper ingot" fed a copper ingot and an
     * iron one is solvable, and greedy solves it only if it happens to try them in the right
     * order. The search is over two or three items; correctness is free here and the bug would
     * not be.
     *
     * @return slot index per input, in the inputs' own order.
     */
    public static int[] match(List<Ingredient> inputs, List<ItemStack> contents) {
        int[] assignment = new int[inputs.size()];
        boolean[] taken = new boolean[contents.size()];
        return assign(inputs, contents, 0, assignment, taken) ? assignment : null;
    }

    private static boolean assign(List<Ingredient> inputs, List<ItemStack> contents, int index,
                                  int[] assignment, boolean[] taken) {
        if (index == inputs.size())
            return true;
        for (int slot = 0; slot < contents.size(); slot++) {
            if (taken[slot] || contents.get(slot).isEmpty() || !inputs.get(index).test(contents.get(slot)))
                continue;
            taken[slot] = true;
            assignment[index] = slot;
            if (assign(inputs, contents, index + 1, assignment, taken))
                return true;
            taken[slot] = false;
        }
        return false;
    }
}

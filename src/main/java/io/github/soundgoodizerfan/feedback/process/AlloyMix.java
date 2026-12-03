// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What a crucible actually holds -- possibly several molten metals at once, tracked only by how
 * much of each is present. Individual metals are never extractable; {@link #resolve} is the only
 * way out, and it hands back a single named fluid or nothing at all.
 *
 * <h2>Why the tank can go empty while full</h2>
 * A mix that satisfies no {@link Mixture} row is real molten metal sitting in the vessel -- it is
 * not lost -- but it is not anything with a name either, so {@link #resolve} reports empty and
 * nothing can be poured out until the ratio is corrected. Correcting it is dilution (user ruling,
 * 2026-10-23): melt more of the missing metal in. A crucible already full of a bad mix spills its
 * own mix in proportion to make room, so the correcting metal is never turned away. There is still
 * no partial extraction of one metal from a mix that dissolves in itself.
 * <p>
 * Metals that will not dissolve in each other ({@code molten.immiscible}) are the exception: a mix no
 * row names that holds such a pair settles by density into layers ({@link #layers}), and a draw takes
 * one layer.
 * <p>
 * Prior art: the "track several fluids by amount, resolve to one output fluid" shape is adapted
 * from TerraFirmaCraft's {@code FluidAlloy} (EUPL-1.2) -- see {@link Mixture.Range}'s doc for the
 * licence note this class shares with it.
 */
public final class AlloyMix {

    private final Map<Fluid, Integer> content = new LinkedHashMap<>();
    /** Solids suspended in the melt (a dispersed part of a {@link Mixture} row), by material, in mB: they never melt, never boil off, and leave with the melt. */
    private final Map<ResourceLocation, Integer> solids = new LinkedHashMap<>();

    public void addSolid(ResourceLocation material, int amount) {
        if (amount > 0)
            solids.merge(material, amount, Integer::sum);
    }

    public Map<ResourceLocation, Integer> solids() {
        return solids;
    }

    /** Shrinks the solids from {@code from} mB in all to {@code to}, each in proportion, the leftover mB to the biggest fractional parts. */
    private void shrinkSolids(int from, int to) {
        if (from <= 0)
            return;
        List<Map.Entry<ResourceLocation, Integer>> entries = new ArrayList<>(solids.entrySet());
        double[] exact = new double[entries.size()];
        int assigned = 0;
        for (int i = 0; i < exact.length; i++) {
            exact[i] = entries.get(i).getValue() * (double) to / from;
            assigned += (int) exact[i];
        }
        Integer[] order = new Integer[exact.length];
        for (int i = 0; i < order.length; i++)
            order[i] = i;
        Arrays.sort(order, Comparator.comparingDouble(i -> -(exact[i] - Math.floor(exact[i]))));
        for (int i = 0; i < exact.length; i++)
            entries.get(i).setValue((int) exact[i]);
        for (int k = 0; k < to - assigned; k++)
            entries.get(order[k]).setValue(entries.get(order[k]).getValue() + 1);
        solids.values().removeIf(value -> value <= 0);
    }

    public void add(Fluid fluid, int amount) {
        if (fluid == Fluids.EMPTY || amount <= 0)
            return;
        content.merge(fluid, amount, Integer::sum);
    }

    /** Takes up to {@code amount} of one fluid out of the mix (it boiled off); returns what was taken. */
    public int take(Fluid fluid, int amount) {
        int held = content.getOrDefault(fluid, 0);
        int taken = Math.min(held, amount);
        if (taken <= 0)
            return 0;
        if (taken == held) {
            content.remove(fluid);
            if (content.isEmpty())
                solids.clear();
        } else
            content.put(fluid, held - taken);
        return taken;
    }

    public int amount() {
        int total = 0;
        for (int value : content.values())
            total += value;
        for (int value : solids.values())
            total += value;
        return total;
    }

    private int fluidAmount() {
        int total = 0;
        for (int value : content.values())
            total += value;
        return total;
    }

    public float fraction(Fluid fluid) {
        int total = amount();
        return total <= 0 ? 0f : content.getOrDefault(fluid, 0) / (float) total;
    }

    /**
     * Something drained {@code amount} out of {@link #resolve}'s single named fluid. There is no
     * such thing as draining "just the tin," so every metal present shrinks by the same
     * proportion, keeping the ratio -- and therefore what {@link #resolve} reports next -- stable.
     */
    public void remove(int removedAmount) {
        int total = amount();
        if (removedAmount <= 0 || total <= 0)
            return;
        if (removedAmount >= total) {
            content.clear();
            solids.clear();
            return;
        }
        // The suspended solids leave in proportion with the melt that carries them.
        if (!solids.isEmpty()) {
            int fluids = fluidAmount();
            int solidTotal = total - fluids;
            int fromSolids = Math.round(removedAmount * solidTotal / (float) total);
            shrinkSolids(solidTotal, solidTotal - fromSolids);
            removedAmount -= fromSolids;
            total = fluids;
            if (removedAmount <= 0)
                return;
            if (removedAmount >= total) {
                content.clear();
                solids.clear();
                return;
            }
        }
        // Largest remainder: floor every share, then hand the leftover mB to the metals with the
        // biggest fractional parts. Rounding each share on its own creates or destroys metal and
        // walks the ratio out of its window over repeated draws.
        int remaining = total - removedAmount;
        List<Map.Entry<Fluid, Integer>> entries = new ArrayList<>(content.entrySet());
        double[] exact = new double[entries.size()];
        int assigned = 0;
        for (int i = 0; i < exact.length; i++) {
            exact[i] = entries.get(i).getValue() * (double) remaining / total;
            assigned += (int) exact[i];
        }
        Integer[] order = new Integer[exact.length];
        for (int i = 0; i < order.length; i++)
            order[i] = i;
        Arrays.sort(order, Comparator.comparingDouble(i -> -(exact[i] - Math.floor(exact[i]))));
        for (int i = 0; i < exact.length; i++)
            entries.get(i).setValue((int) exact[i]);
        for (int k = 0; k < remaining - assigned; k++)
            entries.get(order[k]).setValue(entries.get(order[k]).getValue() + 1);
        content.values().removeIf(value -> value <= 0);
    }

    public Map<Fluid, Integer> content() {
        return content;
    }

    /**
     * What the tank should currently show: the matched alloy if the ratio resolves to one, the
     * single metal itself if only one has ever been poured in (so an ordinary, non-alloyed melt
     * behaves exactly as it did before this class existed), or empty.
     */
    public FluidStack resolve() {
        return resolve(false);
    }

    /** As {@link #resolve()}; {@code freeFall} says nothing sinks where the vessel stands, so a row that only holds in free fall may match. */
    public FluidStack resolve(boolean freeFall) {
        int total = amount();
        if (total <= 0)
            return FluidStack.EMPTY;
        if (content.size() == 1 && solids.isEmpty()) {
            Map.Entry<Fluid, Integer> only = content.entrySet().iterator().next();
            return new FluidStack(only.getKey(), only.getValue());
        }
        Map<ResourceLocation, Integer> byMaterial = new HashMap<>();
        var materials = MaterialTable.get().materials();
        for (var e : content.entrySet()) {
            var material = Mixture.fluidMaterial(materials, e.getKey());
            if (material.isEmpty())
                return FluidStack.EMPTY;
            byMaterial.merge(material.get(), e.getValue(), Integer::sum);
        }
        solids.forEach((id, mb) -> byMaterial.merge(id, mb, Integer::sum));
        for (Mixture row : MixtureTable.get().entries())
            if (row.hasFluidResult() && (freeFall || !row.freeFall()) && row.matchesAmounts(byMaterial))
                return new FluidStack(row.resultFluid().getFluid(), total);
        return FluidStack.EMPTY;
    }

    /** One settled layer: what it pours as (empty if no row names it), its volume, and what is in it. */
    public record Layer(FluidStack fluid, AlloyMix part) {
        public int amount() {
            return part.amount();
        }
    }

    /**
     * The melt as it stands, bottom (densest) first. One layer unless no row names the whole, something can sink, and some pair in it is
     * immiscible. Each metal, largest share first, joins the first layer holding nothing it refuses; suspended solids stay with the
     * largest layer.
     */
    public List<Layer> layers(boolean freeFall) {
        if (amount() <= 0)
            return List.of();
        FluidStack whole = resolve(freeFall);
        if (freeFall || !whole.isEmpty() || content.size() < 2)
            return List.of(new Layer(whole, this));
        var materials = MaterialTable.get().materials();
        List<Map.Entry<Fluid, Integer>> sorted = new ArrayList<>(content.entrySet());
        sorted.sort(Comparator.comparingInt((Map.Entry<Fluid, Integer> e) -> -e.getValue()));
        List<AlloyMix> parts = new ArrayList<>();
        List<List<ResourceLocation>> held = new ArrayList<>();
        for (var e : sorted) {
            var id = Mixture.fluidMaterial(materials, e.getKey());
            if (id.isEmpty())
                return List.of(new Layer(whole, this));
            int into = 0;
            while (into < parts.size() && held.get(into).stream().anyMatch(other -> refuses(materials, id.get(), other)))
                into++;
            if (into == parts.size()) {
                parts.add(new AlloyMix());
                held.add(new ArrayList<>());
            }
            parts.get(into).add(e.getKey(), e.getValue());
            held.get(into).add(id.get());
        }
        if (parts.size() < 2)
            return List.of(new Layer(whole, this));
        solids.forEach(parts.get(0)::addSolid);
        parts.sort(Comparator.comparingDouble((AlloyMix p) -> -p.density(materials)));
        return parts.stream().map(p -> new Layer(p.resolve(false), p)).toList();
    }

    private static boolean refuses(Map<ResourceLocation, Material> materials, ResourceLocation a, ResourceLocation b) {
        Material first = materials.get(a), second = materials.get(b);
        return first != null && first.molten().immiscible().contains(b) || second != null && second.molten().immiscible().contains(a);
    }

    private double density(Map<ResourceLocation, Material> materials) {
        double mass = 0;
        for (var e : content.entrySet()) {
            Material m = Mixture.fluidMaterial(materials, e.getKey()).map(materials::get).orElse(null);
            if (m != null)
                mass += e.getValue() * (double) m.molten().density().orElse(m.density()).muPerMb();
        }
        return mass / Math.max(1, fluidAmount());
    }

    /** What an open pour takes: the top layer. */
    public FluidStack top(boolean freeFall) {
        List<Layer> layers = layers(freeFall);
        if (layers.isEmpty())
            return FluidStack.EMPTY;
        Layer top = layers.get(layers.size() - 1);
        return top.fluid().isEmpty() ? FluidStack.EMPTY : top.fluid().copyWithAmount(top.amount());
    }

    /** What an outlet {@code at} mB up from the floor takes: the layer standing there, the top one if the melt is lower than that. */
    public FluidStack at(int at, boolean freeFall) {
        int reached = 0;
        for (Layer layer : layers(freeFall)) {
            reached += layer.amount();
            if (at < reached)
                return layer.fluid().isEmpty() ? FluidStack.EMPTY : layer.fluid().copyWithAmount(layer.amount());
        }
        return top(freeFall);
    }

    /** Something drew {@code amount} of {@code drawn}: it leaves the layer that pours as that, or the whole melt if it is not layered. */
    public void remove(Fluid drawn, int amount, boolean freeFall) {
        List<Layer> layers = layers(freeFall);
        if (layers.size() > 1)
            for (Layer layer : layers)
                if (layer.fluid().getFluid() == drawn) {
                    AlloyMix part = layer.part();
                    List<Fluid> metals = new ArrayList<>(part.content.keySet());
                    List<ResourceLocation> grit = new ArrayList<>(part.solids.keySet());
                    part.remove(amount);
                    metals.forEach(f -> {
                        if (part.content.containsKey(f))
                            content.put(f, part.content.get(f));
                        else
                            content.remove(f);
                    });
                    grit.forEach(id -> {
                        if (part.solids.containsKey(id))
                            solids.put(id, part.solids.get(id));
                        else
                            solids.remove(id);
                    });
                    return;
                }
        remove(amount);
    }

    public void writeNbt(CompoundTag tag) {
        ListTag list = new ListTag();
        content.forEach((fluid, amount) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Fluid", BuiltInRegistries.FLUID.getKey(fluid).toString());
            entry.putInt("Amount", amount);
            list.add(entry);
        });
        tag.put("Alloy", list);
        ListTag grit = new ListTag();
        solids.forEach((id, mb) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Material", id.toString());
            entry.putInt("Amount", mb);
            grit.add(entry);
        });
        tag.put("Solids", grit);
    }

    public void readNbt(CompoundTag tag) {
        content.clear();
        solids.clear();
        ListTag grit = tag.getList("Solids", Tag.TAG_COMPOUND);
        for (int i = 0; i < grit.size(); i++)
            addSolid(ResourceLocation.parse(grit.getCompound(i).getString("Material")), grit.getCompound(i).getInt("Amount"));
        if (!tag.contains("Alloy"))
            return;
        ListTag list = tag.getList("Alloy", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            Fluid fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(entry.getString("Fluid")));
            int amount = entry.getInt("Amount");
            if (fluid != Fluids.EMPTY && amount > 0)
                content.put(fluid, amount);
        }
    }
}

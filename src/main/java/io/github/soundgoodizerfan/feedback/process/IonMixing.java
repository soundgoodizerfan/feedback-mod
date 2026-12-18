// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Where fluids meet, the ion grid runs: the stock acids, bases and solutions held in a vessel's tanks are summed into one {@link IonLedger}
 * (a stock fluid of a pair puts one unit of each ion per mB in; water and any other pair too weak to stay ionic is the solvent and puts none), the
 * grid settles it, and what it makes is handed back as fluid stacks and dust items. Only a mix that actually reacts is touched: two acids stirred
 * together are left alone.
 */
public final class IonMixing {

    private IonMixing() {}

    public static final ResourceLocation SOLUTION = Feedback.id("solution");

    /** What a mix became: everything the tanks held is replaced by {@code fluids} and {@code items}. */
    public record Plan(List<FluidStack> fluids, List<ItemStack> items) {}

    /**
     * @param held       the stacks of the tanks that take part (the caller picks those {@link IonTable#isIonic}).
     * @param tu         the temperature they are at.
     * @return what the mix turns into, or empty when nothing in it reacts (or fewer than two things met and it is not a boiling solution).
     */
    public static Optional<Plan> mix(List<FluidStack> held, float tu) {
        return mix(held, tu, false);
    }

    /** Two solutions poured into one vessel always become one: the same sum as {@link #mix}, but a mix that reacts with nothing is the combined solution. */
    public static Optional<Plan> merge(List<FluidStack> held, float tu) {
        return mix(held, tu, true);
    }

    private static Optional<Plan> mix(List<FluidStack> held, float tu, boolean always) {
        IonTable table = IonTable.get();
        if (held.isEmpty() || table.cations().isEmpty())
            return Optional.empty();
        IonLedger ledger = IonLedger.EMPTY;
        int volume = 0;
        boolean solution = false;
        for (FluidStack stack : held) {
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(stack.getFluid());
            volume += stack.getAmount();
            if (id.equals(SOLUTION)) {
                solution = true;
                ledger = ledger.plus(scaled(stack));
            } else {
                var pair = table.pairOf(id);
                if (pair.isPresent() && !IonGrid.molecular(pair.get()))
                    ledger = ledger.with(pair.get().cation().id(), stack.getAmount()).with(pair.get().anion().id(), stack.getAmount());
            }
        }
        if (held.size() < 2 && !(solution && tu >= IonGrid.BOIL_TU))
            return Optional.empty();
        IonGrid.Result r = IonGrid.settle(table, ledger, tu);
        if (!r.changed()) {
            if (!always)
                return Optional.empty();
            return Optional.of(new Plan(List.of(remaining(table, ledger, volume)), List.of()));
        }
        List<FluidStack> fluids = new ArrayList<>();
        int solvent = volume;
        for (var e : r.fluids().entrySet()) {
            if (table.pairOf(e.getKey()).map(IonGrid::molecular).orElse(false))
                solvent += e.getValue();
            else
                fluids.add(new FluidStack(BuiltInRegistries.FLUID.get(e.getKey()), e.getValue()));
        }
        fluids.add(remaining(table, r.left(), solvent));
        List<ItemStack> items = new ArrayList<>();
        r.solids().forEach((pair, count) -> BuiltInRegistries.ITEM.getOptional(
                io.github.soundgoodizerfan.feedback.registry.FormItems.itemId(SaltMaterials.saltId(pair.cation(), pair.anion()), "dust"))
                .ifPresent(item -> items.add(new ItemStack(item, count))));
        fluids.removeIf(FluidStack::isEmpty);
        return Optional.of(new Plan(fluids, items));
    }

    /** The ions in a stack: its ledger is per {@link #PER_MB} mB of solution, so a drained part of a stack carries its share. */
    private static IonLedger scaled(FluidStack stack) {
        IonLedger held = stack.getOrDefault(FDataComponents.SOLUTION.get(), IonLedger.EMPTY);
        IonLedger out = IonLedger.EMPTY;
        for (var e : held.ions().entrySet())
            out = out.with(e.getKey(), Math.round((long) e.getValue() * stack.getAmount() / (float) PER_MB));
        return out;
    }

    /** The mB of solution a stack's ledger is written per. */
    public static final int PER_MB = 1000;
    /** Each ion's share of a solution is held to the nearest 10 mB per 1000, so two near-equal solutions are equal and stack and merge. */
    public static final int COARSE_MB = 10;

    /** The liquid left once the ions that fell out are gone: plain water, the stock fluid of the one pair left, or a solution carrying the ledger. */
    private static FluidStack remaining(IonTable table, IonLedger left, int volume) {
        if (left.isEmpty())
            return new FluidStack(net.minecraft.world.level.material.Fluids.WATER, volume);
        var ions = new ArrayList<>(left.ions().keySet());
        if (ions.size() == 2) {
            Ion first = table.find(ions.get(0)).orElse(null);
            Ion second = table.find(ions.get(1)).orElse(null);
            if (first != null && second != null && left.of(first.id()) == left.of(second.id())) {
                Ion c = first.isCation() ? first : second;
                Ion a = first.isCation() ? second : first;
                if (c.isCation() && a.anion().isPresent()) {
                    var stock = table.fluidOf(c, a);
                    if (stock.isPresent())
                        return new FluidStack(BuiltInRegistries.FLUID.get(stock.get()), volume);
                }
            }
        }
        FluidStack out = new FluidStack(BuiltInRegistries.FLUID.get(SOLUTION), volume);
        IonLedger per = IonLedger.EMPTY;
        for (var e : left.ions().entrySet())
            per = per.with(e.getKey(), Math.max(COARSE_MB, Math.round((long) e.getValue() * PER_MB / (float) volume / COARSE_MB) * COARSE_MB));
        out.set(FDataComponents.SOLUTION.get(), per);
        return out;
    }
}

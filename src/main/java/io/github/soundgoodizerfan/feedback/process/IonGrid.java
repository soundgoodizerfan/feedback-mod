// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.process;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;

/**
 * The ion grid: what a dissolved set of ions does, from the ion files and nothing else. No stoichiometry (one unit of cation and one of anion
 * make one unit of salt; nothing is balanced); conditions (here temperature) decide the product.
 * <ul>
 * <li>Neutralisation and weak acids: a hydrogen salt of an anion too weak to stay an acid (water, carbonic acid) leaves as its oxide fluid and
 * the anion's gases.
 * <li>Precipitation: a pair that does not dissolve ({@link #dissolves}) drops out as whole dust items of its salt.
 * <li>Acid on salt: hot enough, a strong acid drives a weaker one out of its salt, as that acid's stock fluid.
 * <li>Evaporation: boiled down, every remaining dissolved salt crystallises.
 * </ul>
 */
public final class IonGrid {

    /** The least solubility score (cation half plus anion half) at which a pair stays dissolved. */
    public static final float SOLUBLE_LINE = 4f;
    /** An anion whose acid strength is under this does not hold its hydrogen as an acid: water, carbonic acid. */
    public static final float WEAK_LINE = 0.2f;
    /** Tu a solution boils at: a strong acid drives out a weaker one, and what is left crystallises. */
    public static final float BOIL_TU = 100f;
    /** mB of a dissolved pair that crystallises as one dust item. */
    public static final int DUST_MB = 250;

    private IonGrid() {}

    /** Whether the pair stays dissolved: the score clears the line unless the anion drops out with one of the cation's tags. */
    public static boolean dissolves(Ion cation, Ion anion) {
        var a = anion.anion().orElseThrow();
        for (String tag : a.dropsOutWith())
            if (cation.tags().contains(tag))
                return false;
        return cation.solubility() + anion.solubility() >= SOLUBLE_LINE;
    }

    /** Whether the hydrogen salt of {@code anion} is no acid at all (it leaves as oxide and gases). */
    public static boolean weak(Ion anion) {
        return anion.anion().orElseThrow().acidStrength() < WEAK_LINE;
    }

    /** Whether a pair is a molecule and no two ions: hydrogen with an anion too weak to stay an acid (water). */
    public static boolean molecular(IonTable.Pair pair) {
        return isHydrogen(pair.cation()) && weak(pair.anion());
    }

    /** Whether a cation is the hydrogen of the grid: its oxide is a fluid. */
    public static boolean isHydrogen(Ion cation) {
        return cation.cation().map(c -> c.oxideFluid().isPresent()).orElse(false);
    }

    /**
     * What came of a settle.
     *
     * @param left   the ions still dissolved.
     * @param solids whole dust items by pair that dropped out.
     * @param fluids millibuckets by fluid that left (water, gases, a displaced acid).
     */
    public record Result(IonLedger left, Map<IonTable.Pair, Integer> solids, Map<ResourceLocation, Integer> fluids, boolean changed) {}

    /** Settle {@code ledger} at {@code tu}. */
    public static Result settle(IonTable table, IonLedger ledger, float tu) {
        Map<IonTable.Pair, Integer> solids = new LinkedHashMap<>();
        Map<ResourceLocation, Integer> fluids = new LinkedHashMap<>();
        IonLedger now = ledger;
        boolean changed = false;
        // Weak acids first: hydrogen with a weak anion is a molecule, not two ions.
        for (Ion h : table.cations()) {
            if (!isHydrogen(h))
                continue;
            for (Ion a : table.anions()) {
                if (!weak(a))
                    continue;
                int n = Math.min(now.of(h.id()), now.of(a.id()));
                if (n <= 0)
                    continue;
                now = now.with(h.id(), -n).with(a.id(), -n);
                fluids.merge(h.cation().get().oxideFluid().get(), n, Integer::sum);
                for (Ion.Gas gas : a.anion().get().decomposesTo())
                    fluids.merge(gas.fluid(), n * gas.mb() / 100, Integer::sum);
                changed = true;
            }
        }
        // A strong acid drives a weaker acid out of its salt when it is hot, as the weaker acid's stock fluid.
        if (tu >= BOIL_TU)
            for (Ion h : table.cations()) {
                if (!isHydrogen(h))
                    continue;
                for (Ion weaker : table.anions()) {
                    var fluid = table.fluidOf(h, weaker);
                    if (fluid.isEmpty() || weak(weaker))
                        continue;
                    boolean stronger = table.anions().stream().anyMatch(s -> s != weaker && ledger.of(s.id()) > 0
                            && s.anion().get().acidStrength() > weaker.anion().get().acidStrength());
                    // only a cation that is not hydrogen holds the weaker anion as a salt
                    boolean salted = table.cations().stream().anyMatch(c -> !isHydrogen(c) && ledger.of(c.id()) > 0);
                    int n = Math.min(now.of(h.id()), now.of(weaker.id()));
                    if (n > 0 && stronger && salted) {
                        now = now.with(h.id(), -n).with(weaker.id(), -n);
                        fluids.merge(fluid.get(), n, Integer::sum);
                        changed = true;
                    }
                }
            }
        // Whatever does not dissolve drops out; a boiled solution gives up every salt that is not an acid.
        for (Ion c : table.cations()) {
            if (isHydrogen(c))
                continue;
            for (Ion a : table.anions()) {
                boolean boiled = tu >= BOIL_TU;
                if (dissolves(c, a) && !boiled)
                    continue;
                int items = Math.min(now.of(c.id()), now.of(a.id())) / DUST_MB;
                if (items <= 0)
                    continue;
                now = now.with(c.id(), -items * DUST_MB).with(a.id(), -items * DUST_MB);
                solids.merge(new IonTable.Pair(c, a), items, Integer::sum);
                changed = true;
            }
        }
        return new Result(now, solids, fluids, changed);
    }


    /** The colour a ledger tints a solution: its cations' colours, by amount; pale when only hydrogen and water are in it. */
    public static int colour(IonTable table, IonLedger ledger) {
        long r = 0, g = 0, b = 0, total = 0;
        for (Ion c : table.cations()) {
            int mb = ledger.of(c.id());
            if (mb <= 0 || isHydrogen(c))
                continue;
            r += (long) mb * (c.colour() >> 16 & 0xFF);
            g += (long) mb * (c.colour() >> 8 & 0xFF);
            b += (long) mb * (c.colour() & 0xFF);
            total += mb;
        }
        if (total == 0)
            return 0xDDE8F0;
        return (int) (r / total) << 16 | (int) (g / total) << 8 | (int) (b / total);
    }

    /** Every pair of the grid with whether it stays dissolved, for the solubility page. */
    public static List<Map.Entry<IonTable.Pair, Boolean>> grid(IonTable table) {
        List<Map.Entry<IonTable.Pair, Boolean>> out = new ArrayList<>();
        for (IonTable.Pair p : table.pairs())
            out.add(Map.entry(p, dissolves(p.cation(), p.anion())));
        return out;
    }
}

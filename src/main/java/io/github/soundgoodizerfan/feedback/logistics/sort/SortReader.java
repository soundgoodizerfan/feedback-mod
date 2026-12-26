// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.logistics.sort;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.core.thermal.ItemHeat;
import io.github.soundgoodizerfan.feedback.logistics.LogisticsTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.part.ModularBackpack;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The one property reader. Belt modules, the tube loading station and any later separator ask it
 * what a stack is, by physical figure, resolved from the material table ({@code Material.find},
 * the path {@code Instruments} uses). It never reads an item id: a stack the table cannot place is
 * {@link Reading#unknown()}.
 * <p>
 * The material part of a reading is cached per item and dropped when the table reloads; heat and
 * mass are read fresh.
 */
public final class SortReader {

    private SortReader() {
    }

    private record Fixed(boolean unknown, boolean magnetic, float curie, float reflectivity, float density, float hardness,
                         float friction, Band kind, float unitMass, boolean brittle, boolean sticky, float tell) {
    }

    private static final Map<Item, Fixed> CACHE = new HashMap<>();
    private static int generation = -1;

    private static final Fixed NOTHING = new Fixed(true, false, Float.MAX_VALUE, 0.5f, 1f, 1f, 0.5f, Band.OTHER, 1f, false, false, 0f);

    /** Reads {@code stack} at the present moment (its carried heat is worked out against {@code level}). */
    public static Reading read(ItemStack stack, Level level) {
        if (generation != MaterialTable.generation()) {
            CACHE.clear();
            generation = MaterialTable.generation();
        }
        // A shaped part is told by its MadeOf, not its item, so it is never cached.
        Fixed f = stack.getItem() instanceof io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem
                ? fixed(stack) : CACHE.computeIfAbsent(stack.getItem(), i -> fixed(new ItemStack(i)));
        float temp = ItemHeat.get(stack, level).value();
        // An optical sorter sees the surface: a coat of metal shows its own reflectivity over as much of the piece as is still on it.
        float reflectivity = f.reflectivity;
        var coat = stack.get(FDataComponents.PLATING.get());
        if (coat != null) {
            Material plated = MaterialTable.get().materials().get(coat.metal());
            if (plated != null && plated.separation().reflectivity().isPresent())
                reflectivity += (plated.separation().reflectivity().get() - reflectivity) * coat.intact();
        }
        float unit = f.unitMass + io.github.soundgoodizerfan.feedback.logistics.store.RackStock.mass(stack);
        return new Reading(f.unknown, f.magnetic, f.curie, reflectivity, f.density, f.hardness, f.friction, f.kind, temp,
                unit * stack.getCount(), unit,f.brittle, f.sticky,
                stack.has(FDataComponents.PLATING.get()) ? f.tell * LogisticsTuning.KIND_COATED_TELL : f.tell);
    }

    /** The reading a material gives at room temperature, for a table that lists materials rather than stacks. */
    public static Reading of(Material m) {
        float hardness = m.hardness().value();
        return new Reading(false, m.separation().magnetic(), m.separation().curieTemperature().map(t -> t.value()).orElse(Float.MAX_VALUE),
                m.separation().reflectivity().orElse(0.5f), m.density().muPerMb(), hardness, ModularBake.friction(m), kindBand(m),
                0f, 1f, 1f, false, m.traits().contains(Material.Trait.STICKY), tell(m));
    }

    /** Mass in Mu of one item of {@code stack}'s kind. */
    public static float unitMass(ItemStack stack) {
        return io.github.soundgoodizerfan.feedback.logistics.store.Goods.unitMass(stack);
    }

    private static Fixed fixed(ItemStack stack) {
        float mass = ModularBackpack.massOf(stack.getItem());
        Optional<Material.Located> found = Material.find(MaterialTable.get().materials(), stack);
        if (found.isEmpty())
            return new Fixed(true, false, Float.MAX_VALUE, 0.5f, 1f, 1f, 0.5f, Band.OTHER, mass, false, false, 0f);
        Material m = found.get().material();
        float hardness = m.hardness().value();
        boolean brittle = m.mechanical().toughness().map(t -> t.value() < LogisticsTuning.FRAGILE_TOUGHNESS_SHARE * hardness).orElse(false);
        return new Fixed(false, m.separation().magnetic(), m.separation().curieTemperature().map(t -> t.value()).orElse(Float.MAX_VALUE),
                m.separation().reflectivity().orElse(0.5f), m.density().muPerMb(), hardness,
                ModularBake.friction(m), kindBand(m), mass, brittle, m.traits().contains(Material.Trait.STICKY), tell(m));
    }

    /**
     * How plainly a spark or flame test shows what this is (1 textbook). Metals show sparks, but a soft one gives none and an alloy
     * muddies them; organics char in a flame, unless nothing burns off them; polymers melt and char like organics; minerals do neither,
     * unless something in them burns (coal).
     */
    static float tell(Material m) {
        boolean burns = m.get(MaterialFacets.COMBUSTION).isPresent() || m.traits().contains(Material.Trait.FLAMMABLE);
        return switch (kindBand(m)) {
            case METALLIC -> m.hardness().value() < LogisticsTuning.HARDNESS_SOFT_BELOW ? 0f
                    : m.traits().contains(Material.Trait.ALLOY) ? LogisticsTuning.KIND_ALLOY_TELL : 1f;
            case ORGANIC -> burns ? 1f : LogisticsTuning.KIND_LOOKALIKE_TELL;
            case POLYMER -> LogisticsTuning.KIND_LOOKALIKE_TELL;
            default -> burns ? LogisticsTuning.KIND_LOOKALIKE_TELL : 1f;
        };
    }

    static Band kindBand(Material m) {
        Material.Kind k = m.kind().orElse(null);
        if (k == null)
            return Band.OTHER;
        return switch (k) {
            case METAL, METALLOID -> Band.METALLIC;
            case MINERAL, CRYSTAL, CERAMIC, GLASS -> Band.STONY;
            case GRANULAR -> Band.GRANULAR;
            case POLYMER -> Band.POLYMER;
            case ORGANIC, GRAIN, VEGETABLE, FRUIT, FUNGUS, ANIMAL, SEAFOOD, DOUGH, DISH, FLOWER, HERB -> Band.ORGANIC;
            default -> Band.OTHER;
        };
    }

    /** The band of {@code r} in the property of {@code like}, as the world holds it (no detector weakness). */
    public static Band bandOf(Reading r, SortProperty p) {
        return switch (p) {
            case MAGNETIC -> r.magnetic() && r.temperature() < r.curie() ? Band.PULLED : Band.IGNORED;
            case REFLECTIVITY -> r.reflectivity() < LogisticsTuning.REFLECT_DULL_BELOW ? Band.DULL
                    : r.reflectivity() >= LogisticsTuning.REFLECT_BRIGHT_FROM ? Band.BRIGHT : Band.MID_SHEEN;
            case DENSITY -> r.density() < LogisticsTuning.DENSITY_LIGHT_BELOW ? Band.LIGHT
                    : r.density() >= LogisticsTuning.DENSITY_HEAVY_FROM ? Band.HEAVY : Band.MID_DENSITY;
            case HARDNESS -> r.hardness() < LogisticsTuning.HARDNESS_SOFT_BELOW ? Band.SOFT
                    : r.hardness() >= LogisticsTuning.HARDNESS_HARD_FROM ? Band.HARD : Band.MID_HARD;
            case FRICTION -> r.friction() < LogisticsTuning.FRICTION_SLICK_BELOW ? Band.SLICK
                    : r.friction() >= LogisticsTuning.FRICTION_GRIPPY_FROM ? Band.GRIPPY : Band.MID_GRIP;
            case KIND -> r.kind();
            case TEMPERATURE -> r.temperature() >= LogisticsTuning.TEMP_HOT_FROM ? Band.HOT
                    : r.temperature() > io.github.soundgoodizerfan.feedback.core.thermal.ThermalTuning.WARM_TU.value() ? Band.WARM : Band.COLD;
            case SIZE -> r.mass() < LogisticsTuning.SIZE_SMALL_BELOW ? Band.SMALL
                    : r.mass() >= LogisticsTuning.SIZE_LARGE_FROM ? Band.LARGE : Band.MID_SIZE;
        };
    }
}

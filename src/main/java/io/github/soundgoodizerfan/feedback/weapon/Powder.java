// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.github.soundgoodizerfan.feedback.core.hazard.Combustion;
import io.github.soundgoodizerfan.feedback.core.unit.Pu;
import io.github.soundgoodizerfan.feedback.core.unit.Units;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What went into a powder, as two figures on its stack: the peak pressure of a charge and how fast it burns.
 * Worked out when the Mixer resolves a powder row, from the fuel's and the oxidiser's material figures and the
 * sulfur share; a powder with none (a mob drop, a crafted one) reads its material's own chamber figures.
 * <p>
 * Stacking: figures are quantised to quarter steps, so mixes that land in the same class are equal and stack.
 * The stock saltpetre, charcoal and tenth-sulfur mix lands exactly on the gunpowder material's own figures.
 */
public record Powder(Pu pressure, float burnRate) {

    public static final Codec<Powder> CODEC = RecordCodecBuilder.create(i -> i.group(
            Units.codec(Pu::new).fieldOf("pressure").forGetter(Powder::pressure),
            Codec.FLOAT.fieldOf("burn_rate").forGetter(Powder::burnRate)).apply(i, Powder::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Powder> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT.map(Pu::new, Pu::value), Powder::pressure, ByteBufCodecs.FLOAT, Powder::burnRate, Powder::new);

    /** The stock powder: the material whose file states its mix ({@code powder} facet) and whose chamber gives the figures. */
    public static Optional<Map.Entry<ResourceLocation, Material>> stock(Map<ResourceLocation, Material> materials) {
        return materials.entrySet().stream().filter(e -> e.getValue().get(MaterialFacets.POWDER).isPresent() && e.getValue().propellant().isPresent())
                .min(Map.Entry.comparingByKey()).map(e -> e);
    }

    /** The figures a mix of these parts burns as, or empty when it is not a fuel with an oxidiser. */
    public static Optional<Powder> of(List<Cartridge.Charge> parts, Map<ResourceLocation, Material> materials) {
        var found = stock(materials);
        if (found.isEmpty())
            return Optional.empty();
        var ref = found.get().getValue().get(MaterialFacets.POWDER).get();
        Material charcoal = materials.get(ref.fuel()), saltpetre = materials.get(ref.oxidiser());
        if (charcoal == null || saltpetre == null)
            return Optional.empty();
        Cartridge.Charge fuel = null, oxidiser = null;
        int total = 0;
        float promoted = 0f;
        for (var c : parts) {
            total += c.count();
            Material m = materials.get(c.material());
            if (m == null)
                continue;
            promoted += c.count() * m.get(MaterialFacets.BURN_PROMOTER).orElse(0f);
            switch (Combustion.role(m)) {
                case OXIDISER -> {
                    if (oxidiser == null || c.count() > oxidiser.count())
                        oxidiser = c;
                }
                case FUEL -> {
                    if (fuel == null || c.count() > fuel.count())
                        fuel = c;
                }
                default -> {
                }
            }
        }
        if (fuel == null || oxidiser == null || total <= 0)
            return nitro(parts, materials, total);
        var f = materials.get(fuel.material()).get(MaterialFacets.COMBUSTION).get();
        var o = materials.get(oxidiser.material()).get(MaterialFacets.COMBUSTION).get();
        var r = charcoal.get(MaterialFacets.COMBUSTION).get();
        var stock = found.get().getValue().propellant().get();
        // Hotter fuel gives more gas (strong); a long burner is slow. Both clamped so no fuel runs away.
        float strength = clamp(f.flameTemperature().get().value() / r.flameTemperature().get().value())
                * clamp(o.oxygenBalance() / saltpetre.get(MaterialFacets.COMBUSTION).get().oxygenBalance());
        float speed = clamp((float) Math.pow(r.burnTicks().get() / (float) f.burnTicks().get(), GunTuning.POWDER_SPEED_EXPONENT))
                * (1f + GunTuning.POWDER_PROMOTER_SPEED * (promoted / total - ref.promoterShare()));
        return Optional.of(new Powder(new Pu(quantise(stock.peakPressure().value() * strength)), quantise(stock.burnRate() * speed)));
    }

    /**
     * A nitrated fuel carries its own oxygen, so it needs no oxidiser: the mix burns as the nitro material's own chamber figures, thinned by the
     * share the rest of the drum takes ({@code feedback:group/nitro} on the material's dust, the same tag {@code Fuel.find} reads).
     */
    private static Optional<Powder> nitro(List<Cartridge.Charge> parts, Map<ResourceLocation, Material> materials, int total) {
        Cartridge.Charge best = null;
        for (var c : parts) {
            Material m = materials.get(c.material());
            var dust = m == null ? null : m.items(c.material()).get("dust");
            if (dust != null && m.propellant().isPresent() && dust.builtInRegistryHolder().is(NITRO) && (best == null || c.count() > best.count()))
                best = c;
        }
        if (best == null || total <= 0)
            return Optional.empty();
        float share = best.count() / (float) total;
        var chamber = materials.get(best.material()).propellant().get();
        return Optional.of(new Powder(new Pu(quantise(chamber.peakPressure().value() * share)), quantise(chamber.burnRate() * share)));
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> NITRO = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("feedback", "group/nitro"));

    /** Figures of a drum of stamped powders of one material: the mean over {@code n} charges, the stamps' sums given (unstamped charges counted by the caller). Quantised like any mix. */
    public static Powder mean(float pressureSum, float burnSum, float n) {
        return new Powder(new Pu(quantise(pressureSum / n)), quantise(burnSum / n));
    }

    private static float clamp(float x) {
        return Math.max(GunTuning.POWDER_FACTOR_MIN, Math.min(GunTuning.POWDER_FACTOR_MAX, x));
    }

    private static float quantise(float x) {
        return Math.max(GunTuning.POWDER_STEP, Math.round(x / GunTuning.POWDER_STEP) * GunTuning.POWDER_STEP);
    }

    /** Words for a tooltip: slow, ordinary or fast against the stock powder's burn rate, never a number. */
    public String speedWord(float stockBurn) {
        float r = burnRate / stockBurn;
        return r >= GunTuning.POWDER_FAST ? "fast" : r <= GunTuning.POWDER_SLOW ? "slow" : "ordinary";
    }

    public String strengthWord(float stockPressure) {
        float r = pressure.value() / stockPressure;
        return r >= GunTuning.POWDER_FAST ? "strong" : r <= GunTuning.POWDER_SLOW ? "weak" : "ordinary";
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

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
public record Powder(float pressure, float burnRate) {

    public static final Codec<Powder> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("pressure").forGetter(Powder::pressure),
            Codec.FLOAT.fieldOf("burn_rate").forGetter(Powder::burnRate)).apply(i, Powder::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Powder> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, Powder::pressure, ByteBufCodecs.FLOAT, Powder::burnRate, Powder::new);

    private static final ResourceLocation SULFUR = ResourceLocation.fromNamespaceAndPath("feedback", "sulfur");
    private static final ResourceLocation POWDER = ResourceLocation.fromNamespaceAndPath("feedback", "gunpowder");

    /** The figures a mix of these parts burns as, or empty when it is not a fuel with an oxidiser. */
    public static Optional<Powder> of(List<Cartridge.Charge> parts, Map<ResourceLocation, Material> materials) {
        Material base = materials.get(POWDER);
        Material charcoal = materials.get(GunTuning.POWDER_REF_FUEL);
        if (base == null || charcoal == null || base.propellant().isEmpty())
            return Optional.empty();
        Cartridge.Charge fuel = null, oxidiser = null;
        int total = 0, sulfur = 0;
        for (var c : parts) {
            total += c.count();
            Material m = materials.get(c.material());
            if (m == null)
                continue;
            if (c.material().equals(SULFUR)) {
                sulfur += c.count();
                continue;
            }
            var comb = m.get(MaterialFacets.COMBUSTION);
            if (comb.isEmpty() || comb.get().chamber().isPresent())
                continue;
            if (comb.get().oxygenBalance() > 0f && comb.get().flameTemperature().isEmpty()) {
                if (oxidiser == null || c.count() > oxidiser.count())
                    oxidiser = c;
            } else if (comb.get().flameTemperature().isPresent() && comb.get().burnTicks().isPresent()) {
                if (fuel == null || c.count() > fuel.count())
                    fuel = c;
            }
        }
        if (fuel == null || oxidiser == null || total <= 0)
            return Optional.empty();
        var f = materials.get(fuel.material()).get(MaterialFacets.COMBUSTION).get();
        var o = materials.get(oxidiser.material()).get(MaterialFacets.COMBUSTION).get();
        var r = charcoal.get(MaterialFacets.COMBUSTION).get();
        var stock = base.propellant().get();
        // Hotter fuel gives more gas (strong); a long burner is slow. Both clamped so no fuel runs away.
        float strength = clamp(f.flameTemperature().get().value() / r.flameTemperature().get().value())
                * clamp(o.oxygenBalance() / GunTuning.POWDER_REF_OXIDISER);
        float speed = clamp((float) Math.pow(r.burnTicks().get() / (float) f.burnTicks().get(), GunTuning.POWDER_SPEED_EXPONENT))
                * (1f + GunTuning.POWDER_SULFUR_SPEED * (sulfur / (float) total - GunTuning.POWDER_REF_SULFUR));
        return Optional.of(new Powder(quantise(stock.peakPressure().value() * strength), quantise(stock.burnRate() * speed)));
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
        float r = pressure / stockPressure;
        return r >= GunTuning.POWDER_FAST ? "strong" : r <= GunTuning.POWDER_SLOW ? "weak" : "ordinary";
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.tooltip;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;
import io.github.soundgoodizerfan.feedback.compat.irons.IronsFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * A material file as label and figure rows, grouped the way the file is, for the Material Probe. A figure the
 * material's phase does not have (see {@link Material}) has no row. Labels and hover lines are lang keys
 * {@code screen.feedback.probe.row.<key>} and {@code .tip}.
 */
public final class MaterialDescription {

    /** The probe's tabs, in order; the tab label is {@code screen.feedback.probe.tab.<name>}. */
    public static final String[] TABS= {"basics", "heat", "force", "melt", "sort", "other"};

    /** One row: its tab, label, figure and hover line. */
    public record Row(int tab, Component label, String figure, Component tip) {}

    private MaterialDescription() {}

    public static List<Row> of(ResourceLocation id, Material m, String form) {
        List<Row> out = new ArrayList<>();
        row(out, 0, "form", form.replace('_', ' '));
        m.kind().ifPresent(k -> row(out, 0, "kind", lower(k)));
        if (!m.traits().isEmpty())
            row(out, 0, "traits", String.join(", ", m.traits().stream().map(MaterialDescription::lower).toList()));
        m.get(MaterialFacets.PERKS).forEach((perk, level) -> out.add(new Row(0, Component.literal(lower(perk).replace('_', ' ')), String.valueOf(level),
                Component.translatable("screen.feedback.probe.row.perk.tip"))));
        if (m.density().muPerMb() > 0)
            row(out, 0, "density", num(m.density().muPerMb()) + " Mu/mB");
        row(out, 0, "hardness", num(m.hardness().value()));
        m.get(MaterialFacets.TOXICITY).ifPresent(v -> row(out, 0, "toxicity", num(v)));
        m.get(MaterialFacets.CORROSIVITY).filter(v -> v > 0f).ifPresent(v -> row(out, 0, "corrosivity", num(v)));
        m.get(MaterialFacets.PH).ifPresent(v -> row(out, 0, "ph", num(v)));
        if (m.minTemperature().value() > 0)
            row(out, 0, "work_min", num(m.minTemperature().value()) + " Tu");
        if (m.maxTemperature().value() < Float.MAX_VALUE)
            row(out, 0, "work_max", num(m.maxTemperature().value()) + " Tu");

        Material.Thermal t = m.thermal();
        t.meltingPoint().ifPresent(v -> row(out, 1, "melt", num(v.value()) + " Tu"));
        t.boilingPoint().ifPresent(v -> row(out, 1, "boil", num(v.value()) + " Tu"));
        t.annealTemperature().ifPresent(v -> row(out, 1, "anneal", num(v.value()) + " Tu"));
        t.serviceTemperature().ifPresent(v -> row(out, 1, "service", num(v.value()) + " Tu"));
        t.oxidationTemperature().ifPresent(v -> row(out, 1, m.kind().filter(k -> k == Material.Kind.ORGANIC).isPresent() ? "burns" : "scales",
                num(v.value()) + " Tu"));
        t.coolingRate().ifPresent(v -> row(out, 1, "cooling", num(v.tuPerTick()) + " Tu/t"));
        t.conductivity().ifPresent(v -> row(out, 1, "conductivity", num(v.workPerTickPerTu())));
        t.specificHeat().ifPresent(v -> row(out, 1, "specific_heat", num(v.workPerMuPerTu()) + " Wu/Mu/Tu"));
        t.latentHeatFusion().ifPresent(v -> row(out, 1, "latent_fusion", num(v.workPerMu()) + " Wu/Mu"));
        t.latentHeatVaporisation().ifPresent(v -> row(out, 1, "latent_vaporisation", num(v.workPerMu()) + " Wu/Mu"));
        m.get(MaterialFacets.COMBUSTION).ifPresent(c -> c.flameTemperature().ifPresent(f -> c.burnTicks().ifPresent(n ->
                row(out, 1, "flame", num(f.value()) + " Tu, " + n + " t"))));

        Material.Mechanical k = m.mechanical();
        k.toughness().ifPresent(v -> row(out, 2, v.value() < m.hardness().value() ? "toughness_brittle" : "toughness", num(v.value())));
        k.ductility().ifPresent(v -> row(out, 2, "ductility", String.valueOf(v)));
        k.workHardening().ifPresent(v -> row(out, 2, "work_hardening", num(v.value())));
        k.yieldStrength().ifPresent(v -> row(out, 2, "yield", num(v.value())));
        k.friction().ifPresent(v -> row(out, 2, "friction", num(v)));
        k.abrasiveness().ifPresent(v -> row(out, 2, "abrasiveness", percent(v)));
        Material.Additive add = m.additiveOrNone();
        if (add.quench() > 0f)
            row(out, 2, "additive_quench", num(add.quench()) + " Tu");
        if (add.draft() > 0f)
            row(out, 2, "additive_draft", num(add.draft()) + " mB");
        if (add.purify() > 0f)
            row(out, 2, "additive_purify", num(add.purify()));
        m.get(IronsFacets.CONDUIT).ifPresent(v -> row(out, 2, v > 0f ? "conduit" : "conduit_resist", percent(Math.abs(v))));
        row(out, 2, "quench", Component.translatable(k.hardenable() ? "screen.feedback.probe.hardens" : "screen.feedback.probe.cools").getString());

        m.molten().viscosity().ifPresent(v -> row(out, 3, "viscosity", num(v) + "x water"));
        m.molten().density().ifPresent(v -> row(out, 3, "melt_density", num(v.muPerMb()) + " Mu/mB"));
        m.molten().shearThickening().filter(v -> v > 0f).ifPresent(v -> row(out, 3, "shear_thickening", "x" + num(1f + v) + " at full flow"));
        if (!m.molten().immiscible().isEmpty())
            row(out, 3, "immiscible", m.molten().immiscible().stream()
                    .map(other -> Component.translatable("material." + other.getNamespace() + "." + other.getPath()).getString())
                    .collect(java.util.stream.Collectors.joining(", ")));

        Material.Separation s = m.separation();
        row(out, 4, "magnet", s.magnetic() ? Component.translatable("screen.feedback.probe.pulled").getString() + ", " + percent(s.magnetism()) + " of iron"
                : Component.translatable("screen.feedback.probe.ignored").getString());
        s.curieTemperature().filter(v -> s.magnetic()).ifPresent(v -> row(out, 4, "curie", num(v.value()) + " Tu"));
        if (s.diamagnetism() > 0f)
            row(out, 4, "diamagnetism", percent(s.diamagnetism()) + " of bismuth");
        s.reflectivity().ifPresent(v -> row(out, 4, "reflectivity", percent(v)));

        m.get(MaterialFacets.AMPACITY).ifPresent(v -> row(out, 5, "ampacity", num(v) + "x copper"));
        m.electrical().drop().ifPresent(v -> row(out, 5, "drop", num(v * io.github.soundgoodizerfan.feedback.machine.ElectricMachineTuning.CABLE_LOSS_EU_PER_DROP) + " Eu"));
        m.electrical().electrodePotential().ifPresent(v -> row(out, 5, "electrode", Component.translatable(v > 0f ? "screen.feedback.probe.noble" : "screen.feedback.probe.base").getString()));
        m.electrical().insulation().ifPresent(b -> row(out, 5, "insulation", b.name()));
        m.corrosionResistance().ifPresent(v -> row(out, 5, "corrosion", percent(v)));
        m.propellant().ifPresent(p -> {
            row(out, 5, "propellant", Component.translatable("screen.feedback.probe.powder").getString());
            row(out, 5, "peak", num(p.peakPressure().value()) + " Pu");
            row(out, 5, "burn_rate", num(p.burnRate()));
            row(out, 5, "cook_off", num(p.ignitionTemperature().value()) + " Tu");
            row(out, 5, "oxygen", Component.translatable(p.oxygenBalance() > 0 ? "screen.feedback.probe.spare"
                    : p.oxygenBalance() < 0 ? "screen.feedback.probe.short" : "screen.feedback.probe.own").getString());
        });
        if (!m.get(MaterialFacets.COMPOSITION).isEmpty())
            row(out, 5, "alloy", String.join(", ", m.constituents(id).entrySet().stream()
                    .map(e -> percent(e.getValue()) + " " + e.getKey().getPath().replace('_', ' ')).toList()));
        if (!m.forms().isEmpty())
            row(out, 5, "forms", String.join(", ", m.forms().keySet().stream().map(f -> f.replace('_', ' ')).toList()));
        if (!m.exclude().isEmpty())
            row(out, 5, "excluded", String.join(", ", m.exclude().stream().map(f -> f.replace('_', ' ')).toList()));
        return out;
    }

    private static void row(List<Row> out, int tab, String key, String figure) {
        out.add(new Row(tab, Component.translatable("screen.feedback.probe.row." + key),
                figure, Component.translatable("screen.feedback.probe.row." + key + ".tip")));
    }

    private static String lower(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }

    private static String percent(float fraction) {
        return Math.round(fraction * 100f) + "%";
    }

    private static String num(float v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.2f", v).replaceAll("0+$", "");
    }
}

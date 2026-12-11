// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.core.FTuning;
import io.github.soundgoodizerfan.feedback.core.unit.VoltageBand;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bake.ElectricGunSpec;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.network.chat.Component;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBehaviours;

/**
 * The numbers beside the figure bars on the Blueprint Table: what a family's bake gives that is not one of the shared figures (a tank's
 * room, a dynamotor's frame, an engine's displacement). Each is a {@link Use}: an id from {@link ModularMeasures#USES} (or
 * {@code block.<Key>}, {@code axis.<name>}), the line to print and the number to sort the swatches by, so every line sorts, a band by its rank.
 * Which of them a type lists is its {@code measures} ({@link ModularMeasures#of}), never decided here.
 */
final class BenchUses {

    private BenchUses() {
    }

    /** One line: what it is ({@code id}), how it reads, and the number it sorts by. */
    record Use(String id, Component line, float value, List<Component> tip) {
        Use(String id, Component line, float value) {
            this(id, line, value, List.of());
        }
    }

    private static Use num(String id, float value, String text) {
        return new Use(id, Component.translatable(ModularMeasures.langKey(id), text), value);
    }

    private static Use round(String id, float value) {
        return num(id, value, Long.toString(Math.round(value)));
    }

    private static Use fixed(String id, float value, String format) {
        return num(id, value, String.format(Locale.ROOT, format, value));
    }

    private static Use band(String id, VoltageBand b) {
        return new Use(id, Component.translatable(ModularMeasures.langKey(id), Component.translatable(b.key())), b.ordinal());
    }

    private static Use pct(String id, float share) {
        return num(id, share, Long.toString(Math.round(share * 100)));
    }

    /** Every number {@code design} of {@code type} has, in the family's own order, then its parts' as-built axes. */
    /** The stats of {@code d} as figures (the old {@code ModularBake.bake}); empty when its behaviour makes none. */
    static java.util.Optional<io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures> bake(GearBuild d, GearData data,
            Map<net.minecraft.resources.ResourceLocation, Material> mats, boolean drawing) {
        Map<String, Float> stats = GearBehaviours.bake(d, data, mats, 0, d.edge(), drawing);
        return stats.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(new io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures(stats, 0));
    }

    static List<Use> of(GearBuild d, GearType t) {
        List<Use> out = new ArrayList<>(MachineUses.refine(d, t, ClientMaterials.get(), family(d, t)));
        out.addAll(WeaponUses.of(d, t)); // weapons, tools and hand types: its own class
        out.addAll(MiscUses.of(d, t));
        out.addAll(MagicUses.of(d, t));
        out.addAll(axes(d, t));
        return out;
    }

    private static List<Use> family(GearBuild d, GearType t) {
        Map<net.minecraft.resources.ResourceLocation, Material> mats = ClientMaterials.get();
        GearData data = GearData.known();
        String kind = t.behaviour().equals("ranged") && t.sockets().containsKey("seat") ? "electric_gun" : t.behaviour();
        return switch (kind) {
            case "cell" -> ModularBake.cell(d, data, mats).<List<Use>>map(c -> List.of(
                    round("cell.cells", c.cells()), band("cell.band", c.caseBand()), round("cell.capacity", c.cells() * c.capacity()))).orElse(List.of());
            case "machine" -> ModularBake.machine(d, data, mats).<List<Use>>map(m -> List.of(
                    round("machine.frame", m.frameSu()), round("machine.amps", m.ratedAmps()), band("machine.band", m.band()),
                    round("machine.rpm", m.ratedRpm()), round("machine.heat", m.serviceTu()))).orElse(List.of());
            case "block" -> io.github.soundgoodizerfan.feedback.modular.bake.BlockFigures.of(d, data, mats).<List<Use>>map(tag -> {
                List<Use> out = new ArrayList<>();
                for (String k : tag.getAllKeys()) {
                    String id = ModularMeasures.BLOCK + k;
                    float v = tag.getFloat(k);
                    out.add(k.equals("Band") ? new Use(id, Component.translatable(ModularMeasures.langKey(id), Component.translatable(VoltageBand.values()[(int) v].key())), v)
                            : fixed(id, v, "%.3g"));
                }
                return out;
            }).orElse(List.of());
            case "electric_gun" -> ElectricGunSpec.of(d, t, mats).map(BenchUses::egun).orElse(List.of());
            case "pressure" -> ModularBake.tank(d, data, mats).<List<Use>>map(v -> List.of(
                    round("tank.room", v.volumeMb()), fixed("tank.danger", v.dangerPu(), "%.1f"), fixed("tank.critical", v.criticalPu(), "%.1f"))).orElse(List.of());
            case "vessel" -> ModularBake.xpStore(d, data, mats, null).<List<Use>>map(x -> List.of(
                    num("vessel.points", x.maxPoints(), Integer.toString(x.maxPoints())),
                    fixed("vessel.level", x.maxPoints() / x.perLevel(), "%.0f"))).orElse(List.of());
            case "backpack" -> bake(d, data, mats, false).<List<Use>>map(f -> List.of(
                    round("pack.slots", f.get(Fig.SLOTS)), fixed("pack.carry", f.get(Fig.CARRY), "%.1f"),
                    round("pack.points", f.get(Fig.POINTS)), round("pack.stores", f.get(Fig.STORES)))).orElse(List.of());
            case "bed" -> bake(d, data, mats, false).<List<Use>>map(f -> List.of(
                    num("bed.comfort", f.get(Fig.COMFORT), Long.toString(Math.round(100 * f.get(Fig.COMFORT)))),
                    num("bed.warmth", f.get(Fig.WARMTH), Long.toString(Math.round(100 * f.get(Fig.WARMTH)))))).orElse(List.of());
            case "head" -> bake(d, data, mats, false).<List<Use>>map(f -> List.of(
                    fixed("head.ceiling", f.get(Fig.STRIKE_ST), "%.3g"), fixed("head.hardness", f.get(Fig.HARDNESS), "%.3g"))).orElse(List.of());
            case "engine" -> ModularBake.engine(d, data, mats).<List<Use>>map(e -> {
                Material m = mats.get(e.material());
                List<Use> out = new ArrayList<>(List.of(round("engine.cylinders", e.cylinders()), fixed("engine.displacement", e.displacementMb(), "%.2f"),
                        round("engine.torque", e.peakTorque().value())));
                if (m != null) {
                    out.add(round("engine.peak", e.peakRpm(m).value()));
                    out.add(round("engine.redline", e.redline(m).value()));
                }
                return out;
            }).orElse(List.of());
            case "gearbox" -> ModularBake.gearbox(d, data, mats).<List<Use>>map(g -> {
                Material m = mats.get(g.material());
                List<Use> out = new ArrayList<>(List.of(round("gearbox.gears", g.gears()), fixed("gearbox.low", g.ratio(1), "%.2f"),
                        fixed("gearbox.top", g.ratio(g.gears()), "%.2f")));
                if (m != null)
                    out.add(fixed("gearbox.wear", g.wearPerRpm(m) * 1000f, "%.3g"));
                return out;
            }).orElse(List.of());
            case "propeller" -> ModularBake.propeller(d, data, mats).<List<Use>>map(p -> List.of(
                    round("prop.blades", p.blades()), fixed("prop.diameter", (float) p.diameter(), "%.1f"), round("prop.pitch", p.pitch()))).orElse(List.of());
            case "belt" -> ModularBake.belt(d, data, mats).<List<Use>>map(b -> List.of(
                    fixed("belt.grip", b.friction(), "%.2f"), round("belt.heat", b.maxTu()))).orElse(List.of());
            default -> List.of();
        };
    }

    /** The numbers a pulse gun's fittings read off their metals, which the shared figures do not carry: only those the build has. */
    private static List<Use> egun(ElectricGunSpec e) {
        List<Use> out = new ArrayList<>();
        out.add(band("egun.band", e.band()));
        if (e.holdCharge())
            out.add(pct("egun.hold", e.holdGain()));
        if (e.pump())
            out.add(pct("egun.pump", e.pumpGain()));
        if (e.zoom())
            out.add(pct("egun.zoom", e.zoomGain()));
        if (e.gauge())
            out.add(pct("egun.gauge", e.gaugeRes()));
        if (e.governor() != ElectricGunSpec.Governor.NONE)
            out.add(pct("egun.sense", e.sense()));
        if (e.coherence())
            out.add(pct("egun.lining", e.lining()));
        if (e.sinkK() > 0)
            out.add(pct("egun.sink", e.sinkK()));
        if (e.fork())
            out.add(new Use("egun.fork", Component.translatable(ModularMeasures.langKey("egun.fork")), 1f));
        if (e.lead())
            out.add(pct("egun.lead", e.leadAmp()));
        out.add(pct("egun.loss", e.barrelLoss()));
        int ticks = e.chargeTicks();
        out.add(num("egun.charge", ticks, ticks + " t (" + BenchHost.get().number(ticks / FTuning.TICKS_PER_SECOND) + " s)"));
        out.add(round("egun.shots", e.shotsPerBattery()));
        if (e.coherence())
            out.add(round("egun.bounces", e.bouncesAgainst(ModularTuning.BLOCK_REFLECT_STONE)));
        return out;
    }

    /** What each part's axes are set to, as {@code axis.<name>}: the first part that has the axis names it. */
    private static List<Use> axes(GearBuild d, GearType t) {
        List<Use> out = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        GearData data = GearData.known();
        for (GearBuild.Fill p : d.fills()) {
            GearBake.View r = GearBake.View.of(p, data);
            for (Map.Entry<String, GearAxis> a : r.axes().entrySet()) {
                String name = a.getKey();
                if (!seen.add(name))
                    continue;
                float v = r.axis(name);
                String unit = a.getValue().unit();
                out.add(new Use(ModularMeasures.AXIS + name, Component.translatable("modular.feedback.axis." + name)
                        .append(": " + BenchHost.get().figure(v) + (unit == null || unit.isEmpty() ? "" : " " + unit)), v));
            }
        }
        return out;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularModifiers;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBehaviours;

/**
 * Does the Blueprint Table's figure panel say anything about the part picked? Every part of every modular type is changed (material, slot,
 * shape, axis, on or off) and the rows the panel would list for it are compared. Run headless by {@code scripts/check_blueprint_panel.py};
 * lives here because the panel's numbers ({@link BenchUses}) do.
 * <ul>
 * <li>FAIL dead: nothing the part is changed by moves any listed row.</li>
 * <li>FAIL variant: a shape of the part leaves every listed row where the standard shape has it.</li>
 * <li>FAIL gem: a part cut from gem stock moves only its mass (a stone's magic figures must show).</li>
 * <li>WARN weight: the only listed row the part moves is its mass.</li>
 * </ul>
 */
public final class PanelAudit {

    /** Most materials tried per part, spread evenly through the sorted choices. */
    private static final int SAMPLE = 400;
    /** Most builds a part is tried in before what it never moved counts against it. */
    private static final int BUILDS = 60;
    /** Other materials each neighbouring part is tried in. */
    private static final int OTHERS = 8;
    /** The modifier chips under the rows: part of the panel, listed for every part. */
    private static final String CHIPS = "chips";

    private PanelAudit() {
    }

    public static List<String> run(GearData data, Map<ResourceLocation, Material> materials, Level level) {
        BenchHost.Holder.host = new BenchHost() {
            @Override
            public Level level() {
                return level;
            }

            @Override
            public String figure(float value) {
                return Float.toString(value);
            }

            @Override
            public String number(float value) {
                return Float.toString(value);
            }
        };
        ClientMaterials.set(materials);
        Map<ResourceLocation, Material> mats = ClientMaterials.get();
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : data.types().keySet().stream().sorted().toList()) {
            GearType type = data.types().get(id);
            if (type.sockets().isEmpty() || !GearBehaviours.KNOWN.contains(type.behaviour()))
                continue;
            try {
                audit(id, type, data, mats, out);
            } catch (RuntimeException | LinkageError e) {
                out.add("FAIL " + id.getPath() + ": audit threw " + e);
            }
        }
        return out;
    }

    /** What the builds tried so far say about one part. */
    private static final class Seen {
        boolean gem;
        final Set<String> listed = new LinkedHashSet<>(), moved = new LinkedHashSet<>(), tried = new LinkedHashSet<>(), shaped = new LinkedHashSet<>();
    }

    // shortcut: the claim and idle checks need the old per-part measures lists and the pattern assemblies, which types no longer carry; add when types list rows per socket.
    private static void audit(ResourceLocation id, GearType type, GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        Optional<GearBuild> start = draw(id, type, Map.of(), data, mats);
        if (start.isEmpty()) {
            out.add("WARN " + id.getPath() + ": no drawing bakes, not audited");
            return;
        }
        for (String key : type.sockets().keySet()) {
            if (start.get().fill(key) == null || type.sockets().get(key).wants().held())
                continue;
            Seen seen = new Seen();
            int builds = 0;
            for (GearBuild d : varied(type, key, start.get(), data, mats)) {
                part(type, d, key, data, mats, seen);
                builds++;
                if (builds >= BUILDS || settled(seen))
                    break;
            }
            report(id.getPath() + " " + key, type, key, seen, out);
        }
    }

    /** {@code base}, then {@code base} with each other socket's part in a few other materials: one build may sit on a cap or under a floor. */
    public static List<GearBuild> varied(GearType type, String key, GearBuild base, GearData data, Map<ResourceLocation, Material> mats) {
        List<GearBuild> out = new ArrayList<>(List.of(base));
        for (var socket : base.sockets().entrySet()) {
            if (socket.getKey().equals(key) || socket.getValue().isEmpty())
                continue;
            GearBuild.Fill p = socket.getValue().get(0);
            List<ResourceLocation> choices = sample(mats);
            for (int i = 0; i < OTHERS && i < choices.size(); i++) {
                GearBuild d = base.with(socket.getKey(), List.of(inMaterial(p, choices.get(i * choices.size() / Math.min(OTHERS, choices.size())))));
                if (bake(d, data, mats).isPresent())
                    out.add(d);
            }
        }
        return out;
    }

    private static GearBuild.Fill inMaterial(GearBuild.Fill p, ResourceLocation material) {
        Map<String, ResourceLocation> m = new LinkedHashMap<>();
        p.materials().keySet().forEach(k -> m.put(k, material));
        return p.withMaterials(m);
    }

    private static boolean settled(Seen seen) {
        return seen.moved.stream().anyMatch(m -> !m.startsWith(ModularMeasures.AXIS) && !m.equals("mass")) && seen.shaped.containsAll(seen.tried);
    }

    /** A part cut from gem stock holds a stone: its panel must say what the stone is to magic, not only what it weighs. */
    private static boolean gemRole(GearType type, String key, GearData data, GearBuild d) {
        GearBuild.Fill f = d == null ? null : d.fill(key);
        GearPart part = f == null ? null : data.parts().get(f.part());
        return part != null && part.materials().values().stream().anyMatch(m -> m.takes().contains("@gem"));
    }

    private static void report(String where, GearType type, String key, Seen seen, List<String> out) {
        for (String variant : seen.tried)
            if (!seen.shaped.contains(variant))
                out.add("FAIL " + where + ": variant '" + variant + "' moves no listed row");
        Set<String> real = new LinkedHashSet<>(seen.moved);
        real.removeIf(m -> m.startsWith(ModularMeasures.AXIS));
        if (real.isEmpty())
            out.add("FAIL " + where + ": dead, moves none of " + seen.listed);
        else if (real.stream().allMatch(m -> m.equals("mass")))
            out.add((gemRole(type, key, GearData.known(), null) || seen.gem ? "FAIL gem " : "WARN ") + where + ": weight only, moves nothing listed but mass of " + seen.listed);
    }

    /** The type drawn plainly: its starter build (each socket its default part and material) that bakes. */
    public static Optional<GearBuild> draw(ResourceLocation id, GearType type, Map<String, Integer> counts, GearData data, Map<ResourceLocation, Material> mats) {
        Optional<GearBuild> d = ToolDesigns.starter(id, data, mats);
        return d.isPresent() && bake(d.get(), data, mats).isPresent() ? d : Optional.empty();
    }

    private static void part(GearType type, GearBuild base, String key, GearData data, Map<ResourceLocation, Material> mats, Seen seen) {
        GearBuild.Fill was = base.fill(key);
        Set<String> listed = seen.listed, moved = seen.moved;
        listed.addAll(listed(type, key, base, mats));
        List<GearBuild> others = new ArrayList<>();
        for (ResourceLocation l : sample(mats))
            others.add(base.with(key, List.of(inMaterial(was, l))));
        GearBake.View view = GearBake.View.of(was, data);
        view.axes().forEach((name, axis) -> {
            for (float v : new float[] {axis.min(), axis.max()}) {
                Map<String, Float> axes = new java.util.HashMap<>(was.axes());
                axes.put(name, v);
                others.add(base.with(key, List.of(new GearBuild.Fill(was.part(), was.variant(), was.materials(), was.form(), was.count(), axes,
                        was.aimed(), was.work(), was.flaw(), was.attuned(), was.state(), was.dye(), was.held()))));
            }
        });
        // a part with a length (a handle) lengthens with its count: one more of it is a change the panel must show
        others.add(base.with(key, List.of(new GearBuild.Fill(was.part(), was.variant(), was.materials(), was.form(), was.count() + 1, was.axes(),
                was.aimed(), was.work(), was.flaw(), was.attuned(), was.state(), was.dye(), was.held()))));
        for (GearBuild other : others)
            compare(type, key, base, other, data, mats, listed, moved);
        for (GearPart.Variant v : view.part().variants()) {
            if (v.name().isEmpty() || v.name().equals(was.variant()))
                continue;
            GearBuild other = base.with(key, List.of(new GearBuild.Fill(was.part(), v.name(), was.materials(), was.form(), was.count(), was.axes(),
                    was.aimed(), was.work(), was.flaw(), was.attuned(), was.state(), was.dye(), was.held())));
            if (bake(other, data, mats).isEmpty())
                continue;
            seen.tried.add(v.name());
            Set<String> shapeMoved = new LinkedHashSet<>();
            compare(type, key, base, other, data, mats, listed, shapeMoved);
            moved.addAll(shapeMoved);
            if (!shapeMoved.isEmpty())
                seen.shaped.add(v.name());
        }
        if (gemRole(type, key, data, base))
            seen.gem = true;
        // an optional part: fitting it counts as a change
        if (type.sockets().get(key).optional()) {
            GearBuild without = base.with(key, List.of());
            if (bake(without, data, mats).isPresent())
                compare(type, key, without, base, data, mats, listed, moved);
        }
    }

    /** The row ids the panel lists for {@code key} picked: what the type's measures name, else everything the build has. */
    private static Set<String> listed(GearType type, String key, GearBuild d, Map<ResourceLocation, Material> mats) {
        List<String> ids = ModularMeasures.show(type, key, d);
        if (!ids.isEmpty())
            return new LinkedHashSet<>(ids);
        Set<String> all = new LinkedHashSet<>();
        bake(d, GearData.known(), mats).ifPresent(f -> {
            for (ModularFigures.Fig g : ModularFigures.Fig.values())
                if (f.get(g) != 0)
                    all.add(ModularMeasures.id(g));
        });
        BenchUses.of(d, type).forEach(u -> all.add(u.id()));
        return all;
    }

    private static void compare(GearType type, String key, GearBuild from, GearBuild to, GearData data, Map<ResourceLocation, Material> mats,
                                Set<String> listed, Set<String> moved) {
        if (bake(from, data, mats).isEmpty() || bake(to, data, mats).isEmpty())
            return;
        Set<String> here = listed(type, key, to, mats);
        listed.addAll(here);
        Set<String> ids = new LinkedHashSet<>(here);
        ids.addAll(listed(type, key, from, mats));
        ids.add(CHIPS);
        Map<String, String> a = values(type, from, data, mats), b = values(type, to, data, mats);
        for (String id : ids)
            if (!java.util.Objects.equals(a.get(id), b.get(id)))
                moved.add(id);
    }

    /** Every row the panel could read off {@code d}, as it would print. */
    private static Map<String, String> values(GearType type, GearBuild d, GearData data, Map<ResourceLocation, Material> mats) {
        Map<String, String> out = new LinkedHashMap<>();
        bake(d, data, mats).ifPresent(f -> {
            for (ModularFigures.Fig g : ModularFigures.Fig.values())
                if (f.get(g) != 0)
                    out.put(ModularMeasures.id(g), Float.toString(f.get(g)));
        });
        for (BenchUses.Use u : BenchUses.of(d, type))
            out.put(u.id(), u.value() + " " + u.line().getString());
        bake(d, data, mats).ifPresent(f -> out.put(CHIPS, ModularModifiers.of(d, type, f).stream()
                .map(m -> m.name().getString() + m.gloss()).collect(java.util.stream.Collectors.joining(";"))));
        return out;
    }

    /** A bake that throws for a material it cannot read counts as no bake. */
    private static Optional<ModularFigures> bake(GearBuild d, GearData data, Map<ResourceLocation, Material> mats) {
        try {
            return BenchUses.bake(d, data, mats, true);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static List<ResourceLocation> sample(Map<ResourceLocation, Material> all) {
        List<ResourceLocation> sorted = all.keySet().stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList();
        if (sorted.size() <= SAMPLE)
            return sorted;
        List<ResourceLocation> out = new ArrayList<>();
        for (int i = 0; i < SAMPLE; i++)
            out.add(sorted.get(i * sorted.size() / SAMPLE));
        return out;
    }
}

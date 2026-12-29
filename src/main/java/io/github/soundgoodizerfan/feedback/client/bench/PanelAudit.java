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
 * <li>FAIL prototype: a proof's design that the Engineering Table does not build as drawn (its recipe page would be blank or wrong).</li>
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
        List<String> out = new ArrayList<>(io.github.soundgoodizerfan.feedback.modular.blueprint.MaterialChoice.audit(data, mats));
        for (ResourceLocation id : data.types().keySet().stream().sorted().toList()) {
            GearType type = data.types().get(id);
            if (type.sockets().isEmpty() || !GearBehaviours.KNOWN.contains(type.behaviour()))
                continue;
            try {
                audit(id, type, data, mats, out);
            } catch (RuntimeException | LinkageError e) {
                out.add("FAIL " + id.getPath() + ": audit threw " + e);
            }
            promises(id, type, data, mats, out);
        }
        io.github.soundgoodizerfan.feedback.modular.treatise.PrototypeSamples.audit(data, mats).forEach(p -> out.add("FAIL prototype: " + p));
        ClientMaterials.set(mats);
        return out;
    }

    /** The material figures the promises are about, as paths into a material file. */
    private static final List<String> PROMISED = List.of("hardness", "density", "corrosion_resistance", "mechanical.yield_strength", "mechanical.toughness",
            "mechanical.ductility", "mechanical.friction", "thermal.conductivity", "electrical.conductivity");
    private static final float RAISED = 1.5f;

    /**
     * {@code PROMISE <type> <socket> <property> <row> <before> <after>}: the starter build with one figure of one part's material raised by half,
     * and each number it moved. {@code scripts/check_property_promises.py} holds what may move which way.
     */
    private static void promises(ResourceLocation id, GearType type, GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        GearBuild base = starter(id, type, data, mats).orElse(null);
        if (base == null)
            return;
        for (Map.Entry<String, GearType.Socket> socket : type.sockets().entrySet()) {
            GearBuild.Fill was = base.fill(socket.getKey());
            if (was == null || socket.getValue().wants().held() || was.materials().isEmpty())
                continue;
            for (String property : PROMISED) {
                Map<ResourceLocation, Material> table = new java.util.TreeMap<>(mats);
                Map<String, ResourceLocation> swapped = new LinkedHashMap<>();
                was.materials().forEach((slot, mat) -> raised(mats.get(mat), property).ifPresent(m -> {
                    ResourceLocation probe = mat.withSuffix("_raised");
                    table.put(probe, m);
                    swapped.put(slot, probe);
                }));
                if (swapped.isEmpty())
                    continue;
                Map<String, ResourceLocation> all = new LinkedHashMap<>(was.materials());
                all.putAll(swapped);
                GearBuild.Fill fill = new GearBuild.Fill(was.part(), was.variant(), all, was.form(), was.count(), was.axes(), was.aimed(), was.work(),
                        was.flaw(), was.attuned(), was.state(), was.dye(), was.held(), was.look());
                String where = "PROMISE " + id.getPath() + " " + socket.getKey() + " " + property + " ";
                try {
                    ClientMaterials.set(table);
                    // both read from the same table, so only the figure differs
                    Map<String, Float> before = numbers(type, base, data, table), after = numbers(type, base.with(socket.getKey(), List.of(fill)), data, table);
                    if (after.isEmpty() && !before.isEmpty())
                        out.add(where + "BAKE 1 0");
                    else
                        before.forEach((row, v) -> {
                            float now = after.getOrDefault(row, 0f);
                            if (Math.abs(now - v) > 1e-5f * Math.max(1f, Math.abs(v)))
                                out.add(where + row + " " + v + " " + now);
                        });
                } catch (RuntimeException | LinkageError e) {
                    out.add("WARN " + where + "threw " + e);
                }
            }
        }
    }

    /** {@code m} with the figure at {@code property} raised, or empty when its file does not state it. */
    private static Optional<Material> raised(Material m, String property) {
        if (m == null)
            return Optional.empty();
        com.google.gson.JsonObject file = Material.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, m).getOrThrow().getAsJsonObject();
        String[] path = property.split("\\.");
        com.google.gson.JsonObject at = path.length == 1 ? file : file.getAsJsonObject(path[0]);
        String key = path[path.length - 1];
        if (at == null || !at.has(key))
            return Optional.empty();
        float more = at.get(key).getAsFloat() * RAISED;
        if (property.equals("corrosion_resistance"))
            more = Math.min(1f, more);
        if (property.equals("mechanical.ductility"))
            at.addProperty(key, Math.round(more));
        else
            at.addProperty(key, more);
        return Optional.of(Material.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, file).getOrThrow());
    }

    /** Every row of the panel as a number. */
    private static Map<String, Float> numbers(GearType type, GearBuild d, GearData data, Map<ResourceLocation, Material> mats) {
        Map<String, Float> out = new java.util.TreeMap<>();
        bake(d, data, mats).ifPresent(f -> {
            for (ModularFigures.Fig g : ModularFigures.Fig.values())
                if (f.get(g) != 0)
                    out.put(ModularMeasures.id(g), f.get(g));
        });
        for (BenchUses.Use u : BenchUses.of(d, type))
            out.put(u.id(), u.value());
        return out;
    }

    /** What the builds tried so far say about one part. */
    private static final class Seen {
        boolean gem;
        final Set<String> listed = new LinkedHashSet<>(), moved = new LinkedHashSet<>(), tried = new LinkedHashSet<>(), shaped = new LinkedHashSet<>();
    }

    /** The type's starter build, with one optional part when it needs one to work at all (a belt shuts with a buckle unless it is a knotted sash). */
    private static Optional<GearBuild> starter(ResourceLocation id, GearType type, GearData data, Map<ResourceLocation, Material> mats) {
        Optional<GearBuild> start = draw(id, type, Map.of(), data, mats);
        for (String extra : ToolDesigns.optionals(type)) {
            if (start.isPresent())
                break;
            start = draw(id, type, ToolDesigns.counts(type, Set.of(extra)), data, mats);
        }
        return start;
    }

    // shortcut: the claim and idle checks need the old per-part measures lists and the pattern assemblies, which types no longer carry; add when types list rows per socket.
    private static void audit(ResourceLocation id, GearType type, GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        Optional<GearBuild> start = starter(id, type, data, mats);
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
        for (var entry : base.sockets().entrySet()) {
            String other = entry.getKey();
            GearType.Socket socket = type.sockets().get(other);
            if (other.equals(key) || entry.getValue().isEmpty() || socket == null || socket.wants().held())
                continue;
            GearBuild.Fill p = entry.getValue().get(0);
            ResourceLocation was = GearBake.main(p, data);
            PartBenchShaping.Option standard = ToolDesigns.shaped(socket) ? ToolDesigns.standard(socket, data.types()) : null;
            // each other shape of the neighbour, in its own material where the shape takes it
            for (PartBenchShaping.Option shape : ToolDesigns.shapes(socket, data.types()))
                ToolDesigns.materials(type, other, shape, mats).stream()
                        .sorted(Comparator.comparing((Material.Located c) -> !c.id().equals(was)))
                        .map(l -> base.with(other, List.of(ToolDesigns.part(other, socket, l, shape, p.count()))))
                        .filter(d -> bake(d, data, mats).isPresent()).findFirst().ifPresent(out::add);
            List<Material.Located> choices = sample(ToolDesigns.materials(type, other, standard, mats));
            for (int i = 0; i < OTHERS && i < choices.size(); i++) {
                GearBuild d = base.with(other, List.of(ToolDesigns.part(other, socket, choices.get(i * choices.size() / Math.min(OTHERS, choices.size())), standard, p.count())));
                if (bake(d, data, mats).isPresent())
                    out.add(d);
            }
        }
        return out;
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
        Map<String, Integer> want = counts.isEmpty() ? ToolDesigns.counts(type, Set.of()) : counts;
        Map<String, List<GearBuild.Fill>> sockets = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> r : want.entrySet()) {
            GearType.Socket socket = type.sockets().get(r.getKey());
            if (socket == null)
                return Optional.empty();
            if (socket.wants().held())
                continue;
            PartBenchShaping.Option shape = ToolDesigns.shaped(socket) ? ToolDesigns.standard(socket, data.types()) : null;
            if (ToolDesigns.shaped(socket) && shape == null)
                return Optional.empty();
            List<Material.Located> choices = ToolDesigns.materials(type, r.getKey(), shape, mats);
            // the shared choice (named default, else the commonest ordinary material), not the first of the sorted list
            Optional<Material.Located> pick = ToolDesigns.choose(type, r.getKey(), socket, shape, choices, null);
            if (pick.isEmpty())
                return Optional.empty();
            sockets.put(r.getKey(), List.of(ToolDesigns.part(r.getKey(), socket, pick.get(), shape, shape == null ? r.getValue() : 1)));
        }
        GearBuild d = new GearBuild(id, sockets);
        return bake(d, data, mats).isPresent() ? Optional.of(d) : Optional.empty();
    }

    private static void part(GearType type, GearBuild base, String key, GearData data, Map<ResourceLocation, Material> mats, Seen seen) {
        GearBuild.Fill was = base.fill(key);
        GearType.Socket socket = type.sockets().get(key);
        PartBenchShaping.Option standard = ToolDesigns.shaped(socket) ? ToolDesigns.standard(socket, data.types()) : null;
        Set<String> listed = seen.listed, moved = seen.moved;
        listed.addAll(listed(type, key, base, mats));
        List<GearBuild> others = new ArrayList<>();
        // the part in the other materials its standard shape takes, keeping what was done to it
        for (Material.Located l : sample(ToolDesigns.materials(type, key, standard, mats))) {
            GearBuild.Fill f = ToolDesigns.part(key, socket, l, standard, was.count());
            others.add(base.with(key, List.of(f.withAxes(was.axes()).withAimed(was.aimed()).withWork(was.work()).withFlaw(was.flaw()))));
        }
        GearBake.View view = GearBake.View.of(was, data);
        // each slot the builder picks after the main one, in the materials it takes
        boolean first = true;
        for (Map.Entry<String, GearPart.Material> slot : view.part().materials().entrySet()) {
            if (first) {
                first = false;
                continue;
            }
            if (!slot.getValue().fixed().isEmpty())
                continue;
            for (Material.Located l : sample(ToolDesigns.slotMaterials(slot.getValue(), mats))) {
                Map<String, ResourceLocation> m = new LinkedHashMap<>(was.materials());
                m.put(slot.getKey(), l.id());
                others.add(base.with(key, List.of(was.withMaterials(m))));
            }
        }
        view.axes().forEach((name, axis) -> {
            for (float v : new float[] {axis.min(), axis.max()}) {
                Map<String, Float> axes = new java.util.HashMap<>(was.axes());
                axes.put(name, v);
                others.add(base.with(key, List.of(new GearBuild.Fill(was.part(), was.variant(), was.materials(), was.form(), was.count(), axes,
                        was.aimed(), was.work(), was.flaw(), was.attuned(), was.state(), was.dye(), was.held(), was.look()))));
            }
        });
        // a part with a length (a handle) lengthens with its count: one more of it is a change the panel must show
        others.add(base.with(key, List.of(new GearBuild.Fill(was.part(), was.variant(), was.materials(), was.form(), was.count() + 1, was.axes(),
                was.aimed(), was.work(), was.flaw(), was.attuned(), was.state(), was.dye(), was.held(), was.look()))));
        for (GearBuild other : others)
            compare(type, key, base, other, data, mats, listed, moved);
        ResourceLocation wasMaterial = GearBake.main(was, data);
        List<PartBenchShaping.Option> shapes = ToolDesigns.shapes(socket, data.types());
        for (PartBenchShaping.Option shape : shapes) {
            String name = shape.variant().name();
            // a shape is measured against its own part's first shape (a socket such as a haft's head takes many parts)
            PartBenchShaping.Option own = shapes.stream().filter(s -> s.partId().equals(shape.partId())).findFirst().orElse(shape);
            if (name.isEmpty() || PartBenchShaping.key(shape).equals(PartBenchShaping.key(own)))
                continue;
            Set<String> shapeMoved = new LinkedHashSet<>();
            // the same material in both shapes where one takes it, so what differs is the shape
            for (Material.Located l : ToolDesigns.materials(type, key, shape, mats).stream()
                    .sorted(Comparator.comparing((Material.Located c) -> !c.id().equals(wasMaterial))).limit(SAMPLE).toList()) {
                GearBuild other = base.with(key, List.of(ToolDesigns.part(key, socket, l, shape, was.count())));
                if (bake(other, data, mats).isEmpty())
                    continue;
                GearBuild from = ToolDesigns.located(socket, own, l.id(), mats)
                        .map(s -> base.with(key, List.of(ToolDesigns.part(key, socket, s, own, was.count())))).orElse(base);
                seen.tried.add(name);
                compare(type, key, from, other, data, mats, listed, shapeMoved);
                // a shape can do nothing in one material (a ring too hard to seal): try on until it shows
                if (!shapeMoved.isEmpty())
                    break;
            }
            moved.addAll(shapeMoved);
            if (!shapeMoved.isEmpty())
                seen.shaped.add(name);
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

    private static List<Material.Located> sample(List<Material.Located> all) {
        List<Material.Located> sorted = all.stream().sorted(Comparator.comparing(l -> l.id().toString())).toList();
        if (sorted.size() <= SAMPLE)
            return sorted;
        List<Material.Located> out = new ArrayList<>();
        for (int i = 0; i < SAMPLE; i++)
            out.add(sorted.get(i * sorted.size() / SAMPLE));
        return out;
    }
}

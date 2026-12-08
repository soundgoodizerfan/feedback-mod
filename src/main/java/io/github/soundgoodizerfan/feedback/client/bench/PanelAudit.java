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

import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularModifiers;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.process.ClientMaterials;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * Does the Blueprint Table's figure panel say anything about the part picked? Every part of every modular type is changed (material, slot,
 * shape, axis, on or off) and the rows the panel would list for it are compared. Run headless by {@code scripts/check_blueprint_panel.py};
 * lives here because the panel's numbers ({@link BenchUses}) do.
 * <ul>
 * <li>FAIL dead: nothing the part is changed by moves any listed row.</li>
 * <li>FAIL claim: a row the type's {@code measures} names for this part never moves with it.</li>
 * <li>FAIL variant: a shape of the part leaves every listed row where the standard shape has it.</li>
 * <li>FAIL idle: a row the type always shows that no part moves.</li>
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
    /** The state of a food part that went wrong. */
    private static final Map<String, Float> SPOILT = Map.of("charred", 1f, "pathogen", 1f, "toxin", 1f, "fat", 1f, "fibre", 1f,
            "hunger", 20f, "saturation", 20f,
            "cut", 2f);
    /** The modifier chips under the rows: part of the panel, listed for every part. */
    private static final String CHIPS = "chips";

    private PanelAudit() {
    }

    public static List<String> run(Map<ResourceLocation, ModularType> types, Map<ResourceLocation, Material> materials, Level level) {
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
        // the board bakes drawings: no components, no ladled serving
        ModularBake.drawing(true);
        ClientMaterials.set(materials);
        Map<ResourceLocation, Material> mats = ClientMaterials.get();
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : types.keySet().stream().sorted().toList()) {
            ModularType type = types.get(id);
            if (type.face() || type.patterns().isEmpty())
                continue;
            try {
                audit(id, type, types, mats, out);
            } catch (RuntimeException | LinkageError e) {
                out.add("FAIL " + id.getPath() + ": audit threw " + e );
            }
        }
        ModularBake.drawing(false);
        return out;
    }

    /** What the builds tried so far say about one part. */
    private static final class Seen {
        final Set<String> listed = new LinkedHashSet<>(), moved = new LinkedHashSet<>(), tried = new LinkedHashSet<>(), shaped = new LinkedHashSet<>();
    }

    private static void audit(ResourceLocation id, ModularType type, Map<ResourceLocation, ModularType> types,
                              Map<ResourceLocation, Material> mats, List<String> out) {
        Set<String> shownEver = new LinkedHashSet<>(), movedEver = new LinkedHashSet<>();
        List<ModularType.Assembly> assemblies = new ArrayList<>(type.assembliesUpTo(type.extras().size() > 4 ? 1 : type.extras().size()));
        assemblies.removeIf(a -> a.counts().keySet().stream().anyMatch(k -> type.roles().get(k).component()));
        // the plain forms of every pattern before their extras, so a part's other patterns are reached within its builds
        assemblies.sort(Comparator.comparingInt(a -> a.counts().size()));
        Map<Map<String, Integer>, Optional<ModularDesign>> drawn = new java.util.HashMap<>();
        for (String key : type.order()) {
            ModularType.Role role = type.roles().get(key);
            if (role.component())
                continue;
            Seen seen = new Seen();
            // a part laid on after the rest (a finish) is in no assembly: add it to each
            boolean after = role.after();
            // a meal is tried with its finish on, which is also the only way a container is ever overfull
            List<String> finishes = type.family() != ModularType.Family.DISH ? List.of()
                    : type.order().stream().filter(k -> type.roles().get(k).after()).toList();
            int builds = 0;
            // one build does not show everything (a nozzle's reach needs a drive, a cap hides a collar): try others until nothing is left unmoved
            for (ModularType.Assembly a : assemblies) {
                if (!after && !a.counts().containsKey(key))
                    continue;
                Map<String, Integer> counts = new LinkedHashMap<>(a.counts());
                if (after)
                    counts.put(key, role.bulk());
                finishes.forEach(k -> counts.put(k, type.roles().get(k).bulk()));
                Optional<ModularDesign> base = drawn.computeIfAbsent(counts, c -> draw(id, type, c, types, mats));
                if (base.isEmpty())
                    continue;
                for (ModularDesign d : builds == 0 ? varied(type, key, base.get(), types, mats) : List.of(base.get())) {
                    part(type, d, key, types, mats, seen);
                    builds++;
                    if (builds >= BUILDS || settled(type, key, seen))
                        break;
                }
                if (builds >= BUILDS || settled(type, key, seen))
                    break;
            }
            if (builds == 0) {
                out.add("WARN " + id.getPath() + " " + role.name() + ": no drawing bakes with it, not audited");
                continue;
            }
            report(id.getPath() + " " + role.name(), type, key, seen, out);
            shownEver.addAll(seen.listed);
            movedEver.addAll(seen.moved);
        }
        for (String m : type.measures().show())
            // a component holds an item of its own (a robot's brain), which no material swap reaches
            if (!m.startsWith(ModularMeasures.AXIS) && shownEver.contains(m) && !movedEver.contains(m) && !ofComponent(type, m))
                out.add("FAIL " + id.getPath() + ": idle row '" + m + "', no part moves it");
    }

    private static boolean ofComponent(ModularType type, String measure) {
        return type.measures().roles().entrySet().stream().anyMatch(e -> type.roles().get(e.getKey()).component() && e.getValue().contains(measure));
    }

    /** {@code base}, then {@code base} with each other part in a few other shapes and materials: one build may sit on a cap or under a floor. */
    private static List<ModularDesign> varied(ModularType type, String key, ModularDesign base, Map<ResourceLocation, ModularType> types,
                                              Map<ResourceLocation, Material> mats) {
        List<ModularDesign> out = new ArrayList<>(List.of(base));
        for (ModularDesign.Part p : base.parts()) {
            if (p.role().equals(key))
                continue;
            ModularType.Role role = type.roles().get(p.role());
            PartBenchShaping.Option standard = ToolDesigns.standard(role, types);
            for (PartBenchShaping.Option shape : ToolDesigns.shapes(role, types))
                ToolDesigns.materials(type, p.role(), shape, mats).stream()
                        .sorted(Comparator.comparing((Material.Located c) -> !c.id().equals(p.material())))
                        .map(l -> base.withPart(ToolDesigns.part(p.role(), l, shape, p.count())))
                        .filter(d -> bake(d, type, mats).isPresent()).findFirst().ifPresent(out::add);
            List<Material.Located> choices = sample(ToolDesigns.materials(type, p.role(), standard, mats));
            for (int i = 0; i < OTHERS && i < choices.size(); i++) {
                ModularDesign d = base.withPart(ToolDesigns.part(p.role(), choices.get(i * choices.size() / Math.min(OTHERS, choices.size())), standard, p.count()));
                if (bake(d, type, mats).isPresent())
                    out.add(d);
            }
        }
        return out;
    }

    private static List<String> claimed(ModularType type, String key) {
        List<String> claimed = new ArrayList<>(type.measures().roles().getOrDefault(key, List.of()));
        claimed.addAll(type.measures().addons().getOrDefault(key, List.of()));
        claimed.removeIf(m -> m.startsWith(ModularMeasures.AXIS));
        return claimed;
    }

    private static boolean settled(ModularType type, String key, Seen seen) {
        return seen.moved.stream().anyMatch(m -> !m.startsWith(ModularMeasures.AXIS) && !m.equals("mass"))
                && seen.shaped.containsAll(seen.tried) && claimed(type, key).stream().allMatch(m -> !seen.listed.contains(m) || seen.moved.contains(m));
    }

    /** A part cut from gem stock holds a stone: its panel must say what the stone is to magic, not only what it weighs. */
    private static boolean gemRole(ModularType type, String key) {
        ModularType.Role r = type.roles().get(key);
        return r != null && r.stockForms().contains("@gem");
    }

    private static void report(String where, ModularType type, String key, Seen seen, List<String> out) {
        for (String variant : seen.tried)
            if (!seen.shaped.contains(variant))
                out.add("FAIL " + where + ": variant '" + variant + "' moves no listed row");
        Set<String> real = new LinkedHashSet<>(seen.moved);
        real.removeIf(m -> m.startsWith(ModularMeasures.AXIS));
        if (real.isEmpty())
            out.add("FAIL " + where + ": dead, moves none of " + seen.listed);
        else if (real.stream().allMatch(m -> m.equals("mass")))
            out.add((gemRole(type, key) ? "FAIL gem " : "WARN ") + where + ": weight only, moves nothing listed but mass of " + seen.listed);
        for (String m : claimed(type, key))
            if (seen.listed.contains(m) && !seen.moved.contains(m))
                out.add("FAIL " + where + ": claim '" + m + "' never moves with it");
    }

    /** The assembly drawn plainly: each role its default material (else the first that bakes with the rest), standard shape. */
    private static Optional<ModularDesign> draw(ResourceLocation id, ModularType type, Map<String, Integer> counts,
                                                Map<ResourceLocation, ModularType> types, Map<ResourceLocation, Material> mats) {
        List<ModularDesign.Part> parts = new ArrayList<>();
        for (Map.Entry<String, Integer> r : counts.entrySet()) {
            ModularType.Role role = type.roles().get(r.getKey());
            PartBenchShaping.Option shape = ToolDesigns.standard(role, types);
            if (ToolDesigns.shaped(role) && shape == null)
                return Optional.empty();
            List<Material.Located> choices = ToolDesigns.materials(type, r.getKey(), shape, mats);
            ResourceLocation wanted = type.defaults().get(r.getKey());
            Optional<Material.Located> pick = choices.stream().filter(c -> c.id().equals(wanted)).findFirst()
                    // a meal part is drawn as a food where it can be: a pinch of salt fills nothing
                    .or(() -> choices.stream().filter(c -> type.family() == ModularType.Family.DISH && c.material().food().isPresent()).findFirst())
                    .or(() -> choices.stream().findFirst());
            if (pick.isEmpty())
                return Optional.empty();
            parts.add(ToolDesigns.part(r.getKey(), pick.get(), shape, r.getValue()));
        }
        ModularDesign d = new ModularDesign(id, parts, Edge.STANDARD);
        return bake(d, type, mats).isPresent() ? Optional.of(d) : Optional.empty();
    }

    private static void part(ModularType type, ModularDesign base, String key, Map<ResourceLocation, ModularType> types,
                             Map<ResourceLocation, Material> mats, Seen seen) {
        ModularType.Role role = type.roles().get(key);
        ModularDesign.Part was = base.part(key);
        PartBenchShaping.Option standard = ToolDesigns.standard(role, types);
        Set<String> listed = seen.listed, moved = seen.moved;
        listed.addAll(listed(type, key, base, mats));
        List<ModularDesign> others = new ArrayList<>();
        for (Material.Located l : sample(ToolDesigns.materials(type, key, standard, mats)))
            others.add(base.withPart(ToolDesigns.part(key, l, standard, was.count()).withMeasures(was.measures())));
        var shaping = role.shapingOf(was);
        if (shaping.isPresent())
            for (int i = 1; i < shaping.get().slots().size(); i++) {
                ModularType.PartSlot slot = shaping.get().slots().get(i);
                if (slot.standard().isPresent())
                    continue;
                for (Material.Located l : sample(ToolDesigns.slotMaterials(slot, shaping.get(), mats))) {
                    var slots = new java.util.HashMap<>(was.measures().slots());
                    slots.put(slot.name(), new io.github.soundgoodizerfan.feedback.process.Measures.Slot(l.id(), l.form()));
                    others.add(base.withPart(was.withMeasures(was.measures().withSlots(slots))));
                }
            }
        role.axesFor(was).forEach((name, axis) -> {
            for (float v : new float[] {axis.min(), axis.max()})
                others.add(base.withPart(was.withMeasures(was.measures().withAxis(name, v))));
        });
        // a part with a length (a handle) lengthens with its count: one more of it is a change the panel must show
        if (role.length() > 0)
            others.add(base.withPart(new ModularDesign.Part(key, was.material(), was.form(), was.count() + 1, was.kind(), was.variant(), was.flaw(),
                    was.measures(), was.sub())));
        // a part shaped by hand, not on the board (a dough), still comes off the bench in its shapes
        if (!ToolDesigns.shaped(role))
            for (ModularType.Shaping s : type.shapes())
                for (ModularType.Variant v : s.variants())
                    others.add(base.withPart(new ModularDesign.Part(key, was.material(), was.form(), was.count(), "", v.name(), 0)));
        // a built meal carries what cooking did to its food, which the drawing's clean parts do not
        if (type.family() == ModularType.Family.DISH)
            others.add(base.withPart(was.withMeasures(was.measures().withState(SPOILT))));
        for (ModularDesign other : others)
            compare(type, key, base, other, mats, listed, moved);

        for (PartBenchShaping.Option shape : ToolDesigns.shapes(role, types)) {
            String name = shape.variant().name();
            if (name.isEmpty())
                continue;
            Set<String> shapeMoved = new LinkedHashSet<>();
            // the same material in both shapes where one takes it, so what differs is the shape
            for (Material.Located l : ToolDesigns.materials(type, key, shape, mats).stream()
                    .sorted(Comparator.comparing((Material.Located c) -> !c.id().equals(was.material()))).limit(SAMPLE).toList()) {
                ModularDesign other = base.withPart(ToolDesigns.part(key, l, shape, was.count()));
                if (bake(other, type, mats).isEmpty())
                    continue;
                ModularDesign from = ToolDesigns.located(role, standard, l.id(), mats)
                        .map(s -> base.withPart(ToolDesigns.part(key, s, standard, was.count()))).orElse(base);
                seen.tried.add(name);
                compare(type, key, from, other, mats, listed, shapeMoved);
                // a shape can do nothing in one material (a ring too hard to seal): try on until it shows
                if (!shapeMoved.isEmpty())
                    break;
            }
            moved.addAll(shapeMoved);
            if (!shapeMoved.isEmpty())
                seen.shaped.add(name);
        }

        // an optional part: fitting it counts as a change
        if (type.optionals().contains(key)) {
            ModularDesign without = base.withParts(base.parts().stream().filter(p -> !p.role().equals(key)).toList());
            if (bake(without, type, mats).isPresent())
                compare(type, key, without, base, mats, listed, moved);
        }
    }

    /** The row ids the panel lists for {@code key} picked: what the type's measures name, else everything the build has. */
    private static Set<String> listed(ModularType type, String key, ModularDesign d, Map<ResourceLocation, Material> mats) {
        List<String> ids = ModularMeasures.show(type, key, d);
        if (!ids.isEmpty())
            return new LinkedHashSet<>(ids);
        Set<String> all = new LinkedHashSet<>();
        bake(d, type, mats).ifPresent(f -> {
            for (ModularFigures.Fig g : ModularFigures.Fig.values())
                if (f.get(g) != 0)
                    all.add(ModularMeasures.id(g));
        });
        BenchUses.of(d, type).forEach(u -> all.add(u.id()));
        return all;
    }

    private static void compare(ModularType type, String key, ModularDesign from, ModularDesign to, Map<ResourceLocation, Material> mats,
                                Set<String> listed, Set<String> moved) {
        if (bake(from, type, mats).isEmpty() || bake(to, type, mats).isEmpty())
            return;
        Set<String> here = listed(type, key, to, mats);
        listed.addAll(here);
        Set<String> ids = new LinkedHashSet<>(here);
        ids.addAll(listed(type, key, from, mats));
        ids.add(CHIPS);
        Map<String, String> a = values(type, from, mats), b = values(type, to, mats);
        for (String id : ids)
            if (!java.util.Objects.equals(a.get(id), b.get(id)))
                moved.add(id);
    }

    /** Every row the panel could read off {@code d}, as it would print. */
    private static Map<String, String> values(ModularType type, ModularDesign d, Map<ResourceLocation, Material> mats) {
        Map<String, String> out = new LinkedHashMap<>();
        bake(d, type, mats).ifPresent(f -> {
            for (ModularFigures.Fig g : ModularFigures.Fig.values())
                if (f.get(g) != 0)
                    out.put(ModularMeasures.id(g), Float.toString(f.get(g)));
        });
        for (BenchUses.Use u : BenchUses.of(d, type))
            out.put(u.id(), u.value() + " " + u.line().getString());
        bake(d, type, mats).ifPresent(f -> out.put(CHIPS, ModularModifiers.of(d, type, f).stream()
                .map(m -> m.name().getString() + m.gloss()).collect(java.util.stream.Collectors.joining(";"))));
        return out;
    }

    /** A bake that throws for a material it cannot read counts as no bake. */
    private static Optional<ModularFigures> bake(ModularDesign d, ModularType type, Map<ResourceLocation, Material> mats) {
        try {
            return ModularBake.bake(d, type, mats, 0);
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

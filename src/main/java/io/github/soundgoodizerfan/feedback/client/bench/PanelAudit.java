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
 * <li>WARN weight: the only listed row the part moves is its mass.</li>
 * </ul>
 */
public final class PanelAudit {

    /** Most materials tried per part, spread evenly through the sorted choices. */
    private static final int SAMPLE = 400;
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
        return out;
    }

    private static void audit(ResourceLocation id, ModularType type, Map<ResourceLocation, ModularType> types,
                              Map<ResourceLocation, Material> mats, List<String> out) {
        Set<String> done = new LinkedHashSet<>(), shownEver = new LinkedHashSet<>(), movedEver = new LinkedHashSet<>();
        for (ModularType.Assembly a : type.assembliesUpTo(type.extras().size() > 4 ? 1 : type.extras().size())) {
            if (done.containsAll(a.counts().keySet()) || a.counts().keySet().stream().anyMatch(k -> type.roles().get(k).component()))
                continue;
            Optional<ModularDesign> base = draw(id, type, a.counts(), types, mats);
            if (base.isEmpty())
                continue;
            for (String role : a.counts().keySet())
                if (done.add(role))
                    part(id, type, base.get(), a.counts(), role, types, mats, out, shownEver, movedEver);
        }
        for (String role : type.order())
            if (!type.roles().get(role).component() && !done.contains(role))
                out.add("WARN " + id.getPath() + " " + type.roles().get(role).name() + ": no drawing bakes with it, not audited");
        for (String m : type.measures().show())
            if (!m.startsWith(ModularMeasures.AXIS) && shownEver.contains(m) && !movedEver.contains(m))
                out.add("FAIL " + id.getPath() + ": idle row '" + m + "', no part moves it");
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
            Optional<Material.Located> pick = choices.stream().filter(c -> c.id().equals(wanted)).findFirst().or(() -> choices.stream().findFirst());
            if (pick.isEmpty())
                return Optional.empty();
            parts.add(ToolDesigns.part(r.getKey(), pick.get(), shape, r.getValue()));
        }
        ModularDesign d = new ModularDesign(id, parts, Edge.STANDARD);
        return bake(d, type, mats).isPresent() ? Optional.of(d) : Optional.empty();
    }

    private static void part(ResourceLocation id, ModularType type, ModularDesign base, Map<String, Integer> counts, String key,
                             Map<ResourceLocation, ModularType> types, Map<ResourceLocation, Material> mats, List<String> out,
                             Set<String> shownEver, Set<String> movedEver) {
        ModularType.Role role = type.roles().get(key);
        ModularDesign.Part was = base.part(key);
        PartBenchShaping.Option standard = ToolDesigns.standard(role, types);
        String where = id.getPath() + " " + role.name();
        Set<String> listed = new LinkedHashSet<>(listed(type, key, base, mats));
        Set<String> moved = new LinkedHashSet<>();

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
        for (ModularDesign other : others)
            compare(type, key, base, other, mats, listed, moved);

        for (PartBenchShaping.Option shape : ToolDesigns.shapes(role, types)) {
            if (shape.variant().name().isEmpty())
                continue;
            Set<String> shapeMoved = new LinkedHashSet<>();
            boolean tried = false;
            // the same material in both shapes where one takes it, so what differs is the shape
            for (Material.Located l : ToolDesigns.materials(type, key, shape, mats).stream()
                    .sorted(Comparator.comparing((Material.Located c) -> !c.id().equals(was.material()))).limit(SAMPLE).toList()) {
                ModularDesign other = base.withPart(ToolDesigns.part(key, l, shape, was.count()));
                if (bake(other, type, mats).isEmpty())
                    continue;
                ModularDesign from = ToolDesigns.located(role, standard, l.id(), mats)
                        .map(s -> base.withPart(ToolDesigns.part(key, s, standard, was.count()))).orElse(base);
                tried = true;
                compare(type, key, from, other, mats, listed, shapeMoved);
                break;
            }
            moved.addAll(shapeMoved);
            if (tried && shapeMoved.isEmpty())
                out.add("FAIL " + where + ": variant '" + shape.variant().name() + "' moves no listed row");
        }

        // an optional part: fitting it counts as a change
        Set<String> fitted = new LinkedHashSet<>();
        if (type.optionals().contains(key)) {
            ModularDesign without = base.withParts(base.parts().stream().filter(p -> !p.role().equals(key)).toList());
            if (bake(without, type, mats).isPresent())
                compare(type, key, without, base, mats, listed, fitted);
        }
        moved.addAll(fitted);

        shownEver.addAll(listed);
        movedEver.addAll(moved);
        Set<String> real = new LinkedHashSet<>(moved);
        real.removeIf(m -> m.startsWith(ModularMeasures.AXIS));
        if (real.isEmpty())
            out.add("FAIL " + where + ": dead, moves none of " + listed);
        else if (real.stream().allMatch(m -> m.equals("mass")))
            out.add("WARN " + where + ": weight only, moves nothing listed but mass of " + listed);
        List<String> claimed = new ArrayList<>(type.measures().roles().getOrDefault(key, List.of()));
        claimed.addAll(type.measures().addons().getOrDefault(key, List.of()));
        for (String m : claimed)
            if (!m.startsWith(ModularMeasures.AXIS) && listed.contains(m) && !moved.contains(m))
                out.add("FAIL " + where + ": claim '" + m + "' never moves with it");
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

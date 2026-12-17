// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBehaviours;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * The finished item a found relic becomes: the {@code build} of its relic file ({@link Material.Build}) read against the modular data and
 * turned into a {@link GearBuild}. A relic is a specific named thing, so its shape is authored, never rolled. A build that names something
 * the data does not have, or does not bake, is a load-time error naming the relic file; {@link #audit} reports every relic, as
 * {@code Modular types: ...} lines the gear audit check reads.
 */
public final class RelicBuilds {

    private RelicBuilds() {
    }

    /** The build and every problem found making it; the build is empty when there is any problem. */
    public record Made(Optional<GearBuild> build, List<String> problems) {
    }

    /** The form a relic's own part is made from when its file does not name one. */
    private static final String RELIC_FORM = "ingot";

    public static Made make(ResourceLocation relicId, Material relic, GearData data, Map<ResourceLocation, Material> materials) {
        Optional<Material.Build> authored = relic.get(MaterialFacets.RELIC).flatMap(Material.Relic::build);
        if (authored.isEmpty())
            return new Made(Optional.empty(), List.of());
        List<String> problems = new ArrayList<>();
        Material.Build build = authored.get();
        String at = "relic " + relicId + ": ";
        GearType type = data.types().get(build.type());
        if (type == null)
            return new Made(Optional.empty(), List.of(at + "build type " + build.type() + " is not a modular type"));
        if (!BuiltInRegistries.ITEM.containsKey(build.type()))
            problems.add(at + "build type " + build.type() + " has no item");
        String form = relic.get(MaterialFacets.RELIC).get().form();
        ResourceLocation relicPart = Feedback.id(form);
        if (!data.parts().containsKey(relicPart))
            problems.add(at + "relic form " + form + " is not a modular part");
        build.sockets().keySet().stream().filter(s -> !type.sockets().containsKey(s))
                .forEach(s -> problems.add(at + "type " + build.type() + " has no socket " + s));
        long own = build.sockets().values().stream().filter(s -> s.part().isEmpty()).count();
        if (own != 1)
            problems.add(at + "exactly one socket leaves out its part (the relic's own), found " + own);
        Map<String, List<GearBuild.Fill>> parts = new LinkedHashMap<>();
        for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet()) {
            Material.BuildSocket entry = build.sockets().get(e.getKey());
            GearType.Socket socket = e.getValue();
            if (entry == null) {
                if (!socket.optional() && socket.min() > 0)
                    problems.add(at + "required socket " + e.getKey() + " is not filled");
                continue;
            }
            if (entry.count() < 1 || entry.count() > Math.max(1, socket.max()))
                problems.add(at + "socket " + e.getKey() + " count " + entry.count() + " is outside " + socket.min() + " to " + socket.max());
            GearBuild.Fill fill = fill(at, relicId, relic, e.getKey(), socket, entry, relicPart, form, data, materials, problems);
            if (fill != null)
                parts.put(e.getKey(), List.of(fill));
        }
        if (!problems.isEmpty())
            return new Made(Optional.empty(), problems);
        GearBuild out = new GearBuild(build.type(), parts);
        try {
            if (GearBehaviours.bake(out, data, materials, 0, Edge.STANDARD, false).isEmpty())
                return new Made(Optional.empty(), List.of(at + "the build does not bake"));
        } catch (RuntimeException ex) {
            return new Made(Optional.empty(), List.of(at + "the build does not bake (" + ex + ")"));
        }
        return new Made(Optional.of(out), List.of());
    }

    private static GearBuild.Fill fill(String at, ResourceLocation relicId, Material relic, String name, GearType.Socket socket,
                                       Material.BuildSocket entry, ResourceLocation relicPart, String relicForm, GearData data,
                                       Map<ResourceLocation, Material> materials, List<String> problems) {
        String where = at + "socket " + name + ": ";
        boolean own = entry.part().isEmpty();
        ResourceLocation partId = own ? relicPart : entry.part().get();
        GearPart part = data.parts().get(partId);
        if (part == null) {
            problems.add(where + "unknown part " + partId);
            return null;
        }
        if (!socket.wants().answeredBy(part)) {
            problems.add(where + "part " + partId + " does not fit it");
            return null;
        }
        PartBenchShaping.Option shape = null;
        if (ToolDesigns.shaped(socket)) {
            List<PartBenchShaping.Option> ofPart = ToolDesigns.shapes(socket, data.types()).stream().filter(o -> o.partId().equals(partId)).toList();
            shape = entry.variant().isEmpty() ? ofPart.stream().findFirst().orElse(null)
                    : ofPart.stream().filter(o -> o.variant().name().equals(entry.variant())).findFirst().orElse(null);
            if (shape == null) {
                problems.add(where + "part " + partId + " has no variant '" + entry.variant() + "' this socket takes (it has "
                        + ofPart.stream().map(o -> o.variant().name()).toList() + ")");
                return null;
            }
            if (entry.count() > 1)
                problems.add(where + "a shaped part is one; count applies to raw stock");
        } else if (!entry.variant().isEmpty())
            problems.add(where + "raw stock has no variants");
        ResourceLocation id = own ? relicId : entry.material().orElse(null);
        if (id == null) {
            problems.add(where + "names no material");
            return null;
        }
        Material m = own ? relic : materials.get(id);
        if (m == null) {
            problems.add(where + "unknown material " + id);
            return null;
        }
        Optional<Material.Located> located = own ? Optional.of(new Material.Located(id, m, entry.form().orElse(RELIC_FORM))) : ToolDesigns.located(socket, shape, id, materials);
        if (located.isEmpty()) {
            problems.add(where + "material " + id + " cannot fill it as " + partId + (shape == null ? "" : "/" + shape.variant().name()));
            return null;
        }
        GearBuild.Fill made = ToolDesigns.part(name, socket, located.get(), shape, entry.count());
        if (!made.part().equals(partId) && shape == null && !own)
            problems.add(where + "raw stock fills it as " + made.part() + ", not " + partId);
        Map<String, ResourceLocation> slots = new LinkedHashMap<>(made.materials());
        for (Map.Entry<String, ResourceLocation> o : entry.materials().entrySet()) {
            if (!part.materials().containsKey(o.getKey())) {
                problems.add(where + "part " + partId + " has no material slot " + o.getKey() + " (it has " + part.materials().keySet() + ")");
                continue;
            }
            if (!materials.containsKey(o.getValue()))
                problems.add(where + "unknown material " + o.getValue() + " in slot " + o.getKey());
            slots.put(o.getKey(), o.getValue());
        }
        made = made.withMaterials(slots);
        String variant = made.variant();
        Map<String, Float> axes = new LinkedHashMap<>();
        for (Map.Entry<String, Float> a : entry.axes().entrySet()) {
            GearAxis axis = part.axes().get(a.getKey());
            if (axis == null)
                problems.add(where + "part " + partId + " has no axis " + a.getKey() + " (it has " + part.axes().keySet() + ")");
            else if (!axis.applies(variant))
                problems.add(where + "axis " + a.getKey() + " does not apply to variant '" + variant + "'");
            else if (a.getValue() < axis.min() || a.getValue() > axis.max())
                problems.add(where + "axis " + a.getKey() + " " + a.getValue() + " is outside " + axis.min() + " to " + axis.max());
            else
                axes.put(a.getKey(), a.getValue());
        }
        made = made.withAxes(axes);
        if (entry.dye().isPresent())
            made = made.withDye(entry.dye().get());
        return made;
    }

    /** Every relic with a build: its problems, as lines for the gear audit. */
    public static List<String> audit(GearData data, Map<ResourceLocation, Material> materials) {
        List<String> out = new ArrayList<>();
        Map<ResourceLocation, Material> all = new java.util.TreeMap<>(materials);
        io.github.soundgoodizerfan.feedback.process.MaterialTable.skippedRelics().forEach(all::putIfAbsent);
        all.forEach((id, m) -> {
            if (m.get(MaterialFacets.RELIC).isEmpty())
                return;
            Made made = make(id, m, data, all);
            made.problems().forEach(p -> out.add(p));
            // A relic that accepts foreign items must be built: the item becomes exactly that, never a roll.
            if (m.get(MaterialFacets.RELIC).get().build().isEmpty() && !m.get(MaterialFacets.ACCEPTS).isEmpty())
                out.add("relic " + id + ": accepts items but has no build");
        });
        return out;
    }

    /** The build a found item becomes when a relic accepts it, if that relic has an authored build that holds. */
    public static Optional<GearBuild> forItem(Material.Located located, GearData data, Map<ResourceLocation, Material> materials) {
        if (located.material().get(MaterialFacets.RELIC).flatMap(Material.Relic::build).isEmpty())
            return Optional.empty();
        Made made = make(located.id(), located.material(), data, materials);
        made.problems().forEach(p -> Feedback.LOGGER.error("Modular types: {}", p));
        return made.build();
    }
}

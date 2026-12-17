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
 * The finished item a found relic becomes: the {@code build} of its relic file (a plain {@link GearBuild}) checked against the modular data. A relic is a specific named thing, so its shape is authored, never rolled. A build that names something
 * the data does not have, or does not bake, is a load-time error naming the relic file; {@link #audit} reports every relic, as
 * {@code Modular types: ...} lines the gear audit check reads.
 */
public final class RelicBuilds {

    private RelicBuilds() {
    }

    /** The build and every problem found making it; the build is empty when there is any problem. */
    public record Made(Optional<GearBuild> build, List<String> problems) {
    }

    public static Made make(ResourceLocation relicId, Material relic, GearData data, Map<ResourceLocation, Material> materials) {
        Optional<GearBuild> authored = relic.get(MaterialFacets.RELIC).flatMap(Material.Relic::build);
        if (authored.isEmpty())
            return new Made(Optional.empty(), List.of());
        List<String> problems = new ArrayList<>();
        GearBuild build = authored.get();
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
        long own = build.sockets().values().stream().flatMap(List::stream).filter(f -> f.part().equals(relicPart)).count();
        if (own != 1)
            problems.add(at + "exactly one fill is the relic's own part " + relicPart + ", found " + own);
        for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet()) {
            List<GearBuild.Fill> fills = build.sockets().getOrDefault(e.getKey(), List.of());
            GearType.Socket socket = e.getValue();
            if (fills.isEmpty()) {
                if (!socket.optional() && socket.min() > 0)
                    problems.add(at + "required socket " + e.getKey() + " is not filled");
                continue;
            }
            for (GearBuild.Fill fill : fills)
                check(at + "socket " + e.getKey() + ": ", relicId, socket, fill, relicPart, data, materials, problems);
        }
        if (!problems.isEmpty())
            return new Made(Optional.empty(), problems);
        try {
            if (GearBehaviours.bake(build, data, materials, 0, Edge.STANDARD, false).isEmpty())
                return new Made(Optional.empty(), List.of(at + "the build does not bake"));
        } catch (RuntimeException ex) {
            return new Made(Optional.empty(), List.of(at + "the build does not bake (" + ex + ")"));
        }
        return new Made(Optional.of(build), List.of());
    }

    /** One authored fill against the data: its part fits the socket, its slots and axes exist and its materials are known; the relic's own part is made of this relic alone. */
    private static void check(String where, ResourceLocation relicId, GearType.Socket socket, GearBuild.Fill fill, ResourceLocation relicPart,
                              GearData data, Map<ResourceLocation, Material> materials, List<String> problems) {
        GearPart part = data.parts().get(fill.part());
        if (part == null) {
            problems.add(where + "unknown part " + fill.part());
            return;
        }
        if (!socket.wants().answeredBy(part))
            problems.add(where + "part " + fill.part() + " does not fit it");
        if (fill.count() < 1)
            problems.add(where + "count " + fill.count() + " is below 1");
        for (Map.Entry<String, ResourceLocation> o : fill.materials().entrySet()) {
            if (!part.materials().containsKey(o.getKey()))
                problems.add(where + "part " + fill.part() + " has no material slot " + o.getKey() + " (it has " + part.materials().keySet() + ")");
            else if (!materials.containsKey(o.getValue()))
                problems.add(where + "unknown material " + o.getValue() + " in slot " + o.getKey());
            else if (fill.part().equals(relicPart) && !o.getValue().equals(relicId))
                problems.add(where + "the relic's own part must be made of the relic, slot " + o.getKey() + " names " + o.getValue());
        }
        for (String slot : part.materials().keySet())
            if (!fill.materials().containsKey(slot))
                problems.add(where + "part " + fill.part() + " has no material in slot " + slot);
        for (Map.Entry<String, Float> a : fill.axes().entrySet()) {
            GearAxis axis = part.axes().get(a.getKey());
            if (axis == null)
                problems.add(where + "part " + fill.part() + " has no axis " + a.getKey() + " (it has " + part.axes().keySet() + ")");
            else if (!axis.applies(fill.variant()))
                problems.add(where + "axis " + a.getKey() + " does not apply to variant '" + fill.variant() + "'");
            else if (a.getValue() < axis.min() || a.getValue() > axis.max())
                problems.add(where + "axis " + a.getKey() + " " + a.getValue() + " is outside " + axis.min() + " to " + axis.max());
        }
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

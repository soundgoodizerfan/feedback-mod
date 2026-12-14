// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.blueprint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * The one answer to "which material does this part get when nobody has said": every place that draws a part before the player chose its
 * material (the Blueprint board's new part, shape and type, the starter, a specimen, JEI cards, creative tab entries, random designs,
 * {@code /feedback give build}, the figure-reach scan) asks here, so the list's own order (alphabetical, which put alnico first everywhere) is never
 * the choice. The order is:
 * <ol>
 * <li>the material already chosen for that part, if the new shape takes it;</li>
 * <li>the part's own named default: the type's {@code carry.defaults} entry for the socket, then the {@code default_material} of the part's slot
 * (an ordinary material an inventor would reach for in that slot);</li>
 * <li>the commonest named default of the whole table ({@link #common}): the material the data names most often as an ordinary choice, so a
 * socket that names none still gets something its builders reach for, decided from data and never from an id in code;</li>
 * <li>only then the first choice there is ({@link Source#ANY}); {@link #audit} fails a socket that would get here.</li>
 * </ol>
 */
public final class MaterialChoice {

    private MaterialChoice() {
    }

    /** Which step of the order decided. */
    public enum Source {CURRENT, NAMED, COMMON, ANY}

    public record Pick(Material.Located material, Source source) {}

    /**
     * The material for {@code role} (a socket, or {@code socket#slot} for a later slot of its part) from {@code choices}. {@code part} is the part
     * drawn there (the shape's, or the stock part of a raw socket), or null; {@code current} the material already chosen, or null.
     */
    public static Optional<Pick> pick(GearData data, GearType type, String role, GearPart part, List<Material.Located> choices, ResourceLocation current) {
        if (choices.isEmpty())
            return Optional.empty();
        if (current != null)
            for (Material.Located l : choices)
                if (l.id().equals(current))
                    return Optional.of(new Pick(l, Source.CURRENT));
        for (ResourceLocation named : named(type, role, part))
            for (Material.Located l : choices)
                if (l.id().equals(named))
                    return Optional.of(new Pick(l, Source.NAMED));
        Map<ResourceLocation, Integer> rank = common(data);
        Material.Located best = null;
        int bestRank = Integer.MAX_VALUE;
        for (Material.Located l : choices) {
            Integer r = rank.get(l.id());
            if (r != null && r < bestRank) {
                bestRank = r;
                best = l;
            }
        }
        if (best != null)
            return Optional.of(new Pick(best, Source.COMMON));
        return Optional.of(new Pick(choices.get(0), Source.ANY));
    }

    /** The materials the data names as {@code role}'s own default, in the order they are tried. */
    public static List<ResourceLocation> named(GearType type, String role, GearPart part) {
        List<ResourceLocation> out = new ArrayList<>();
        int hash = role.indexOf('#');
        String socket = hash < 0 ? role : role.substring(0, hash);
        if (hash < 0 && type.carried().has("defaults") && type.carried().getAsJsonObject("defaults").has(socket))
            out.add(ResourceLocation.parse(type.carried().getAsJsonObject("defaults").get(socket).getAsString()));
        if (part != null && !part.materials().isEmpty()) {
            GearPart.Material slot = hash < 0 ? part.materials().values().iterator().next() : part.materials().get(role.substring(hash + 1));
            if (slot != null && !slot.defaultMaterial().isEmpty())
                out.add(ResourceLocation.parse(slot.defaultMaterial()));
        }
        return out;
    }

    private static GearData rankedFor;
    private static Map<ResourceLocation, Integer> ranked = Map.of();

    /**
     * Every material the data names as a default, ranked by how many places name it (a place is a type's socket default or a part slot's), commonest
     * first, then by id: the table's own idea of an ordinary material.
     */
    public static synchronized Map<ResourceLocation, Integer> common(GearData data) {
        if (rankedFor != data) {
            Map<ResourceLocation, Integer> count = new HashMap<>();
            for (GearType t : data.all().values())
                if (t.carried().has("defaults"))
                    t.carried().getAsJsonObject("defaults").entrySet().forEach(e -> count.merge(ResourceLocation.parse(e.getValue().getAsString()), 1, Integer::sum));
            for (GearPart p : data.parts().values())
                for (GearPart.Material m : p.materials().values())
                    if (!m.defaultMaterial().isEmpty())
                        count.merge(ResourceLocation.parse(m.defaultMaterial()), 1, Integer::sum);
            List<ResourceLocation> order = new ArrayList<>(count.keySet());
            order.sort(Comparator.<ResourceLocation>comparingInt(count::get).reversed().thenComparing(ResourceLocation::toString));
            Map<ResourceLocation, Integer> out = new HashMap<>();
            for (int i = 0; i < order.size(); i++)
                out.put(order.get(i), i);
            ranked = out;
            rankedFor = data;
        }
        return ranked;
    }

    /**
     * Sockets and part slots whose pick would reach {@link Source#ANY}, and named defaults the slot cannot take, one line each: a failure of the
     * load-time and panel audits so a part without a sensible default cannot come back.
     */
    public static List<String> audit(GearData data, Map<ResourceLocation, Material> materials) {
        List<String> out = new ArrayList<>();
        for (ResourceLocation id : data.types().keySet().stream().sorted().toList()) {
            GearType type = data.types().get(id);
            for (var entry : type.sockets().entrySet()) {
                GearType.Socket socket = entry.getValue();
                if (socket.wants().held())
                    continue;
                boolean shaped = ToolDesigns.shaped(socket);
                List<PartBenchShaping.Option> shapes = shaped ? ToolDesigns.shapes(socket, data) : new ArrayList<>();
                if (shaped && shapes.isEmpty())
                    continue;
                List<PartBenchShaping.Option> each = shaped ? shapes : java.util.Collections.singletonList(null);
                for (PartBenchShaping.Option shape : each) {
                    List<Material.Located> choices = ToolDesigns.materials(type, entry.getKey(), shape, materials);
                    GearPart part = shape != null ? shape.part() : ToolDesigns.stockPart(socket).orElse(null);
                    Optional<Pick> pick = pick(data, type, entry.getKey(), part, choices, null);
                    String where = id.getPath() + " " + entry.getKey() + (shape == null ? "" : " (" + shape.partId().getPath() + " " + shape.variant().name() + ")");
                    if (pick.isPresent() && pick.get().source() == Source.ANY)
                        out.add("FAIL material default: " + where + " has no named or common default among its " + choices.size() + " materials; first would be "
                                + pick.get().material().id());
                    List<ResourceLocation> names = named(type, entry.getKey(), part);
                    if (pick.isPresent() && pick.get().source() != Source.NAMED && !names.isEmpty())
                        out.add("WARN material default: " + where + " names " + names + " but its " + choices.size() + " materials do not include it");
                }
            }
        }
        return out.stream().distinct().toList();
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.blueprint;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * Which figures a socket's filler moves, read from the bake and not from a list: the type's starter is baked, then each of a few
 * different materials is put in the socket (one per material kind) and every figure that differs from the starter's is one the socket
 * reaches. The Blueprint Table lists these first for the picked part and offers only these as its swatch sorts, so a new part or type
 * needs no hand-written list of what it matters to. Worked out once per type and socket.
 */
public final class FigureReach {

    private FigureReach() {
    }

    /** How many different materials are tried in a socket: one per kind, then the rest of the list in steps, up to this many. */
    private static final int TRIES = 10;

    private static final Map<ResourceLocation, Map<String, Set<Fig>>> CACHE = new HashMap<>();

    /** Drops what was worked out (a reload may change the types or the materials). */
    public static synchronized void clear() {
        CACHE.clear();
    }

    /** The figures {@code socket} of type {@code id} moves when its material changes; empty when the type has no starter or the socket is empty in it. */
    public static synchronized Set<Fig> touchedBy(ResourceLocation id, String socket, GearData data, Map<ResourceLocation, Material> materials) {
        return CACHE.computeIfAbsent(id, k -> new HashMap<>()).computeIfAbsent(socket, s -> {
            Set<Fig> reach = work(id, s, data, materials);
            io.github.soundgoodizerfan.feedback.Feedback.LOGGER.debug("figure reach {} {} -> {}", id, s, reach);
            return reach;
        });
    }

    private static Set<Fig> work(ResourceLocation id, String socket, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.any(id);
        var starter = type == null ? java.util.Optional.<GearBuild>empty() : ToolDesigns.starter(id, data, materials);
        if (starter.isEmpty() || starter.get().sockets().get(socket) == null)
            return Set.of();
        GearBuild base = starter.get();
        var baseFigures = ToolDesigns.figuresOf(base, data, materials);
        if (baseFigures.isEmpty())
            return Set.of();
        Set<Fig> out = EnumSet.noneOf(Fig.class);
        for (Material.Located candidate : tries(type, socket, data, materials)) {
            List<GearBuild.Fill> swapped = new ArrayList<>();
            for (GearBuild.Fill f : base.sockets().get(socket)) {
                GearPart part = data.parts().get(f.part());
                String main = part == null || part.materials().isEmpty() ? null : part.materials().keySet().iterator().next();
                if (main == null || !f.materials().containsKey(main)) {
                    swapped.add(f);
                    continue;
                }
                Map<String, ResourceLocation> m = new LinkedHashMap<>(f.materials());
                m.put(main, candidate.id());
                swapped.add(f.withMaterials(m));
            }
            var figures = ToolDesigns.figuresOf(base.with(socket, swapped), data, materials);
            if (figures.isEmpty())
                continue;
            ModularFigures now = figures.get(), was = baseFigures.get();
            for (Fig f : Fig.values())
                if (Math.abs(now.get(f) - was.get(f)) > 1e-5f * Math.max(1f, Math.abs(was.get(f))))
                    out.add(f);
        }
        return Set.copyOf(out);
    }

    /** A spread of materials the socket takes: the first of each kind, then every few of the rest. */
    private static List<Material.Located> tries(GearType type, String socket, GearData data, Map<ResourceLocation, Material> materials) {
        List<Material.Located> all = ToolDesigns.materials(type, socket, data, materials);
        List<Material.Located> out = new ArrayList<>();
        // the socket's own ordinary choice leads, so the baseline is a material an inventor would reach for
        GearType.Socket s = type.sockets().get(socket);
        if (s != null && !s.wants().held())
            ToolDesigns.choose(type, socket, s, ToolDesigns.shaped(s) ? ToolDesigns.standard(s, data.all()) : null, all, null).ifPresent(out::add);
        Set<Object> kinds = new java.util.HashSet<>();
        for (Material.Located l : all)
            if (kinds.add(l.material().kind().orElse(null)) && out.size() < TRIES && !out.contains(l))
                out.add(l);
        int step = Math.max(1, all.size() / TRIES);
        for (int i = 0; i < all.size() && out.size() < TRIES * 2; i += step)
            if (!out.contains(all.get(i)))
                out.add(all.get(i));
        return out;
    }
}

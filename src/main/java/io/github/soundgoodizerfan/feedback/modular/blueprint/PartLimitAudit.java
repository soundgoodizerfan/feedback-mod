// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.blueprint;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialNeeds;

import net.minecraft.resources.ResourceLocation;

/**
 * What every part of every modular type will take, and whether anything limits it. Run headless by {@code scripts/check_part_limits.py}
 * (a blocking check): a part must say what it is made of, by a need on its role, its shaped part or its shape, not only by a form list.
 * <ul>
 * <li>{@code FAIL zero}: a role (in a shape) that no material fills.</li>
 * <li>{@code FAIL need}: a need name nothing can answer.</li>
 * <li>{@code OPEN}: nothing but a form list limits it (the script fails it unless {@code scripts/part_limits_open.txt} gives a reason).</li>
 * <li>{@code WARN narrow}: fewer than {@link #NARROW} materials fill it.</li>
 * <li>{@code LIMITED}: a need limits it; the count of materials follows. A {@code TAKES} line lists what fills the standard shape.</li>
 * </ul>
 */
public final class PartLimitAudit {

    /** Fewer choices than this is a part with no real choice. */
    private static final int NARROW = 3;

    private PartLimitAudit() {
    }

    public static List<String> run(GearData data, Map<ResourceLocation, Material> materials) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<ResourceLocation, GearType> e : data.types().entrySet()) {
            GearType type = e.getValue();
            for (Map.Entry<String, GearType.Socket> r : type.sockets().entrySet()) {
                String key = r.getKey();
                GearType.Socket socket = r.getValue();
                // a suit's upgrade slot takes a finished module, as a motor or circuit slot takes theirs
                if (socket.wants().held())
                    continue;
                String id = e.getKey().getPath() + "." + key;
                List<PartBenchShaping.Option> shapes = ToolDesigns.shapes(socket, data.types());
                if (shapes.isEmpty()) {
                    report(out, id, "", ToolDesigns.materials(type, key, (PartBenchShaping.Option) null, materials), ToolDesigns.stockNeeds(socket));
                    continue;
                }
                for (PartBenchShaping.Option shape : shapes)
                    report(out, id, shape.variant().name(), ToolDesigns.materials(type, key, shape, materials), needs(shape));
            }
        }
        return out;
    }

    private static Set<String> needs(PartBenchShaping.Option shape) {
        Set<String> out = new LinkedHashSet<>(shape.main().needs());
        out.addAll(shape.main().anyNeeds());
        shape.main().kinds().forEach(k -> out.add("kind:" + k));
        return out;
    }

    private static void report(List<String> out, String id, String variant, List<Material.Located> found, Set<String> needs) {
        int n = found.size();
        String at = id + (variant.isEmpty() ? "" : " /" + variant);
        for (String need : needs)
            if (!need.startsWith("kind:") && !MaterialNeeds.known(need))
                out.add("FAIL need " + at + ": '" + need + "' names nothing");
        if (n == 0)
            out.add("FAIL zero " + at + ": no material fills it with " + needs);
        else if (n < NARROW)
            out.add("WARN narrow " + at + ": " + n + " material(s)");
        out.add((needs.isEmpty() ? "OPEN " : "LIMITED ") + at + ": " + n + " materials " + needs);
        if (variant.isEmpty())
            out.add("  TAKES " + at + ": " + found.stream().map(l -> l.id().getPath() + "/" + l.form()).sorted().limit(200).collect(java.util.stream.Collectors.joining(" ")));
    }
}

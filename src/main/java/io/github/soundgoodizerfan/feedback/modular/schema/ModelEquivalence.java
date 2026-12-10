// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.client.bench.PanelAudit;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.type.ModularDesign;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFaces;
import io.github.soundgoodizerfan.feedback.modular.type.ModularHeads;
import io.github.soundgoodizerfan.feedback.modular.type.ModularType;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * Old bake against new, part by part, over the drawings the panel audit makes of every type ({@link PanelAudit#draw}): each old part is
 * translated into the new model ({@link #fill}) and both bakes weigh it. Run by {@code PanelAuditGameTest#modelEquivalence}.
 * shortcut: scaffolding for the refactor; deleted with the old model.
 */
public final class ModelEquivalence {

    /** Old part items folded into one new part: one barrel serves the powder and the pulse gun. */
    private static final Map<ResourceLocation, ResourceLocation> MERGED = Map.of(
            ResourceLocation.parse("feedback:electric_gun_barrel"), ResourceLocation.parse("feedback:gun_barrel"));

    /** Differences the new model makes on purpose, by type path and old role name: listed once as KNOWN, not counted against it. */
    private static final Map<String, String> KNOWN = Map.of(
            "electric_gun barrel", "one barrel for both guns; the pulse gun's length axis (default 0.4 m, scaling) gave way to the powder gun's",
            "chestplate accent", "one trim of 0.006 l; the chest and leg pieces had 0.008",
            "leggings accent", "one trim of 0.006 l; the chest and leg pieces had 0.008",
            "exo_chest accent", "one trim of 0.006 l; the chest and leg pieces had 0.008",
            "exo_legs accent", "one trim of 0.006 l; the chest and leg pieces had 0.008",
            "cowl cowl_accent", "one trim of 0.006 l; the cowl's had 0.004");

    /** Relative difference past which two figures disagree. */
    private static final float TOLERANCE = 1e-4f;

    private ModelEquivalence() {
    }

    public static List<String> run(Map<ResourceLocation, ModularType> types, Map<ResourceLocation, Material> mats, GearData data) {
        List<String> out = new ArrayList<>();
        Set<String> said = new LinkedHashSet<>();
        int checked = 0, failed = 0, refused = 0;
        ModularBake.drawing(true);
        try {
            for (ResourceLocation id : types.keySet().stream().sorted().toList()) {
                ModularType type = types.get(id);
                if (type.face() || type.patterns().isEmpty() || type.family() == ModularType.Family.DISH)
                    continue;
                GearType nt = data.types().get(id);
                if (nt == null) {
                    out.add("FAIL " + id.getPath() + ": no new type");
                    continue;
                }
                List<ModularType.Assembly> assemblies = new ArrayList<>(type.assembliesUpTo(Math.min(1, type.extras().size())));
                assemblies.removeIf(a -> a.counts().keySet().stream().anyMatch(k -> type.roles().get(k).component()));
                assemblies.sort(Comparator.comparingInt(a -> a.counts().size()));
                for (ModularType.Assembly a : assemblies.subList(0, Math.min(4, assemblies.size()))) {
                    Optional<ModularDesign> base = PanelAudit.draw(id, type, new LinkedHashMap<>(a.counts()), types, mats);
                    if (base.isEmpty())
                        continue;
                    for (ModularDesign d : PanelAudit.varied(type, "", base.get(), types, mats)) {
                        // the type as the bake sees this build: a hafted tool's head role is its face's
                        ModularType viewed = ModularFaces.view(type, d);
                        for (ModularDesign.Part p : d.parts()) {
                            ModularType.Role role = viewed.roles().get(p.role());
                            if (role == null || role.component() || !p.sub().isEmpty())
                                continue;
                            String why = mass(id, role, p, nt, data, mats);
                            if (why == REFUSED) {
                                refused++;
                                continue;
                            }
                            checked++;
                            String where = id.getPath() + " " + role.name();
                            if (why != null && KNOWN.containsKey(where)) {
                                if (said.add(where))
                                    out.add("KNOWN " + where + ": " + KNOWN.get(where));
                            } else if (why != null) {
                                failed++;
                                if (said.add(id.getPath() + " " + role.name() + " " + why.substring(0, why.indexOf(':'))))
                                    out.add("FAIL " + id.getPath() + " " + role.name() + " " + why);
                            }
                        }
                    }
                }
            }
        } finally {
            ModularBake.drawing(false);
        }
        out.add("mass: " + checked + " parts weighed, " + failed + " disagree; " + refused + " in a variant the new socket refuses");
        return out;
    }

    /** What {@link #mass} says of a part in a variant its new socket does not take: the new model would not build it. */
    private static final String REFUSED = "refused";

    /** Null when both bakes weigh {@code p} alike; else what the new part was and the two masses. */
    private static String mass(ResourceLocation id, ModularType.Role role, ModularDesign.Part p, GearType nt, GearData data,
                               Map<ResourceLocation, Material> mats) {
        ResourceLocation pid = partId(id, role, p, data);
        GearPart part = data.parts().get(pid);
        if (part == null)
            return pid.getPath() + ": no new part";
        String socket = socket(nt, role, pid, data);
        GearType.Socket s = socket == null ? null : nt.sockets().get(socket);
        GearBuild.Fill fill = fill(role, p, pid, part);
        if (s != null && !s.variants().isEmpty() && !s.variants().contains(fill.variant()))
            return REFUSED;
        float old = ModularBake.partMass(role, p, mats);
        float now = GearBake.mass(fill, s, data, mats);
        if (Math.abs(old - now) <= TOLERANCE * Math.max(1f, Math.abs(old)))
            return null;
        return pid.getPath() + "/" + (p.variant().isEmpty() ? "-" : p.variant()) + ": " + p.material() + " " + p.form() + " x" + p.count()
                + " in " + socket + ", old " + old + " new " + now;
    }

    /** The new part an old one is: a head's kind, a shaped part's item, else the raw stock part named after the role (and type, on a clash). */
    static ResourceLocation partId(ResourceLocation type, ModularType.Role role, ModularDesign.Part p, GearData data) {
        if (role.striker())
            return type.withPath(ModularHeads.kindOf(p, role));
        if (role.part().isPresent())
            return MERGED.getOrDefault(role.part().get().item(), role.part().get().item());
        ResourceLocation own = type.withPath(type.getPath() + "_" + role.name());
        return data.parts().containsKey(own) ? own : type.withPath(role.name());
    }

    /** The new socket an old role became: one of its name, else a merged one naming it, else the first that wants the part. */
    static String socket(GearType nt, ModularType.Role role, ResourceLocation pid, GearData data) {
        if (nt.sockets().containsKey(role.name()))
            return role.name();
        for (String s : nt.sockets().keySet())
            if (List.of(s.split("_or_")).contains(role.name()))
                return s;
        List<String> words = data.parts().get(pid).answers();
        for (Map.Entry<String, GearType.Socket> s : nt.sockets().entrySet())
            if (words.contains(s.getValue().wants().word()))
                return s.getKey();
        return null;
    }

    /** {@code p} as a new-model fill of {@code part}. */
    static GearBuild.Fill fill(ModularType.Role role, ModularDesign.Part p, ResourceLocation pid, GearPart part) {
        Map<String, ResourceLocation> materials = new LinkedHashMap<>();
        boolean first = true;
        for (String name : part.materials().keySet()) {
            if (first)
                materials.put(name, p.material());
            else
                p.measures().slot(name).ifPresent(s -> materials.put(name, s.material()));
            first = false;
        }
        Map<String, Float> axes = new LinkedHashMap<>();
        for (String name : part.axes().keySet()) {
            float v = p.axis(name, Float.NaN);
            if (!Float.isNaN(v))
                axes.put(name, v);
        }
        boolean made = role.striker() || role.part().isPresent();
        String variant = p.variant().isEmpty() ? part.variants().stream().findFirst().map(GearPart.Variant::name).orElse("") : p.variant();
        return new GearBuild.Fill(pid, variant, materials, p.form(), made ? 1 : p.count(), axes, p.built(), p.flaw());
    }
}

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

    /**
     * Differences the new model makes on purpose, by type path and old role name (every figure) or by those and a figure: listed once
     * as KNOWN, not counted against it.
     */
    private static final Map<String, String> KNOWN = Map.ofEntries(
            Map.entry("gun receiver param.max_cells", "one receiver for both guns: the pulse gun's cell and heat params ride on it, unread by the powder gun"),
            Map.entry("gun receiver param.heat_mult", "one receiver for both guns: the pulse gun's cell and heat params ride on it, unread by the powder gun"),
            Map.entry("flintlock receiver param.max_cells", "one receiver for both guns: the pulse gun's cell and heat params ride on it, unread by the powder gun"),
            Map.entry("flintlock receiver param.heat_mult", "one receiver for both guns: the pulse gun's cell and heat params ride on it, unread by the powder gun"),
            Map.entry("electric_gun receiver param.first_shot_spread", "one receiver for both guns: the machine-gun receiver brings open_bolt (and the handgun off_hand) to the pulse gun too; decide at its port"),
            Map.entry("launcher barrel param.length", "the launcher barrel's barrel_length axis is the shared length axis now"),
            Map.entry("electric_gun barrel", "one barrel for both guns; the pulse gun's length axis (default 0.4 m, scaling) gave way to the powder gun's"),
            Map.entry("chestplate accent", "one trim of 0.006 l; the chest and leg pieces had 0.008"),
            Map.entry("leggings accent", "one trim of 0.006 l; the chest and leg pieces had 0.008"),
            Map.entry("exo_chest accent", "one trim of 0.006 l; the chest and leg pieces had 0.008"),
            Map.entry("exo_legs accent", "one trim of 0.006 l; the chest and leg pieces had 0.008"),
            Map.entry("cowl cowl_accent", "one trim of 0.006 l; the cowl's had 0.004"));

    /** Relative difference past which two figures disagree. */
    private static final float TOLERANCE = 1e-4f;

    private ModelEquivalence() {
    }

    public static List<String> run(Map<ResourceLocation, ModularType> types, Map<ResourceLocation, Material> mats, GearData data) {
        List<String> out = new ArrayList<>();
        Set<String> said = new LinkedHashSet<>();
        int checked = 0, failed = 0, refused = 0;
        Map<String, Integer> byFigure = new java.util.TreeMap<>();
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
                            List<String> wrong = compare(id, role, p, nt, data, mats);
                            if (wrong == null) {
                                refused++;
                                continue;
                            }
                            checked++;
                            String where = id.getPath() + " " + role.name();
                            boolean bad = false;
                            for (String why : wrong) {
                                String figure = why.substring(0, why.indexOf(' '));
                                String known = KNOWN.containsKey(where) ? where : where + " " + figure;
                                if (KNOWN.containsKey(known)) {
                                    if (said.add(known))
                                        out.add("KNOWN " + known + ": " + KNOWN.get(known));
                                    continue;
                                }
                                byFigure.merge(figure, 1, Integer::sum);
                                bad = true;
                                if (said.add(where + " " + why.substring(0, why.indexOf(':'))))
                                    out.add("FAIL " + where + " " + why);
                            }
                            if (bad)
                                failed++;
                        }
                    }
                }
            }
        } finally {
            ModularBake.drawing(false);
        }
        out.add(checked + " parts compared, " + failed + " disagree outside the KNOWN lines " + byFigure + "; " + refused + " in a variant the new socket refuses");
        return out;
    }

    /**
     * Each figure of the part's shape on which the two bakes disagree, as {@code "<figure> <part>/<variant>: ..., old x new y"}; empty
     * when they agree; null when the part is in a variant its new socket refuses (the new model would not build it).
     */
    private static List<String> compare(ResourceLocation id, ModularType.Role role, ModularDesign.Part p, GearType nt, GearData data,
                                        Map<ResourceLocation, Material> mats) {
        ResourceLocation pid = partId(id, role, p, data);
        GearPart part = data.parts().get(pid);
        if (part == null)
            return List.of("part " + pid.getPath() + ": no new part");
        String socket = socket(nt, role, pid, data);
        GearType.Socket s = socket == null ? null : nt.sockets().get(socket);
        GearBuild.Fill fill = fill(role, p, pid, part);
        if (s != null && !s.variants().isEmpty() && !s.variants().contains(fill.variant()))
            return null;
        GearBake.View v = GearBake.View.of(fill, data);
        Map<String, float[]> figures = new LinkedHashMap<>();
        figures.put("mass", new float[]{ModularBake.partMass(role, p, mats), v.mass(s, mats)});
        figures.put("reach", new float[]{role.reach(p), v.reach()});
        figures.put("centre", new float[]{role.centre(p), v.centre()});
        figures.put("section", new float[]{role.section(p), v.section()});
        figures.put("strike", new float[]{role.strike(p), v.strike()});
        Set<String> params = new java.util.TreeSet<>(part.params().keySet());
        params.addAll(v.axes().keySet());
        v.variant().ifPresent(x -> params.addAll(x.params().keySet()));
        for (String n : params)
            figures.put("param." + n, new float[]{role.paramOf(p, n, 1f), v.param(n, 1f)});
        List<String> wrong = new ArrayList<>();
        figures.forEach((name, f) -> {
            if (Math.abs(f[0] - f[1]) > TOLERANCE * Math.max(1f, Math.abs(f[0])))
                wrong.add(name + " " + pid.getPath() + "/" + (p.variant().isEmpty() ? "-" : p.variant()) + ": " + p.material() + " " + p.form()
                        + " x" + p.count() + " in " + socket + ", old " + f[0] + " new " + f[1]);
        });
        return wrong;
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

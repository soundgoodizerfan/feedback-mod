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
            Map.entry("electric_gun receiver param.first_shot_spread", "one receiver for both guns: the machine-gun receiver brings open_bolt (and the handgun off_hand) to the pulse gun too; ruled yes 2026-12-10"),
            Map.entry("gun lit_reticle mass", "the gun-line review gave the reticle a fixed iron frame, a quarter of it"),
            Map.entry("electric_gun lit_reticle mass", "the gun-line review gave the reticle a fixed iron frame, a quarter of it"),
            Map.entry("electric_gun sight param.draw_eu", "one sight for both guns: its rangefinder and laser draw power on the pulse gun too; ruled yes 2026-12-10"),
            Map.entry("exo_boots breath_floor", "the old bake read the respirator by role letter F in any armour: the boots' F part wrote a stray breath floor no boot reads"),
            Map.entry("exo_legs breath_floor", "the old bake read the respirator by role letter F in any armour: the legs' F part wrote a stray breath floor no leg piece reads"),
            Map.entry("launcher barrel param.length", "the launcher barrel's barrel_length axis is the shared length axis now"),
            Map.entry("electric_gun barrel", "one barrel for both guns; the pulse gun's length axis (default 0.4 m, scaling) gave way to the powder gun's"),
            Map.entry("chestplate accent", "one trim of 0.006 l; the chest and leg pieces had 0.008"),
            Map.entry("leggings accent", "one trim of 0.006 l; the chest and leg pieces had 0.008"),
            Map.entry("exo_chest accent", "one trim of 0.006 l; the chest and leg pieces had 0.008"),
            Map.entry("exo_legs accent", "one trim of 0.006 l; the chest and leg pieces had 0.008"),
            Map.entry("cowl cowl_accent", "one trim of 0.006 l; the cowl's had 0.004"));

    /** The behaviours whose whole bake is ported: every figure of their builds is compared too. */
    private static final Set<String> BEHAVIOURS = Set.copyOf(GearBehaviours.KNOWN);

    /** Relative difference past which two figures disagree. */
    private static final float TOLERANCE = 1e-4f;

    private ModelEquivalence() {
    }

    public static List<String> run(Map<ResourceLocation, ModularType> types, Map<ResourceLocation, Material> mats, GearData data) {
        List<String> out = new ArrayList<>();
        Set<String> said = new LinkedHashSet<>();
        int checked = 0, failed = 0, refused = 0;
        Map<String, Integer> byFigure = new java.util.TreeMap<>(), buildFigures = new java.util.TreeMap<>();
        Map<String, Integer> builds = new java.util.TreeMap<>();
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
                List<ModularType.Assembly> assemblies = new ArrayList<>(type.assembliesUpTo(Math.min(2, type.extras().size())));
                assemblies.removeIf(a -> a.counts().keySet().stream().anyMatch(k -> type.roles().get(k).component()));
                assemblies.sort(Comparator.comparingInt(a -> a.counts().size()));
                for (ModularType.Assembly a : assemblies.subList(0, Math.min(12, assemblies.size()))) {
                    Optional<ModularDesign> base = PanelAudit.draw(id, type, new LinkedHashMap<>(a.counts()), types, mats);
                    if (base.isEmpty())
                        continue;
                    for (ModularDesign d : PanelAudit.varied(type, "", base.get(), types, mats)) {
                        // the type as the bake sees this build: a hafted tool's head role is its face's
                        ModularType viewed = ModularFaces.view(type, d);
                        if (BEHAVIOURS.contains(nt.behaviour())) {
                            List<String> wrongs = build(id, type, viewed, d, nt, data, mats);
                            if (wrongs != null)
                                builds.merge(id.getPath(), 1, Integer::sum);
                            for (String why : wrongs == null ? List.<String>of() : wrongs) {
                                String figure = why.substring(0, why.indexOf(' '));
                                String known = KNOWN.containsKey(id.getPath() + " " + figure) ? id.getPath() + " " + figure : null;
                                // a part known to weigh otherwise moves the build's mass and what mass alone sets (slow, a gun's kick)
                                if (known == null && (figure.equals("mass") || figure.equals("slow") || figure.equals("kick")))
                                    for (ModularDesign.Part p : d.parts())
                                        if (KNOWN.containsKey(id.getPath() + " " + viewed.roles().get(p.role()).name()))
                                            known = id.getPath() + " " + viewed.roles().get(p.role()).name();
                                if (known != null) {
                                    if (said.add(known))
                                        out.add("KNOWN " + known + ": " + KNOWN.get(known));
                                    continue;
                                }
                                buildFigures.merge(figure, 1, Integer::sum);
                                if (said.add(id.getPath() + " build " + figure))
                                    out.add("FAIL " + id.getPath() + " build " + why);
                            }
                        }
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
        out.add("builds of a ported behaviour " + BEHAVIOURS + " baked both ways, by type: " + builds + "; figures that disagree, by count: " + buildFigures);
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

    /**
     * Each figure on which the old bake of {@code d} and the new behaviour's disagree, as {@code "<figure> old x new y (<what>)"}; a figure
     * one side has and the other lacks counts as 0 there. Null when the build has a part the new model refuses or cannot place.
     */
    private static List<String> build(ResourceLocation id, ModularType type, ModularType viewed, ModularDesign d, GearType nt, GearData data,
                                      Map<ResourceLocation, Material> mats) {
        Map<String, List<GearBuild.Fill>> sockets = new LinkedHashMap<>();
        for (ModularDesign.Part p : d.parts()) {
            ModularType.Role role = viewed.roles().get(p.role());
            if (role == null)
                return null;
            ResourceLocation pid = partId(id, role, p, data);
            GearPart part = data.parts().get(pid);
            String socket = part == null ? null : socket(nt, role, pid, data);
            if (socket == null)
                return null;
            GearBuild.Fill fill = fill(role, p, pid, part);
            GearType.Socket s = nt.sockets().get(socket);
            if (!s.variants().isEmpty() && !s.variants().contains(fill.variant()))
                return null;
            // the old design counts a made part in pattern cells: two one-cell sets of studs are two parts in a socket
            GearBake.View fv = GearBake.View.of(fill, data);
            int n = role.striker() || role.part().isPresent() ? Math.max(1, Math.round(p.count() / Math.max(1f, (float) Math.ceil(fv.cells())))) : 1;
            for (int i = 0; i < n; i++)
                sockets.computeIfAbsent(socket, k -> new ArrayList<>()).add(fill);
        }
        Optional<io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures> old = ModularBake.bake(d, type, mats, 0);
        GearBuild nb = new GearBuild(id, sockets);
        Map<String, Float> now = GearBehaviours.bake(nb, data, mats, 0, d.edge(), true);
        if (old.isEmpty())
            return now.isEmpty() ? List.of() : List.of("bakes old nothing new " + now.size() + " figures");
        String what = d.parts().stream().map(p -> viewed.roles().get(p.role()).name() + "=" + p.material().getPath()
                + (p.kind().isEmpty() ? "" : "/" + p.kind()) + (p.variant().isEmpty() ? "" : "/" + p.variant())).toList().toString();
        List<String> wrong = new ArrayList<>();
        for (io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig fig : io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.values()) {
            String name = fig.name().toLowerCase(java.util.Locale.ROOT);
            float a = old.get().get(fig), b = now.getOrDefault(name, 0f);
            if (Math.abs(a - b) > TOLERANCE * Math.max(1f, Math.abs(a)))
                wrong.add(name + " old " + a + " new " + b + " " + what);
        }
        for (String name : now.keySet())
            if (java.util.Arrays.stream(io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig.values()).noneMatch(x -> x.name().equalsIgnoreCase(name)))
                wrong.add(name + " is no old figure");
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
            // the launcher's and the pulse gun's barrel_length is the shared barrel's length
            String was = name.equals("length") && !role.striker() && !role.axesFor(p).containsKey(name) ? "barrel_length" : name;
            // the old part's axis as it was built, its role's default when unset: a merged part may default otherwise
            float v = !role.striker() && role.axesFor(p).containsKey(was) ? role.axis(p, was) : p.axis(name, Float.NaN);
            if (!Float.isNaN(v))
                axes.put(name, v);
        }
        boolean made = role.striker() || role.part().isPresent();
        // an old part with no variant is its role's base shape; a part two types share may list another type's base first
        String variant = !p.variant().isEmpty() ? p.variant() : role.variant(p).map(ModularType.Variant::name)
                .orElse(part.variants().stream().findFirst().map(GearPart.Variant::name).orElse(""));
        return new GearBuild.Fill(pid, variant, materials, p.form(), made ? 1 : p.count(), axes, p.measures().work(), p.flaw());
    }
}

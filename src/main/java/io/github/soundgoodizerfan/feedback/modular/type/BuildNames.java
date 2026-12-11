// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import io.github.soundgoodizerfan.feedback.modular.bake.ElectricGunSpec;

import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * The retroactive name of a build (spec 3, naming), for every type but the gun (which has {@code GunDesignation}). A build has no fixed list
 * of kinds, so it is named after it is made: the first of the type's ordered {@code designations} ({@link Naming.Designation}) whose
 * conditions hold of the wearing part's bands, its variant and the roles filled, else an automatic name in the grammar
 * <em>size, variant, material, designation or type</em> ("Long Scale Iron Chestplate", "Wide Serrated Iron Sword"). A word a designation's rule already requires is dropped from the automatic name (a designation that
 * needs the {@code long} band never says "long" twice), as is any a designation lists under {@code implies}. A name is a signpost, never a
 * bonus: what the piece does comes from its choices and their traits, so archetypes grant no set effect.
 *
 * <p>A rule's {@code is} keys are the names of an axis of the wearing part ({@code width: wide|narrow}), {@code variant}, or the name of a role
 * filled on the piece ({@code collar: fitted}). A value may list alternatives with {@code |}.
 */
public final class BuildNames {

    /** The value a filled addon role has among a build's facts. */
    public static final String FITTED = "fitted";

    private BuildNames() {
    }

    /** The designations and combos of {@code type} ({@code carry.names}); none for a type with none. */
    public static Naming naming(GearType type) {
        com.google.gson.JsonObject c = type.carried();
        if (!c.has("names"))
            return Naming.NONE;
        return Naming.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, c.get("names")).result().orElse(Naming.NONE);
    }

    /** Whether the type is a powder gun (named by {@code GunDesignation}). */
    private static boolean powderGun(GearType type) {
        return type.behaviour().equals("ranged") && !type.sockets().containsKey("tank") && !type.sockets().containsKey("piston")
                && !type.sockets().containsKey("seat");
    }

    /** Whether {@code type} names its builds this way: it lists designations, or its wearing part has axes whose bands make size words. */
    public static boolean names(GearType type) {
        if (powderGun(type))
            return false;
        GearData data = GearData.known();
        GearType.Socket wear = type.sockets().get(type.wearing());
        boolean bands = wear != null && data.parts().values().stream().filter(p -> p.answers().contains(wear.wants().word()))
                .anyMatch(p -> p.axes().values().stream().anyMatch(a -> !a.bands().isEmpty()));
        return !naming(type).designations().isEmpty() || bands;
    }

    /** The hafted plan's haft socket. */
    private static final String HAFT = "haft";

    /** The part's variant name, the standard shape's when none was recorded. */
    private static String variantOf(GearBuild.Fill fill, GearPart part) {
        return !fill.variant().isEmpty() ? fill.variant() : part.variants().isEmpty() ? "" : part.variants().getFirst().name();
    }

    /** The facts a designation rule reads: the plate's axis bands, its variant, the frame it is built into, and the sockets filled. */
    public static Map<String, String> facts(GearBuild build, GearType type) {
        GearData data = GearData.known();
        Map<String, String> facts = new LinkedHashMap<>();
        GearBuild.Fill plate = build.fill(type.wearing());
        GearBake.View view = plate == null ? null : GearBake.View.of(plate, data);
        if (view != null) {
            for (Map.Entry<String, GearAxis> a : view.axes().entrySet()) {
                GearAxis.Band band = a.getValue().band(view.axis(a.getKey()));
                if (band != null)
                    facts.put(a.getKey(), band.name());
            }
            // a plate made in its base shape reads as the base (a full helm frame is full)
            facts.put("variant", variantOf(plate, view.part()));
            // A material other than the part's first reads as a fitted layer (a bone back on a limb).
            plate.materials().keySet().stream().skip(1).forEach(n -> facts.put(n, FITTED));
            if (type.heads().contains(type.wearing()))
                facts.put("face", plate.part().getPath());
        }
        // How long a haft carries it: a blade on one stick is a sword or knife, on two a spear, on more a pole arm.
        GearBuild.Fill haft = build.fill(HAFT);
        if (haft != null && !type.heads().isEmpty())
            facts.put("haft", haft.count() >= 3 ? "pole" : haft.count() == 2 ? "long" : "short");
        // The body the wearing part is built into (an electric gun's receiver) gives the build's frame.
        GearBuild.Fill body = build.fill(type.primary());
        if (body != null && !type.primary().equals(type.wearing()) && !body.variant().isEmpty())
            facts.put("frame", body.variant());
        for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet()) {
            String name = e.getKey();
            for (GearBuild.Fill p : e.getValue()) {
                if (!type.sockets().containsKey(name))
                    continue;
                // the haft of a headed tool is already read by its length above (short, long, pole), not as merely fitted
                if (!name.equals(type.wearing()) && !(name.equals(HAFT) && facts.containsKey(HAFT)))
                    facts.put(name, FITTED);
                GearBake.View v = GearBake.View.of(p, data);
                // An exo helm's view is named by its shape (eyes, visor), as a pulse gun's seat is below.
                if (name.equals("view") && v != null)
                    facts.put("view", variantOf(p, v.part()));
                // A finished upgrade module held in the piece: each attachment hung on it reads as a fitted socket of its own name (module_thruster).
                if (!p.held().isEmpty()) {
                    GearBuild held = io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.build(p.held());
                    if (held != null)
                        for (Map.Entry<String, List<GearBuild.Fill>> he : held.sockets().entrySet()) {
                            facts.put(he.getKey(), FITTED);
                            // A held gun mount is named by its kind too (shoulder_mount, hip_mount), as a view is by its shape.
                            if (he.getKey().equals("module_mount") && !he.getValue().isEmpty()) {
                                GearBuild.Fill a = he.getValue().get(0);
                                GearBake.View av = GearBake.View.of(a, data);
                                facts.put("mount", a.variant().isEmpty() && av != null ? variantOf(a, av.part()) : a.variant());
                            }
                        }
                }
                // A pulse gun's seat is named by its variant, its power tier by the band of its tier axis.
                if (name.equals(ElectricGunSpec.SEAT) && v != null) {
                    facts.put("seat", p.variant());
                    GearAxis tier = v.axes().get("tier");
                    GearAxis.Band band = tier == null ? null : tier.band(v.axis("tier"));
                    if (band != null)
                        facts.put("tier", band.name());
                }
            }
        }
        return facts;
    }

    /** The designation of the build, if a rule of the type holds of it. */
    public static Optional<Naming.Designation> designation(GearBuild build, GearType type) {
        Map<String, String> facts = facts(build, type);
        for (Naming.Designation d : naming(type).designations())
            if (d.isHolds(facts))
                return Optional.of(d);
        return Optional.empty();
    }

    private static Component materialName(ResourceLocation m) {
        return Component.translatable("material." + m.getNamespace() + "." + m.getPath());
    }

    /** The name of the build: its designation if it has one, else the automatic name; empty for a build with no plate. */
    public static Optional<Component> of(GearBuild build, GearType type, Component typeName) {
        GearData data = GearData.known();
        GearBuild.Fill plate = build.fill(type.wearing());
        if (plate == null)
            return Optional.empty();
        GearBake.View view = GearBake.View.of(plate, data);
        ResourceLocation plateMaterial = GearBake.main(plate, data);
        if (plateMaterial == null)
            return Optional.empty();
        Optional<Naming.Designation> named = designation(build, type);
        Set<String> dropped = new HashSet<>();
        named.ifPresent(d -> {
            for (String v : d.is().values())
                dropped.addAll(List.of(v.split("\\|")));
            dropped.addAll(d.traits());
        });
        MutableComponent out = Component.empty();
        // Size words: the bands the plate's axes sit in, but the unremarkable one and the one the axis starts in (single point, unbarbed).
        if (view != null)
            for (Map.Entry<String, GearAxis> a : view.axes().entrySet()) {
                GearAxis.Band band = a.getValue().band(view.axis(a.getKey()));
                if (band != null && !band.name().equals("normal") && band != a.getValue().band(a.getValue().def()) && !dropped.contains(band.name()))
                    out.append(Component.translatable("modular.feedback.band." + band.name())).append(" ");
            }
        // A pulse gun's Light and Heavy power tiers are size words too; Standard says nothing.
        String tierWord = BuildNames.facts(build, type).get("tier");
        if (tierWord != null && !tierWord.equals("standard") && !dropped.contains(tierWord))
            out.append(Component.translatable("modular.feedback.band." + tierWord)).append(" ");
        // A shape that is an adjective stands beside the type's name; one that names the whole thing (a pitchfork) stands for it.
        boolean adjective = type.behaviour().equals("armour") || view != null && view.variant()
                .map(v -> GearBake.carry(v.carry()).has("adjective") && GearBake.carry(v.carry()).get("adjective").getAsBoolean()).orElse(false);
        Component shape = null;
        // The part's base variant (its first, "standard") is no shape to name: a plate drawn in it says nothing, as one with no variant recorded.
        boolean base = view != null && !view.part().variants().isEmpty() && plate.variant().equals(view.part().variants().getFirst().name());
        if (!plate.variant().isEmpty() && !base && !dropped.contains(plate.variant())) {
            Component word = Component.translatable("modular.feedback.archetype." + plate.variant());
            if (adjective)
                out.append(word).append(" ");
            else
                shape = word;
        }
        MutableComponent material = materialName(plateMaterial).copy();
        Component noun = named.<Component>map(d -> Component.translatable("armour.feedback.designation." + d.name())).orElse(shape != null ? shape : typeName);
        // A hard piece set into the wearing part (a tip, studs) names the build as it names a plain one.
        for (Map.Entry<String, List<GearBuild.Fill>> e : build.sockets().entrySet()) {
            GearType.Socket sock = type.sockets().get(e.getKey());
            if (sock == null || e.getValue().isEmpty() || !GearBake.carry(sock.carry()).has("set"))
                continue;
            ResourceLocation sm = GearBake.main(e.getValue().get(0), data);
            if (sm != null)
                return Optional.of(Component.translatable("item.feedback.modular_name." + e.getKey(), materialName(sm), out.append(material), noun));
        }
        out.append(material).append(" ").append(noun);
        return Optional.of(out);
    }
}

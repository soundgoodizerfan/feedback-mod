// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.combat.gear.WornLoad;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures.Fig;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;

import net.minecraft.resources.ResourceLocation;

/**
 * The real bake's figures for the cases {@code scripts/check_gear_invariants.py} asserts physics on (a heavier head hits harder, the ages order, brittle stone is not
 * diamond class, an armour set's toughness is capped, slow never falls with mass, a gun's kick never rises as mass is added). It only dumps numbers, one line each;
 * the script holds the rules, so a rule can change without touching the game.
 * <ul>
 * <li>{@code TOOL <face> <material> k=v ...}: the reference pick or sword in that material.</li>
 * <li>{@code TIER <material> k=v}: the harvest class of every material as an edge, drawable in a head or not (stone only comes through conversion).</li>
 * <li>{@code SIZE <face> <material> <axis> <value> k=v ...}: one material, one axis swept.</li>
 * <li>{@code ARMOUR <type> <material> k=v ...}: the default piece in that material.</li>
 * <li>{@code SLOW <mass> <slow>}: {@link WornLoad#slow(float)}.</li>
 * <li>{@code GUN <label> k=v ...}: the default gun with one fitting added.</li>
 * </ul>
 */
public final class GearInvariantAudit {

    private static final Fig[] TOOL = {Fig.MASS, Fig.SWING, Fig.IMPACT, Fig.DAMAGE, Fig.DIG_SPEED, Fig.DURABILITY, Fig.HARDNESS, Fig.EDGE_TOUGHNESS};
    private static final Fig[] ARMOUR = {Fig.ARMOUR, Fig.ARMOUR_TOUGHNESS, Fig.MASS, Fig.SLOW};
    private static final Fig[] GUN = {Fig.MASS, Fig.KICK, Fig.SPREAD};

    private GearInvariantAudit() {
    }

    public static List<String> run(GearData data, Map<ResourceLocation, Material> mats) {
        List<String> out = new ArrayList<>();
        tools(data, mats, out);
        for (Map.Entry<ResourceLocation, Material> m : mats.entrySet()) {
            float h = m.getValue().hardness().value(), t = io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.toughness(m.getValue());
            out.add("TIER " + m.getKey().getPath() + " hardness=" + h + " toughness=" + t + " tier=" + ModularTuning.harvestClass(h, t));
        }
        armour(data, mats, out);
        for (int m = 0; m <= 200; m += 4)
            out.add("SLOW " + m + " " + WornLoad.slow((float) m));
        guns(data, mats, out);
        return out;
    }

    // --- tools -------------------------------------------------------------------------------

    private static void tools(GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        ResourceLocation id = id("hafted_tool");
        GearType type = data.types().get(id);
        if (type == null) {
            out.add("ERROR no hafted_tool type");
            return;
        }
        Optional<GearBuild> base = PanelAudit.draw(id, type, Map.of(), data, mats);
        if (base.isEmpty()) {
            out.add("ERROR hafted_tool does not draw");
            return;
        }
        GearType.Socket head = type.sockets().get("head");
        for (Map.Entry<String, String> face : Map.of("pick", "pickaxe_head", "sword", "blade").entrySet()) {
            PartBenchShaping.Option shape = ToolDesigns.shapes(head, data.types()).stream()
                    .filter(o -> o.partId().getPath().equals(face.getValue()) && o.variant().name().equals("standard")).findFirst().orElse(null);
            if (shape == null) {
                out.add("ERROR no standard " + face.getValue() + " shape");
                continue;
            }
            for (Material.Located l : ToolDesigns.materials(type, "head", shape, mats)) {
                GearBuild d = base.get().with("head", List.of(ToolDesigns.part("head", head, l, shape, 1)));
                Optional<ModularFigures> f = bake(d, data, mats);
                if (f.isEmpty())
                    continue;
                out.add("TOOL " + face.getKey() + " " + l.id().getPath() + " " + figs(f.get(), TOOL) + " tier="
                        + ModularTuning.harvestClass(f.get().get(Fig.HARDNESS), f.get().get(Fig.EDGE_TOUGHNESS)));
            }
            // one material, the head grown: the blade's length and thickness, the pick's head size
            ResourceLocation steel = ResourceLocation.parse("feedback:steel");
            Optional<Material.Located> sl = ToolDesigns.located(head, shape, steel, mats);
            if (sl.isEmpty())
                continue;
            GearBuild.Fill fill = ToolDesigns.part("head", head, sl.get(), shape, 1);
            for (Map.Entry<String, io.github.soundgoodizerfan.feedback.modular.schema.GearAxis> a : shape.part().axes().entrySet()) {
                if (!a.getValue().scales())
                    continue;
                float lo = a.getValue().min(), hi = a.getValue().max();
                for (int i = 0; i <= 8; i++) {
                    float v = lo + (hi - lo) * i / 8f;
                    Map<String, Float> axes = new java.util.HashMap<>(fill.axes());
                    axes.put(a.getKey(), v);
                    GearBuild d = base.get().with("head", List.of(withAxes(fill, axes)));
                    bake(d, data, mats).ifPresent(f -> out.add("SIZE " + face.getKey() + " steel " + a.getKey() + " " + axes.get(a.getKey()) + " " + figs(f, TOOL)));
                }
            }
        }
    }

    // --- armour ------------------------------------------------------------------------------

    private static void armour(GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        for (String t : new String[] {"helmet", "chestplate", "leggings", "boots"}) {
            ResourceLocation id = id(t);
            GearType type = data.types().get(id);
            if (type == null) {
                out.add("ERROR no " + t + " type");
                continue;
            }
            Optional<GearBuild> base = PanelAudit.draw(id, type, Map.of(), data, mats);
            if (base.isEmpty()) {
                out.add("ERROR " + t + " does not draw");
                continue;
            }
            GearType.Socket socket = type.sockets().get("plate");
            PartBenchShaping.Option shape = ToolDesigns.shaped(socket) ? ToolDesigns.standard(socket, data.types()) : null;
            for (Material.Located l : ToolDesigns.materials(type, "plate", shape, mats)) {
                GearBuild.Fill fill = ToolDesigns.part("plate", socket, l, shape, 1);
                if (fill == null)
                    continue;
                bake(base.get().with("plate", List.of(fill)), data, mats)
                        .ifPresent(f -> out.add("ARMOUR " + t + " " + l.id().getPath() + " " + figs(f, ARMOUR)));
            }
        }
    }

    // --- guns --------------------------------------------------------------------------------

    private static void guns(GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        ResourceLocation id = id("gun");
        GearType type = data.types().get(id);
        Optional<GearBuild> base = type == null ? Optional.empty() : PanelAudit.draw(id, type, Map.of(), data, mats);
        if (base.isEmpty()) {
            out.add("ERROR gun does not draw");
            return;
        }
        bake(base.get(), data, mats).ifPresent(f -> out.add("GUN bare " + figs(f, GUN)));
        for (String socket : new String[] {"stock", "foregrip", "counterweight", "sight", "suppressor", "bipod", "hydraulic_buffer", "thermal_sleeve"}) {
            GearType.Socket s = type.sockets().get(socket);
            if (s == null)
                continue;
            PartBenchShaping.Option shape = ToolDesigns.shaped(s) ? ToolDesigns.standard(s, data.types()) : null;
            List<Material.Located> choices = ToolDesigns.materials(type, socket, shape, mats);
            Optional<Material.Located> pick = ToolDesigns.choose(type, socket, s, shape, choices, null);
            if (pick.isEmpty())
                continue;
            GearBuild d = base.get().with(socket, List.of(ToolDesigns.part(socket, s, pick.get(), shape, 1)));
            bake(d, data, mats).ifPresent(f -> out.add("GUN +" + socket + " " + figs(f, GUN)));
        }
    }

    // --- shared ------------------------------------------------------------------------------

    private static GearBuild.Fill withAxes(GearBuild.Fill was, Map<String, Float> axes) {
        return new GearBuild.Fill(was.part(), was.variant(), was.materials(), was.form(), was.count(), axes,
                was.aimed(), was.work(), was.flaw(), was.attuned(), was.state(), was.dye(), was.held());
    }

    private static ResourceLocation id(String path) {
        return io.github.soundgoodizerfan.feedback.Feedback.id(path);
    }

    private static String figs(ModularFigures f, Fig[] which) {
        StringBuilder b = new StringBuilder();
        for (Fig g : which)
            b.append(g.name().toLowerCase(java.util.Locale.ROOT)).append('=').append(f.get(g)).append(' ');
        return b.toString().trim();
    }

    /**
     * The bake of {@code d} as one built item: {@code ToolDesigns.part} draws a shaped part with its stock cell count as the fill's count, and the volume
     * multiplies cells by count, so a drawing weighs a part cells-fold over; a part item the Engineering Table assembles has count 1.
     */
    private static Optional<ModularFigures> bake(GearBuild d, GearData data, Map<ResourceLocation, Material> mats) {
        GearType type = data.types().get(d.type());
        Map<String, List<GearBuild.Fill>> sockets = new LinkedHashMap<>();
        d.sockets().forEach((name, fills) -> {
            GearType.Socket socket = type == null ? null : type.sockets().get(name);
            sockets.put(name, socket != null && ToolDesigns.shaped(socket) ? fills.stream().map(f -> withCount(f, 1)).toList() : fills);
        });
        try {
            return BenchUses.bake(new GearBuild(d.type(), sockets, d.edge(), d.colour(), d.fine()), data, mats, true);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static GearBuild.Fill withCount(GearBuild.Fill was, int count) {
        return new GearBuild.Fill(was.part(), was.variant(), was.materials(), was.form(), count, was.axes(),
                was.aimed(), was.work(), was.flaw(), was.attuned(), was.state(), was.dye(), was.held());
    }
}

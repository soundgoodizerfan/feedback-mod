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
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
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

    private static final Fig[] TOOL = {Fig.MASS, Fig.SWING, Fig.IMPACT, Fig.DAMAGE, Fig.DIG_SPEED, Fig.DURABILITY, Fig.HARDNESS, Fig.EDGE_TOUGHNESS, Fig.REACH, Fig.BALANCE};
    private static final Fig[] ARMOUR = {Fig.ARMOUR, Fig.ARMOUR_TOUGHNESS, Fig.MASS, Fig.SLOW, Fig.PIERCE_RESIST, Fig.KNOCKBACK_RESISTANCE};
    private static final Fig[] ARMPART = {Fig.ARMOUR, Fig.MASS, Fig.DURABILITY};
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
        for (net.minecraft.world.item.Item it : new net.minecraft.world.item.Item[] {net.minecraft.world.item.Items.IRON_CHESTPLATE,
                net.minecraft.world.item.Items.CHAINMAIL_CHESTPLATE, net.minecraft.world.item.Items.LEATHER_CHESTPLATE, net.minecraft.world.item.Items.DIAMOND_CHESTPLATE})
            out.add("VANILLA " + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it).getPath() + " mass=" + WornLoad.of(new net.minecraft.world.item.ItemStack(it)));
        relics(data, mats, out);
        gunDraws(data, mats, out);
        armourCurve(out);
        armourParts(data, mats, out);
        bows(data, mats, out);
        thrown(data, mats, out);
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
                        + ModularTuning.harvestClass(f.get().get(Fig.HARDNESS), f.get().get(Fig.EDGE_TOUGHNESS))
                        + " chip=" + io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.cleanHardness(f.get().get(Fig.EDGE_TOUGHNESS), f.get().get(Fig.HARDNESS), base.get().edge())
                        + " rod=" + (mats.get(l.id()).traits().contains(io.github.soundgoodizerfan.feedback.process.Material.Trait.ASSEMBLY) ? 1 : 0));
            }
            // one forging flaw on a steel blade: the tier must hold
            ResourceLocation steelId = ResourceLocation.parse("feedback:steel");
            ToolDesigns.located(head, shape, steelId, mats).ifPresent(sl0 -> {
                GearBuild.Fill plain = ToolDesigns.part("head", head, sl0, shape, 1);
                for (int flaw = 0; flaw <= 2; flaw++) {
                    GearBuild.Fill flawed = new GearBuild.Fill(plain.part(), plain.variant(), plain.materials(), plain.form(), plain.count(), plain.axes(),
                            plain.aimed(), plain.work(), flaw, plain.attuned(), plain.state(), plain.dye(), plain.held(), plain.look());
                    int n = flaw;
                    bake(base.get().with("head", List.of(flawed)), data, mats).ifPresent(f -> out.add("FLAW " + face.getKey() + " steel " + n + " "
                            + figs(f, TOOL) + " tier=" + ModularTuning.harvestClass(f.get(Fig.HARDNESS), f.get(Fig.EDGE_TOUGHNESS))));
                }
            });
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

    /**
     * {@code GUNDRAW <type> <socket> <part> <variant> faces=N hash=H}: every gun type drawn through the real path with each shape of each socket
     * fitted in turn (and once with every socket fitted), so the data the drawing reads (roles, variants, glowing sockets) is part of the dump.
     */
    private static void gunDraws(GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        for (String name : List.of("gun", "flintlock", "electric_gun", "launcher", "caster")) {
            ResourceLocation id = id(name);
            GearType type = data.types().get(id);
            if (type == null) {
                out.add("ERROR no gun type " + name);
                continue;
            }
            Optional<GearBuild> base = PanelAudit.draw(id, type, Map.of(), data, mats);
            if (base.isEmpty()) {
                out.add("ERROR gun type " + name + " does not draw");
                continue;
            }
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
            out.add(io.github.soundgoodizerfan.feedback.client.gun.GunDrawAudit.line(name + " base", stackOf(item, base.get()), mats));
            GearBuild all = base.get();
            for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet()) {
                GearType.Socket socket = e.getValue();
                if (socket.wants().held())
                    continue;
                List<PartBenchShaping.Option> shapes = ToolDesigns.shapes(socket, data);
                if (shapes.isEmpty()) {
                    List<Material.Located> choices = ToolDesigns.materials(type, e.getKey(), (PartBenchShaping.Option) null, mats);
                    Optional<Material.Located> pick = ToolDesigns.choose(type, e.getKey(), socket, null, choices, null);
                    if (pick.isPresent()) {
                        GearBuild.Fill f = ToolDesigns.part(e.getKey(), socket, pick.get(), null, 1);
                        GearBuild d = base.get().with(e.getKey(), List.of(f));
                        out.add(io.github.soundgoodizerfan.feedback.client.gun.GunDrawAudit.line(name + " " + e.getKey() + " " + f.part().getPath() + " stock", stackOf(item, d), mats));
                        all = all.with(e.getKey(), List.of(f));
                    }
                    continue;
                }
                boolean first = true;
                for (PartBenchShaping.Option o : shapes) {
                    List<Material.Located> choices = ToolDesigns.materials(type, e.getKey(), o, mats);
                    Optional<Material.Located> pick = ToolDesigns.choose(type, e.getKey(), socket, o, choices, null);
                    if (pick.isEmpty())
                        continue;
                    GearBuild.Fill f = ToolDesigns.part(e.getKey(), socket, pick.get(), o, 1);
                    GearBuild d = base.get().with(e.getKey(), List.of(f));
                    out.add(io.github.soundgoodizerfan.feedback.client.gun.GunDrawAudit.line(name + " " + e.getKey() + " " + o.partId().getPath() + " " + o.variant().name(), stackOf(item, d), mats));
                    if (first) {
                        all = all.with(e.getKey(), List.of(f));
                        first = false;
                    }
                }
            }
            out.add(io.github.soundgoodizerfan.feedback.client.gun.GunDrawAudit.line(name + " all", stackOf(item, all), mats));
        }
    }

    private static net.minecraft.world.item.ItemStack stackOf(net.minecraft.world.item.Item item, GearBuild build) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(item);
        stack.set(io.github.soundgoodizerfan.feedback.registry.FModular.BUILD.get(), build);
        return stack;
    }

    private static final Fig[] RELIC = {Fig.MASS, Fig.DAMAGE, Fig.DURABILITY, Fig.IMPACT, Fig.ARMOUR, Fig.REACH};

    /** {@code RELIC <id> k=v ...}: the figures of every relic's authored build, as the bake reads them, so a relic cannot silently stop baking or move. */
    private static void relics(GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        Map<ResourceLocation, Material> all = new java.util.TreeMap<>(mats);
        io.github.soundgoodizerfan.feedback.process.MaterialTable.skippedRelics().forEach(all::putIfAbsent);
        all.forEach((id, m) -> {
            if (m.get(io.github.soundgoodizerfan.feedback.process.MaterialFacets.RELIC).flatMap(r -> r.build()).isEmpty())
                return;
            var made = io.github.soundgoodizerfan.feedback.modular.item.RelicBuilds.make(id, m, data, all);
            if (made.build().isEmpty()) {
                out.add("ERROR relic " + id + " does not build: " + made.problems());
                return;
            }
            Optional<ModularFigures> f = bake(made.build().get(), data, all);
            if (f.isEmpty())
                out.add("ERROR relic " + id + " does not bake");
            else
                out.add("RELIC " + id.getPath() + " " + figs(f.get(), RELIC));
        });
    }

    /** The share of a plate's whole durability one hit of {@code wear} points cracks off it ({@code ModularStacks.shatter}). */
    private static float shatterShare(ModularFigures f, int wear) {
        int max = Math.max(1, Math.round(f.get(Fig.DURABILITY)));
        return io.github.soundgoodizerfan.feedback.modular.item.ModularStacks.shatter(f.get(Fig.EDGE_TOUGHNESS), f.get(Fig.HARDNESS), max, wear) / (float) max;
    }

    /** The attribute ceilings and the damage curve the game really uses: {@code ATTR armor=max toughness=max} and {@code CURVE armour toughness damage after}. */
    private static void armourCurve(List<String> out) {
        out.add("ATTR armor=" + ((net.minecraft.world.entity.ai.attributes.RangedAttribute) net.minecraft.world.entity.ai.attributes.Attributes.ARMOR.value()).getMaxValue()
                + " toughness=" + ((net.minecraft.world.entity.ai.attributes.RangedAttribute) net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS.value()).getMaxValue());
        for (float armour : new float[] {0, 5, 10, 15, 20, 30, 50, 100, 300})
            for (float toughness : new float[] {0, 2, 8, 20})
                for (float damage : new float[] {2, 7, 20, 60})
                    out.add("CURVE " + armour + " " + toughness + " " + damage + " " + io.github.soundgoodizerfan.feedback.combat.gear.ArmourCurve.after(damage, armour, toughness));
    }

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
                        .ifPresent(f -> out.add("ARMOUR " + t + " " + l.id().getPath() + " " + figs(f, ARMOUR)
                                + " durability=" + f.get(Fig.DURABILITY)
                                + " shatter_light=" + shatterShare(f, 1) + " shatter_big=" + shatterShare(f, 5)));
            }
        }
    }

    /**
     * The same plate in other thicknesses, widths and with other linings, gloves and bracers: {@code ARMBUILT work armour mass durability},
     * {@code ARMWIDTH width armour mass durability} (steel chestplate), and {@code ADDON <what> <material> armour} per material.
     */
    private static void armourParts(GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        ResourceLocation chest = id("chestplate");
        GearType type = data.types().get(chest);
        Optional<GearBuild> base = type == null ? Optional.empty() : PanelAudit.draw(chest, type, Map.of(), data, mats);
        if (base.isEmpty()) {
            out.add("ERROR no chestplate to sweep");
            return;
        }
        GearType.Socket socket = type.sockets().get("plate");
        PartBenchShaping.Option shape = ToolDesigns.shaped(socket) ? ToolDesigns.standard(socket, data.types()) : null;
        Material.Located steel = ToolDesigns.located(socket, shape, id("steel"), mats).orElse(null);
        if (steel == null) {
            out.add("ERROR no steel plate");
            return;
        }
        GearBuild.Fill plate = ToolDesigns.part("plate", socket, steel, shape, 1);
        for (float work : new float[] {1.5f, 1f, 0.67f}) {
            GearBuild.Fill f = new GearBuild.Fill(plate.part(), plate.variant(), plate.materials(), plate.form(), plate.count(), plate.axes(), plate.aimed(), work,
                    plate.flaw(), plate.attuned(), plate.state(), plate.dye(), plate.held(), plate.look());
            bake(base.get().with("plate", List.of(f)), data, mats).ifPresent(g -> out.add("ARMBUILT " + work + " " + figs(g, ARMPART)));
        }
        GearAxis width = shape == null ? null : shape.part().axes().get("width");
        if (width != null)
            for (float w : new float[] {width.min(), width.def(), width.max()})
                bake(base.get().with("plate", List.of(plate.withAxis("width", w))), data, mats).ifPresent(g -> out.add("ARMWIDTH " + w + " " + figs(g, ARMPART)));
        // the drawing the panel shows weighs the part's real mass: litres x cells x density, once
        bake(base.get().with("plate", List.of(plate)), data, mats).ifPresent(g -> {
            GearPart part = data.parts().get(plate.part());
            float cells = part.variants().stream().filter(v -> v.name().equals(plate.variant())).findFirst().map(GearPart.Variant::cells).filter(c -> c > 0f).orElse(part.cells());
            out.add("MASSCHK chestplate steel drawn=" + g.get(Fig.MASS) + " expect=" + part.litres() * cells * mats.get(id("steel")).density().muPerMb());
        });
        addon(data, mats, "chestplate", "underlayer", "lining", out);
        for (String[] c : new String[][] {{"glove", "metacarpal", "glove"}, {"bracer", "bracer_shell", "bracer"}}) {
            ResourceLocation cid = id(c[0]);
            GearType ct = data.types().get(cid);
            if (ct != null)
                addon(data, mats, c[0], c[1], c[2], out);
        }
    }

    private static void addon(GearData data, Map<ResourceLocation, Material> mats, String typeName, String socketName, String tag, List<String> out) {
        ResourceLocation id = id(typeName);
        GearType type = data.types().get(id);
        Optional<GearBuild> base = PanelAudit.draw(id, type, Map.of(), data, mats);
        GearType.Socket socket = type.sockets().get(socketName);
        if (base.isEmpty() || socket == null)
            return;
        PartBenchShaping.Option shape = ToolDesigns.shaped(socket) ? ToolDesigns.standard(socket, data.types()) : null;
        for (Material.Located l : ToolDesigns.materials(type, socketName, shape, mats)) {
            GearBuild.Fill fill = ToolDesigns.part(socketName, socket, l, shape, 1);
            if (fill == null)
                continue;
            bake(base.get().with(socketName, List.of(fill)), data, mats)
                    .ifPresent(f -> out.add("ADDON " + tag + " " + l.id().getPath() + " armour=" + f.get(Fig.ARMOUR)));
        }
    }

    /** {@code BOWDEFAULT velocity=} of the bow as the panel draws it, {@code BOW limbs|string <material> strength mass velocity draw} per material. */
    private static void bows(GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        ResourceLocation id = id("bow");
        GearType type = data.types().get(id);
        Optional<GearBuild> base = type == null ? Optional.empty() : PanelAudit.draw(id, type, Map.of(), data, mats);
        if (base.isEmpty()) {
            out.add("ERROR no bow to sweep");
            return;
        }
        bake(base.get(), data, mats).ifPresent(f -> out.add("BOWDEFAULT velocity=" + f.get(Fig.VELOCITY) + " draw=" + f.get(Fig.DRAW)));
        // limbs are swept with a string strong enough never to cap them; strings with the default limbs
        GearBuild strongString = base.get();
        GearType.Socket stringSocket = type.sockets().get("string");
        PartBenchShaping.Option stringShape = ToolDesigns.shaped(stringSocket) ? ToolDesigns.standard(stringSocket, data.types()) : null;
        Material.Located strong = ToolDesigns.located(stringSocket, stringShape, id("aramid"), mats).orElse(null);
        if (strong != null)
            strongString = base.get().with("string", List.of(ToolDesigns.part("string", stringSocket, strong, stringShape, 1)));
        for (String socketName : new String[] {"limbs", "string"}) {
            GearBuild frame = socketName.equals("limbs") ? strongString : base.get();
            GearType.Socket socket = type.sockets().get(socketName);
            PartBenchShaping.Option shape = ToolDesigns.shaped(socket) ? ToolDesigns.standard(socket, data.types()) : null;
            for (Material.Located l : ToolDesigns.materials(type, socketName, shape, mats)) {
                GearBuild.Fill fill = ToolDesigns.part(socketName, socket, l, shape, 1);
                if (fill == null)
                    continue;
                bake(frame.with(socketName, List.of(fill)), data, mats).ifPresent(f -> out.add("BOW " + socketName + " " + l.id().getPath()
                        + " strength=" + io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.strength(l.material()) + " mass=" + f.get(Fig.MASS)
                        + " velocity=" + f.get(Fig.VELOCITY) + " draw=" + f.get(Fig.DRAW)));
            }
        }
    }

    /** {@code THROWN <material> mass launch damage0 damage32}: an axe head in each material thrown at full effort, the blow arriving at once and after 32 blocks of air. */
    private static void thrown(GearData data, Map<ResourceLocation, Material> mats, List<String> out) {
        ResourceLocation id = id("hafted_tool");
        GearType type = data.types().get(id);
        Optional<GearBuild> base = type == null ? Optional.empty() : PanelAudit.draw(id, type, Map.of(), data, mats);
        if (base.isEmpty())
            return;
        GearType.Socket head = type.sockets().get("head");
        PartBenchShaping.Option shape = ToolDesigns.shapes(head, data.types()).stream()
                .filter(o -> o.partId().getPath().equals("axe_head") && o.variant().name().equals("standard")).findFirst().orElse(null);
        if (shape == null)
            return;
        for (Material.Located l : ToolDesigns.materials(type, "head", shape, mats)) {
            bake(base.get().with("head", List.of(ToolDesigns.part("head", head, l, shape, 1))), data, mats).ifPresent(f -> {
                float mass = f.get(Fig.MASS), launch = io.github.soundgoodizerfan.feedback.modular.combat.Throwing.launchSpeed(mass);
                float dmg = f.get(Fig.DAMAGE) * io.github.soundgoodizerfan.feedback.modular.combat.Throwing.steadiness(f.get(Fig.BALANCE));
                out.add("THROWN " + l.id().getPath() + " mass=" + mass + " launch=" + launch
                        + " damage0=" + dmg * io.github.soundgoodizerfan.feedback.modular.combat.Throwing.speedShare(launch)
                        + " damage32=" + dmg * io.github.soundgoodizerfan.feedback.modular.combat.Throwing.speedShare(
                                io.github.soundgoodizerfan.feedback.modular.combat.Throwing.speedAfter(launch, 32f)));
            });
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
        rounds(data, mats, type, base.get(), out);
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

    /** The calibre table, every bore the barrel can be set to, whether a round fits each, and what bullets do from the default gun. */
    private static void rounds(GearData data, Map<ResourceLocation, Material> mats, GearType type, GearBuild base, List<String> out) {
        StringBuilder t = new StringBuilder("CALIBRES");
        for (int c : io.github.soundgoodizerfan.feedback.weapon.Calibres.MM)
            t.append(' ').append(c);
        out.add(t.toString());
        GearType.Socket barrel = type.sockets().get("barrel");
        PartBenchShaping.Option shape = ToolDesigns.shaped(barrel) ? ToolDesigns.standard(barrel, data.types()) : null;
        io.github.soundgoodizerfan.feedback.modular.schema.GearAxis bore = shape == null ? null : shape.part().axes().get("bore");
        GearBuild.Fill fill = base.fill("barrel");
        if (bore == null || fill == null) {
            out.add("ERROR no barrel bore axis");
            return;
        }
        java.util.TreeSet<Float> stops = new java.util.TreeSet<>();
        for (float v = bore.min(); v <= bore.max() + 1e-4f; v += 0.25f)
            stops.add(bore.snap(v));
        for (float b : stops) {
            Map<String, Float> axes = new java.util.HashMap<>(fill.axes());
            axes.put("bore", b);
            axes.put("outer", b + 10f);
            GearBuild d = base.with("barrel", List.of(withAxes(fill, axes)));
            Optional<io.github.soundgoodizerfan.feedback.weapon.GunSpec> spec = io.github.soundgoodizerfan.feedback.weapon.GunSpec.of(d, type, mats);
            int round = Math.round(b);
            boolean fits = spec.isPresent() && spec.get().bake(mats, io.github.soundgoodizerfan.feedback.weapon.Cartridge.reference(round)).isPresent();
            out.add("BORE " + b + " round=" + round + " fits=" + (fits ? 1 : 0));
        }
        Optional<io.github.soundgoodizerfan.feedback.weapon.GunSpec> spec = io.github.soundgoodizerfan.feedback.weapon.GunSpec.of(base, type, mats);
        if (spec.isEmpty()) {
            out.add("ERROR default gun is no powder gun");
            return;
        }
        int bore9 = Math.round(spec.get().boreMmReal());
        ResourceLocation brass = io.github.soundgoodizerfan.feedback.Feedback.id("brass"), powder = io.github.soundgoodizerfan.feedback.Feedback.id("gunpowder");
        for (String b : new String[] {"aluminium", "lead", "gold", "copper", "iron", "steel", "tungsten", "osmium"}) {
            Material m = mats.get(io.github.soundgoodizerfan.feedback.Feedback.id(b));
            if (m == null)
                continue;
            io.github.soundgoodizerfan.feedback.weapon.Cartridge round = new io.github.soundgoodizerfan.feedback.weapon.Cartridge(bore9, brass, powder,
                    io.github.soundgoodizerfan.feedback.weapon.Cartridge.nominalCharge(bore9), m == null ? null : io.github.soundgoodizerfan.feedback.Feedback.id(b));
            Optional<io.github.soundgoodizerfan.feedback.weapon.GunFigures> f = spec.get().bake(mats, round);
            if (f.isEmpty())
                continue;
            io.github.soundgoodizerfan.feedback.weapon.GunFigures g = f.get();
            float speed = g.muzzleSpeed() * 20f, mass = g.projectileMass().value();
            float momentum = mass * speed;
            float drag = io.github.soundgoodizerfan.feedback.weapon.GunTuning.GUN_DRAG_PER_TICK * io.github.soundgoodizerfan.feedback.weapon.GunShots.massDrag(mass);
            float v = 1f;
            for (int i = 0; i < 64 / Math.max(0.01f, g.muzzleSpeed()); i++)
                v *= 1f - drag;
            float hardness = io.github.soundgoodizerfan.feedback.weapon.GunTuning.GUN_WEAR_REF_HARDNESS;
            out.add("BULLET " + b + " mass=" + mass + " hardness=" + m.hardness().value() + " speed=" + speed + " energy=" + g.muzzleEnergy()
                    + " damage=" + g.muzzleEnergy() * io.github.soundgoodizerfan.feedback.weapon.GunTuning.GUN_DAMAGE_PER_WORK + " momentum=" + momentum
                    + " impulse=" + g.impulse() + " kick=" + g.kickDeg() + " keep64=" + v * v
                    + " pierce=" + io.github.soundgoodizerfan.feedback.weapon.GunShots.pierce(20f * momentum / io.github.soundgoodizerfan.feedback.weapon.GunTuning.GUN_PIERCE_REF_MOMENTUM, 10f)
                    + " wear=" + round.boreWear(mats));
        }
    }

    // --- shared ------------------------------------------------------------------------------

    private static GearBuild.Fill withAxes(GearBuild.Fill was, Map<String, Float> axes) {
        return new GearBuild.Fill(was.part(), was.variant(), was.materials(), was.form(), was.count(), axes,
                was.aimed(), was.work(), was.flaw(), was.attuned(), was.state(), was.dye(), was.held(), was.look());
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

    /** The bake of {@code d} exactly as the Blueprint panel draws it: a drawn part must weigh what its built item does ({@code MASSCHK}). */
    private static Optional<ModularFigures> bake(GearBuild d, GearData data, Map<ResourceLocation, Material> mats) {
        try {
            return BenchUses.bake(d, data, mats, true);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}

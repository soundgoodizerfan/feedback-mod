// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soundgoodizerfan.feedback.Feedback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Loads the new modular model from {@code data/<ns>/modular/}: {@code type/}, {@code part/} and {@code quantity/} in one listener, so
 * the audit sees all three at once. Dish types load from the same folder and are kept apart ({@link #dishes}).
 */
public class GearData extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY = "modular";

    private static final GearData INSTANCE = new GearData();

    private Map<ResourceLocation, GearType> types = Map.of();
    private Map<ResourceLocation, GearType> dishes = Map.of();
    private Map<ResourceLocation, GearType> all = Map.of();
    private Map<ResourceLocation, GearPart> parts = Map.of();
    private Map<String, Quantity> quantities = Map.of();

    private GearData() {
        super(new com.google.gson.GsonBuilder().create(), DIRECTORY);
    }

    public static GearData get() {
        return INSTANCE;
    }

    /** The client's copy, synced from the server ({@code GearDataSyncPayload}); null until one arrives. */
    private static GearData client;
    private static int generation;

    /** The model this JVM knows: the client's copy when it has one, else the server's. */
    public static GearData known() {
        return client == null ? INSTANCE : client;
    }

    /** The model as {@code level}'s side knows it. */
    public static GearData on(net.minecraft.world.level.Level level) {
        return level.isClientSide && client != null ? client : INSTANCE;
    }

    /** Bumped on every load, so a cache over the model knows it is stale. */
    public static int generation() {
        return generation;
    }

    /** Every file as loaded, by id with its folder: what the server sends a client. */
    private Map<ResourceLocation, String> raw = Map.of();

    public Map<ResourceLocation, String> raw() {
        return raw;
    }

    /** Takes the server's files on a client. */
    public static void setClient(Map<ResourceLocation, String> files) {
        GearData copy = new GearData();
        Map<ResourceLocation, JsonElement> json = new java.util.HashMap<>();
        files.forEach((id, text) -> json.put(id, com.google.gson.JsonParser.parseString(text)));
        copy.load(json, false);
        client = copy;
    }

    /** Every type but the dishes: what the Engineering Table, the Blueprint Table and every gear reader see. */
    public Map<ResourceLocation, GearType> types() {
        return types;
    }

    /** The dish types ({@link GearType#DISH} behaviour): made at the Prep Table only, so no gear reader ever meets one. */
    public Map<ResourceLocation, GearType> dishes() {
        return dishes;
    }

    /** Every type, dishes too: for what draws, prints or bakes any design by its own type. */
    public Map<ResourceLocation, GearType> all() {
        return all;
    }

    /** A type of either kind, by id. */
    public GearType any(ResourceLocation id) {
        return all.get(id);
    }

    public Map<ResourceLocation, GearPart> parts() {
        return parts;
    }

    /** Every quantity a part may carry and a type may read, by name. */
    public Map<String, Quantity> quantities() {
        return quantities;
    }

    /**
     * A named physical number a part carries: the interface between parts and types.
     *
     * @param unit lang key tail for its unit ({@code modular.feedback.unit.<unit>}).
     */
    public record Quantity(String unit) {
        public static final Codec<Quantity> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("unit", "").forGetter(Quantity::unit)).apply(i, Quantity::new));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> json, ResourceManager resources, ProfilerFiller profiler) {
        load(json, true);
    }

    private void load(Map<ResourceLocation, JsonElement> json, boolean server) {
        generation++;
        Map<ResourceLocation, String> files = new TreeMap<>();
        json.forEach((id, element) -> files.put(id, element.toString()));
        raw = Map.copyOf(files);
        Map<ResourceLocation, GearType> t = new TreeMap<>();
        Map<ResourceLocation, GearPart> p = new TreeMap<>();
        Map<String, Quantity> q = new TreeMap<>();
        json.forEach((id, element) -> {
            String path = id.getPath();
            int slash = path.indexOf('/');
            String folder = slash < 0 ? "" : path.substring(0, slash);
            ResourceLocation own = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path.substring(slash + 1));
            switch (folder) {
                case "type" -> GearType.CODEC.parse(JsonOps.INSTANCE, element)
                        .resultOrPartial(e -> Feedback.LOGGER.error("Bad modular type {}: {}", own, e)).ifPresent(v -> t.put(own, v));
                case "part" -> GearPart.CODEC.parse(JsonOps.INSTANCE, element)
                        .resultOrPartial(e -> Feedback.LOGGER.error("Bad modular part {}: {}", own, e)).ifPresent(v -> p.put(own, v));
                case "quantity" -> Codec.unboundedMap(Codec.STRING, Quantity.CODEC).parse(JsonOps.INSTANCE, element)
                        .resultOrPartial(e -> Feedback.LOGGER.error("Bad modular quantity list {}: {}", own, e)).ifPresent(q::putAll);
                default -> Feedback.LOGGER.error("Modular data {} is in no known folder (type, part, quantity)", id);
            }
        });
        Map<ResourceLocation, GearType> d = new TreeMap<>();
        t.forEach((id, type) -> {
            if (type.behaviour().equals(GearType.DISH))
                d.put(id, type);
        });
        t.keySet().removeAll(d.keySet());
        // Sorted, not Map.copyOf: that iterates in a per-JVM random order, and the bench sends a shape as its index in a scan of these maps, so a server and its client must scan alike.
        types = java.util.Collections.unmodifiableMap(new TreeMap<>(t));
        dishes = java.util.Collections.unmodifiableMap(new TreeMap<>(d));
        Map<ResourceLocation, GearType> both = new TreeMap<>(t);
        both.putAll(d);
        all = java.util.Collections.unmodifiableMap(both);
        parts = java.util.Collections.unmodifiableMap(new TreeMap<>(p));
        quantities = Map.copyOf(q);
        if (!server)
            return;
        audit(all, parts, quantities).forEach(problem -> Feedback.LOGGER.error("Modular model: {}", problem));
        io.github.soundgoodizerfan.feedback.modular.attunement.AttunementField.clear();
        io.github.soundgoodizerfan.feedback.modular.type.ModularMeasures.problems(this).forEach(problem -> Feedback.LOGGER.error("Modular measures: {}", problem));
        // the tables' check needs the materials, which may load after this
        var materials = io.github.soundgoodizerfan.feedback.process.MaterialTable.get().materials();
        if (!materials.isEmpty())
            io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly.auditGear(this, materials).forEach(problem -> Feedback.LOGGER.error("Modular types: {}", problem));
        if (!materials.isEmpty() && !net.neoforged.fml.loading.FMLEnvironment.production)
            io.github.soundgoodizerfan.feedback.process.FoodNames.unreachable(this, materials).forEach(name -> Feedback.LOGGER.error("Food names: nothing can be called {}", name));
        // the Blueprint Table's part list shows this line on hover; a socket without one shows nothing
        // only a client's language holds the mod's lang file: a dedicated server's has vanilla's alone and would flag every socket
        var lang = net.minecraft.locale.Language.getInstance();
        if (!net.neoforged.fml.loading.FMLEnvironment.dist.isDedicatedServer())
            all.forEach((id, type) -> type.sockets().keySet().forEach(socket -> {
                if (!lang.has("modular.feedback.role." + socket + ".tip"))
                    Feedback.LOGGER.warn("Modular type {}: socket '{}' has no modular.feedback.role.{}.tip description", id, socket, socket);
            }));
        Feedback.LOGGER.info("Loaded the new modular model: {} types, {} dishes, {} parts, {} quantities", types.size(), dishes.size(), parts.size(), quantities.size());
    }

    /** Every reference the files make that does not resolve: a word no part answers, a socket hung on nothing, a quantity not declared. */
    static List<String> audit(Map<ResourceLocation, GearType> types, Map<ResourceLocation, GearPart> parts, Map<String, Quantity> quantities) {
        List<String> out = new ArrayList<>();
        Set<String> words = new HashSet<>();
        parts.values().forEach(part -> {
            words.addAll(part.answers());
            part.variants().forEach(v -> words.addAll(v.answers()));
        });
        parts.forEach((id, part) -> {
            if (!part.item().isEmpty() && !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(part.item())))
                out.add("part " + id + " names a missing item " + part.item());
            if (part.item().isEmpty() && part.stockFills().isEmpty())
                out.add("part " + id + " has no item and no stock_fills: nothing can fill it");
            part.requires().stream().filter(w -> !words.contains(w)).forEach(w -> out.add("part " + id + " requires '" + w + "', which no part answers to"));
            part.quantities().forEach((name, curve) -> {
                if (!quantities.containsKey(name))
                    out.add("part " + id + " carries undeclared quantity '" + name + "'");
                if (!GearPart.Curve.SHAPES.contains(curve.curve()))
                    out.add("part " + id + " quantity '" + name + "' has unknown curve '" + curve.curve() + "'");
                if (curve.curve().equals("fn") && !GearBake.FUNCTIONS.containsKey(curve.fn()))
                    out.add("part " + id + " quantity '" + name + "' names function '" + curve.fn() + "', which is not registered in GearBake.FUNCTIONS");
            });
        });
        types.forEach((id, type) -> {
            int roots = 0, wears = 0;
            for (var e : type.sockets().entrySet()) {
                String name = e.getKey();
                GearType.Socket s = e.getValue();
                if (s.on().isEmpty())
                    roots++;
                else if (!type.sockets().containsKey(s.on()))
                    out.add("type " + id + " socket '" + name + "' hangs on missing socket '" + s.on() + "'");
                if (s.wears())
                    wears++;
                if (!s.wants().held() && !words.contains(s.wants().word()))
                    out.add("type " + id + " socket '" + name + "' wants '" + s.wants().word() + "', which no part answers to");
                s.wants().also().stream().filter(w -> !words.contains(w))
                        .forEach(w -> out.add("type " + id + " socket '" + name + "' also takes '" + w + "', which no part answers to"));
                if (!s.when().isEmpty() && !words.contains(s.when()))
                    out.add("type " + id + " socket '" + name + "' exists when '" + s.when() + "', which no part answers to");
                if (!s.when().isEmpty() && s.on().isEmpty())
                    out.add("type " + id + " socket '" + name + "' has a 'when' but no parent to ask");
                if (s.min() > s.max() || s.max() < 1)
                    out.add("type " + id + " socket '" + name + "' has count " + s.min() + " to " + s.max());
                s.reads().keySet().stream().filter(k -> !quantities.containsKey(k))
                        .forEach(k -> out.add("type " + id + " socket '" + name + "' reads undeclared quantity '" + k + "'"));
                if (!s.variants().isEmpty() && !s.wants().held()) {
                    Set<String> shapes = new HashSet<>();
                    parts.values().stream().filter(part -> part.answers().contains(s.wants().word()))
                            .forEach(part -> part.variants().forEach(v -> shapes.add(v.name())));
                    s.variants().stream().filter(v -> !shapes.contains(v))
                            .forEach(v -> out.add("type " + id + " socket '" + name + "' allows shape '" + v + "', which no part it wants has"));
                }
                if (cycles(type, name))
                    out.add("type " + id + " socket '" + name + "' hangs on itself through its parents");
            }
            if (roots != 1)
                out.add("type " + id + " has " + roots + " root sockets (sockets with no 'on'); it needs exactly one");
            if (wears != 1)
                out.add("type " + id + " has " + wears + " wearing sockets; it needs exactly one");
            type.stats().forEach((stat, s) -> s.add().forEach(c -> {
                int dot = c.of().indexOf('.');
                String socket = dot < 0 ? c.of() : c.of().substring(0, dot);
                if (!type.sockets().containsKey(socket))
                    out.add("type " + id + " stat '" + stat + "' reads missing socket '" + socket + "'");
                if (dot < 0 || !quantities.containsKey(c.of().substring(dot + 1)))
                    out.add("type " + id + " stat '" + stat + "' reads undeclared quantity in '" + c.of() + "'");
            }));
        });
        return out;
    }

    private static boolean cycles(GearType type, String start) {
        Set<String> seen = new HashSet<>();
        String at = start;
        while (at != null && !at.isEmpty()) {
            if (!seen.add(at))
                return true;
            GearType.Socket s = type.sockets().get(at);
            at = s == null ? null : s.on();
        }
        return false;
    }
}

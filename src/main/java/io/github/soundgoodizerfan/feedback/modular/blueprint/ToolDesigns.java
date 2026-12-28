// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.blueprint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularBake;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularFigures;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.Edge;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialNeeds;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import io.github.soundgoodizerfan.feedback.process.FormShape;

/**
 * What can be made, in one place (spec 4.2). The Engineering Table's assemble tab, the Blueprint Table's screen, menu and printing,
 * {@code /feedback give build}, the starter build a vanilla item converts to, the JEI tool cards and the load-time consistency check all ask
 * this class, so a type's sockets, a socket's choices and what counts as makeable cannot be said two ways. It is pure: it takes the type and
 * material tables as arguments and touches no world or screen.
 *
 * <h2>The idea</h2>
 * A build is makeable <b>if the Engineering Table would accept the parts it names</b>. {@link #make} does not re-state the table's rules: it turns the
 * build into the stacks a player would put in the six slots ({@link #stacks}), packs them into slots by capacity ({@link #layout}), and asks
 * {@link ModularAssembly#infer}. What comes back is the tool, so the blueprint's prediction, the table's output and {@code /feedback give build}
 * are one computation.
 *
 * <h2>What a drawing is</h2>
 * A type, which of its optional sockets are on, and for each socket a material and, for a shaped part, a shape
 * ({@link PartBenchShaping.Option}: the standard or a variant). Heat and flaws are not part of a drawing: a blueprint is paper, and flaws are
 * what forging adds.
 */
public final class ToolDesigns {

    private ToolDesigns() {
    }

    // --- what exists ----------------------------------------------------------------------------

    /** The types a blueprint can be drawn of: every one, a gun too. A dish is not a gear type: it is written on a recipe card, not drawn. */
    public static List<ResourceLocation> drawable(Map<ResourceLocation, GearType> types) {
        return types.keySet().stream().sorted().toList();
    }

    public static List<ResourceLocation> drawable(GearData data) {
        return drawable(data.types());
    }

    /** The sockets a drawing has with {@code extras} (optional sockets) on, in the type's order, each with how many fills it holds (at least one). */
    public static Map<String, Integer> counts(GearType type, Set<String> extras) {
        Map<String, Integer> out = new LinkedHashMap<>();
        type.sockets().forEach((name, s) -> {
            if (!s.optional() && s.min() > 0)
                out.put(name, s.min());
            else if (extras.contains(name))
                out.put(name, Math.max(1, s.min()));
        });
        return out;
    }

    /** The optional sockets of {@code type}, in order. */
    public static List<String> optionals(GearType type) {
        return type.sockets().entrySet().stream().filter(e -> e.getValue().optional() || e.getValue().min() <= 0).map(Map.Entry::getKey).toList();
    }

    /** Whether the socket takes a shaped part (a part with an item of its own) rather than only raw stock. */
    public static boolean shaped(GearType.Socket socket) {
        return !socket.wants().held() && !partsOf(socket).isEmpty();
    }

    private static List<Map.Entry<ResourceLocation, GearPart>> partsOf(GearType.Socket socket) {
        List<Map.Entry<ResourceLocation, GearPart>> out = new ArrayList<>();
        for (Map.Entry<ResourceLocation, GearPart> p : GearData.known().parts().entrySet())
            if (!p.getValue().item().isEmpty() && !p.getValue().materials().isEmpty() && socket.wants().answeredBy(p.getValue()))
                out.add(p);
        return out;
    }

    /** The first part that fills {@code socket} as plain stock: the part whose slot defaults a raw socket's material choice reads. */
    public static Optional<GearPart> stockPart(GearType.Socket socket) {
        return stockOf(socket).stream().map(Map.Entry::getValue).findFirst();
    }

    /** The parts that fill {@code socket} as plain stock, with the forms and count each takes. */
    private static List<Map.Entry<ResourceLocation, GearPart>> stockOf(GearType.Socket socket) {
        List<Map.Entry<ResourceLocation, GearPart>> out = new ArrayList<>();
        for (Map.Entry<ResourceLocation, GearPart> p : GearData.known().parts().entrySet())
            if (p.getValue().stockFills().isPresent() && socket.wants().answeredBy(p.getValue()))
                out.add(p);
        return out;
    }

    /**
     * Every shape a socket's part can be made in, in the order of the Engineering Table's own list: each part that answers the socket, every variant,
     * those of the part the socket is made for first.
     * Empty for raw stock.
     */
    public static List<PartBenchShaping.Option> shapes(GearType.Socket socket, Map<ResourceLocation, GearType> types) {
        if (!shaped(socket))
            return List.of();
        List<PartBenchShaping.Option> out = new ArrayList<>();
        PartBenchShaping.options(types).stream().filter(o -> socket.wants().answeredBy(o.part())
                && (socket.variants().isEmpty() || socket.variants().contains(o.variant().name()))).forEach(out::add);
        out.sort(java.util.Comparator.comparing(o -> !socket.wants().names(o.part())));
        return out;
    }

    public static List<PartBenchShaping.Option> shapes(GearType.Socket socket, GearData data) {
        return shapes(socket, data.all());
    }

    /**
     * Every material a socket can be drawn in with {@code shape}, each in the first form it comes in that the shape (or, for raw stock, the
     * stock fill) takes: the form of a stock item for a shaped part (the part is made from it), of the item itself for raw stock.
     */
    public static List<Material.Located> materials(GearType.Socket socket, PartBenchShaping.Option shape, Map<ResourceLocation, Material> materials) {
        Cache cache = CACHE.get();
        String key = shape == null ? "" : shape.partId() + "|" + shape.variant().name();
        if (cache == null)
            return scanMaterials(socket, shape, materials);
        return cache.materials.computeIfAbsent(socket, r -> new HashMap<>()).computeIfAbsent(key, k -> scanMaterials(socket, shape, materials));
    }

    /** Answers kept while {@link #consistency} draws every assembly of every type, which asks the same few questions of every material thousands of times; null otherwise. */
    private static final ThreadLocal<Cache> CACHE = new ThreadLocal<>();

    private static final class Cache {
        final Map<GearType.Socket, Map<String, List<Material.Located>>> materials = new java.util.IdentityHashMap<>();
    }

    private static List<Material.Located> scanMaterials(GearType.Socket socket, PartBenchShaping.Option shape, Map<ResourceLocation, Material> materials) {
        if (shape == null) {
            List<GearPart> stock = stockOf(socket).stream().map(Map.Entry::getValue).toList();
            List<String> forms = stock.stream().flatMap(p -> p.stockFills().get().forms().stream()).distinct().toList();
            // a stock part takes a material its form fits and its main slot's needs allow (a chain is cordage)
            return scan(materials, form -> FormShape.fitsAny(forms, form), l -> stock.stream().anyMatch(p -> FormShape.fitsAny(p.stockFills().get().forms(), l.form())
                    && stockAdmits(p, l.material())));
        }
        int stockMb = shape.stockMb(1f);
        return scan(materials, form -> FormShape.fitsAny(shape.stock(), form) && stockMb % io.github.soundgoodizerfan.feedback.registry.FormItems.volume(form) == 0,
                l -> shape.admits(l.material())
                        && (shape.main().kinds().isEmpty() || l.material().kind().map(k -> k.name().toLowerCase(java.util.Locale.ROOT)).filter(shape.main().kinds()::contains).isPresent()));
    }

    /** Whether plain stock of {@code material} meets what stock part {@code part}'s main slot needs. */
    public static boolean stockAdmits(GearPart part, Material material) {
        if (part.materials().isEmpty())
            return true;
        GearPart.Material main = part.materials().values().iterator().next();
        return MaterialNeeds.hasAll(material, main.needs())
                && (main.anyNeeds().isEmpty() || main.anyNeeds().stream().anyMatch(n -> MaterialNeeds.hasAll(material, List.of(n))))
                && (main.kinds().isEmpty() || material.kind().map(k -> k.name().toLowerCase(java.util.Locale.ROOT)).filter(main.kinds()::contains).isPresent());
    }

    /** The needs of the stock parts that fill {@code socket}, for the part-limit audit. */
    public static Set<String> stockNeeds(GearType.Socket socket) {
        Set<String> out = new java.util.LinkedHashSet<>();
        for (Map.Entry<ResourceLocation, GearPart> p : stockOf(socket)) {
            if (p.getValue().materials().isEmpty())
                continue;
            GearPart.Material main = p.getValue().materials().values().iterator().next();
            out.addAll(main.needs());
            out.addAll(main.anyNeeds());
            main.kinds().forEach(k -> out.add("kind:" + k));
        }
        return out;
    }

    /** The materials a part's {@code slot} can be drawn in: the smallest piece of each that the slot's forms and traits take. */
    public static List<Material.Located> slotMaterials(GearPart.Material slot, Map<ResourceLocation, Material> materials) {
        return scan(materials, form -> FormShape.fitsAny(slot.takes(), form), l -> MaterialNeeds.hasAll(l.material(), slot.needs())
                && (slot.kinds().isEmpty() || l.material().kind().map(k -> k.name().toLowerCase(java.util.Locale.ROOT)).filter(slot.kinds()::contains).isPresent()));
    }

    /**
     * Each material in the smallest stock form that passes {@code formFits} and {@code ok}, in id order (ingots before a block, which only fills a
     * shape that is a whole number of blocks; a tie keeps the material's own first form). Walks the {@link FormIndex}, so a socket that takes one form
     * looks at the materials that come in it, not at every material.
     */
    private static List<Material.Located> scan(Map<ResourceLocation, Material> materials, java.util.function.Predicate<String> formFits,
                                               java.util.function.Predicate<Material.Located> ok) {
        java.util.TreeMap<ResourceLocation, FormIndex.Entry> best = new java.util.TreeMap<>();
        FormIndex.of(materials).byForm.forEach((form, entries) -> {
            if (!formFits.test(form))
                return;
            int volume = io.github.soundgoodizerfan.feedback.registry.FormItems.volume(form);
            for (FormIndex.Entry e : entries)
                if (ok.test(e.at))
                    best.merge(e.at.id(), e, (a, b) -> {
                        int va = io.github.soundgoodizerfan.feedback.registry.FormItems.volume(a.at.form());
                        return volume < va || volume == va && b.rank < a.rank ? b : a;
                    });
        });
        List<Material.Located> out = new ArrayList<>(best.size());
        best.values().forEach(e -> out.add(e.at));
        return out;
    }

    /**
     * Every material under each stock form it can be, worked out once per loaded table: the editor's lists ask "who comes in this form" many times
     * per open, and walking all materials for each answer grew with every material added. A material with no stock form (a relic, a fluid) is in none.
     */
    private static final class FormIndex {
        record Entry(Material.Located at, int rank) {}

        private static final Map<Map<ResourceLocation, Material>, FormIndex> BY_TABLE = new java.util.IdentityHashMap<>();

        final Map<String, List<Entry>> byForm = new HashMap<>();

        static synchronized FormIndex of(Map<ResourceLocation, Material> materials) {
            FormIndex index = BY_TABLE.get(materials);
            if (index == null) {
                // Two tables at most are live (server and client copy); an older one is a reload's leftover.
                if (BY_TABLE.size() > 3)
                    BY_TABLE.clear();
                index = new FormIndex();
                FormIndex built = index;
                materials.forEach((id, m) -> {
                    int rank = 0;
                    for (String form : m.stockForms(id))
                        built.byForm.computeIfAbsent(form, f -> new ArrayList<>()).add(new Entry(new Material.Located(id, m, form), rank++));
                });
                BY_TABLE.put(materials, index);
            }
            return index;
        }
    }

    /** As {@link #materials(GearType.Socket, PartBenchShaping.Option, Map)}, keeping only materials the type can bake with in {@code socket} ({@link ModularBake#suits}). */
    public static List<Material.Located> materials(GearType type, String socket, PartBenchShaping.Option shape, Map<ResourceLocation, Material> materials) {
        return materials(type.sockets().get(socket), shape, materials).stream().filter(l -> ModularBake.suits(type, socket, l.material())).toList();
    }

    /** The materials {@code socket} of {@code type} can be drawn in with its standard shape (raw stock when it has none). */
    public static List<Material.Located> materials(GearType type, String socket, Map<ResourceLocation, GearType> types, Map<ResourceLocation, Material> materials) {
        GearType.Socket s = type.sockets().get(socket);
        return s == null ? List.of() : materials(type, socket, shaped(s) ? standard(s, types) : null, materials);
    }

    public static List<Material.Located> materials(GearType type, String socket, GearData data, Map<ResourceLocation, Material> materials) {
        return materials(type, socket, data.all(), materials);
    }

    // --- parts and builds -----------------------------------------------------------------------

    /** Every slot of {@code part} made of {@code material} (a fixed slot keeps its own metal). */
    private static Map<String, ResourceLocation> slots(GearPart part, ResourceLocation material) {
        Map<String, ResourceLocation> out = new LinkedHashMap<>();
        part.materials().forEach((name, slot) -> out.put(name, slot.fixed().isEmpty() ? material : ResourceLocation.parse(slot.fixed())));
        return out;
    }

    /**
     * The fill a socket gets from {@code material}: shaped in {@code shape} (flawless), or raw stock {@code count} of it (the first part that
     * takes the stock, a shaped part's stock in the form it comes in). Null when nothing in the data can fill the socket so.
     */
    public static GearBuild.Fill part(String socketName, GearType.Socket socket, Material.Located material, PartBenchShaping.Option shape, int count) {
        if (shape != null)
            return new GearBuild.Fill(shape.partId(), shape.variant().name(), slots(shape.part(), material.id()), material.form(), 1, Map.of(), 1f, 0);
        for (Map.Entry<ResourceLocation, GearPart> p : stockOf(socket))
            if (FormShape.fitsAny(p.getValue().stockFills().get().forms(), material.form())) {
                GearPart part = p.getValue();
                String variant = part.variants().isEmpty() ? "" : part.variants().get(0).name();
                // never less than one part's worth of stock, and whole parts' worth: what the table reads back as this part
                int need = part.stockFills().get().count();
                return new GearBuild.Fill(p.getKey(), variant, slots(part, material.id()), material.form(), need * Math.max(1, (count + need - 1) / need), Map.of(), 1f, 0);
            }
        return GearBuild.Fill.stock(material.id(), material.form(), count);
    }

    /** {@code material} as {@code socket} takes it with {@code shape}, if it can be drawn so. */
    public static Optional<Material.Located> located(GearType.Socket socket, PartBenchShaping.Option shape, ResourceLocation material,
                                                     Map<ResourceLocation, Material> materials) {
        return materials(socket, shape, materials).stream().filter(l -> l.id().equals(material)).findFirst();
    }

    /**
     * The material {@code socketName} of {@code type} is drawn in with {@code shape} when nobody has chosen: {@code current} if it is among the choices,
     * else the data's named default, else the commonest ordinary material ({@link MaterialChoice}). Never merely the first of the sorted list.
     */
    public static Optional<Material.Located> choose(GearType type, String socketName, GearType.Socket socket, PartBenchShaping.Option shape,
                                                    List<Material.Located> choices, ResourceLocation current) {
        GearPart part = shape != null ? shape.part() : stockPart(socket).orElse(null);
        return MaterialChoice.pick(GearData.known(), type, socketName, part, choices, current).map(MaterialChoice.Pick::material);
    }

    /** The standard shape of a socket (its first part's first variant), or null for raw stock. */
    public static PartBenchShaping.Option standard(GearType.Socket socket, Map<ResourceLocation, GearType> types) {
        return shapes(socket, types).stream().findFirst().orElse(null);
    }

    /** The material a type names for a socket in its {@code carry.defaults}, if it does. */
    private static ResourceLocation wanted(GearType type, String socket) {
        com.google.gson.JsonObject c = type.carried();
        if (!c.has("defaults") || !c.getAsJsonObject("defaults").has(socket))
            return null;
        return ResourceLocation.parse(c.getAsJsonObject("defaults").get(socket).getAsString());
    }

    /**
     * The type drawn as plainly as it can be: its required sockets with {@code counts}, every socket in its {@code defaults} material (else the
     * first that fits when {@code defaults} is off), the standard shape.
     */
    private static Optional<GearBuild> plain(ResourceLocation id, Map<ResourceLocation, GearType> types, Map<String, Integer> counts,
                                             boolean defaults, Map<ResourceLocation, Material> materials) {
        GearType type = types.get(id);
        Map<String, List<GearBuild.Fill>> sockets = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> r : counts.entrySet()) {
            GearType.Socket socket = type.sockets().get(r.getKey());
            if (socket == null)
                return Optional.empty();
            if (socket.wants().held())
                continue;
            PartBenchShaping.Option shape = shaped(socket) ? standard(socket, types) : null;
            if (shaped(socket) && shape == null)
                return Optional.empty();
            List<Material.Located> choices = materials(socket, shape, materials);
            ResourceLocation want = wanted(type, r.getKey());
            Optional<Material.Located> l = defaults ? choices.stream().filter(c -> c.id().equals(want)).findFirst() : choose(type, r.getKey(), socket, shape, choices, null);
            if (l.isEmpty())
                return Optional.empty();
            int n = shape == null ? r.getValue() : 1;
            sockets.put(r.getKey(), List.of(part(r.getKey(), socket, l.get(), shape, n)));
        }
        return Optional.of(new GearBuild(id, sockets));
    }

    /**
     * The build a type's own defaults make: what an item handed out with no design becomes, and what a converted vanilla item starts from.
     * Its required sockets, no extras.
     */
    public static Optional<GearBuild> starter(ResourceLocation id, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.any(id);
        if (type == null)
            return Optional.empty();
        // the starter fits the optional parts its type names a default for (a belt's buckle), as the old first pattern did
        com.google.gson.JsonObject carried = type.carried();
        Set<String> extras = carried.has("defaults") ? carried.getAsJsonObject("defaults").keySet() : Set.of();
        Optional<GearBuild> built = plain(id, data.all(), counts(type, extras), true, materials);
        // The plain hammer is the hand's: a small head, which is what the bench and a machine head take.
        if (id.equals(io.github.soundgoodizerfan.feedback.Feedback.id("hammer")) && !type.heads().isEmpty()) {
            String head = type.heads().get(0);
            built = built.map(b -> b.fill(head) == null ? b : b.with(head, List.of(b.fill(head)
                    .withAxis("head_size", ModularTuning.HAND_HEAD_SIZE).withAxis("edge_length", ModularTuning.HAND_HEAD_LENGTH))));
        }
        return built;
    }

    /**
     * The cheapest honest specimen of a type: its starter with every socket that can be made of {@code material} made of it, the rest in the
     * type's own default. A bootstrap recipe hands one out so a treatise-gated type can be taken apart (and so learned) before anything was drawn.
     */
    public static Optional<GearBuild> specimen(ResourceLocation id, ResourceLocation material, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.types().get(id);
        if (type == null)
            return Optional.empty();
        Map<String, List<GearBuild.Fill>> sockets = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> r : counts(type, Set.of()).entrySet()) {
            GearType.Socket socket = type.sockets().get(r.getKey());
            if (socket.wants().held())
                continue;
            PartBenchShaping.Option shape = shaped(socket) ? standard(socket, data.types()) : null;
            if (shaped(socket) && shape == null)
                return Optional.empty();
            List<Material.Located> choices = materials(type, r.getKey(), shape, materials);
            Optional<Material.Located> l = choose(type, r.getKey(), socket, shape, choices, material);
            if (l.isEmpty())
                return Optional.empty();
            sockets.put(r.getKey(), List.of(part(r.getKey(), socket, l.get(), shape, shape == null ? r.getValue() : 1)));
        }
        return Optional.of(new GearBuild(id, sockets));
    }

    // --- items ----------------------------------------------------------------------------------

    /**
     * The items {@code part} comes back as when {@code count} of it is kept: a shaped part is its kind's item carrying what it was made of;
     * raw stock, or a shaped part that is short (the shape went with the metal), is stock of its material and form.
     */
    public static List<ItemStack> items(GearBuild.Fill part, Map<ResourceLocation, Material> materials, int count) {
        List<ItemStack> out = new ArrayList<>();
        GearPart gp = GearData.known().parts().get(part.part());
        ResourceLocation main = gp == null ? part.material() : GearBake.main(part, GearData.known());
        Material material = main == null ? null : materials.get(main);
        boolean shaped = gp != null && !gp.item().isEmpty();
        if (count <= 0)
            return out;
        if (!part.held().isEmpty()) {
            out.add(part.held().copyWithCount(1));
        } else if (shaped && count == part.count()) {
            ResourceLocation item = gp.item().contains(":") ? ResourceLocation.parse(gp.item()) : io.github.soundgoodizerfan.feedback.Feedback.id(gp.item());
            BuiltInRegistries.ITEM.getOptional(item).ifPresent(i -> {
                ItemStack stack = new ItemStack(i);
                stack.set(FModular.FILL.get(), part);
                out.add(stack);
            });
        } else if (material != null) {
            material.item(main, part.form()).ifPresent(item -> {
                // a short shaped part is cells (ingots' worth of volume; a block of 9 cells is one item); raw stock is items
                int left = shaped ? Math.max(1, count * ModularTuning.CELL_MB / io.github.soundgoodizerfan.feedback.registry.FormItems.volume(part.form())) : count;
                while (left > 0) {
                    int n = Math.min(left, item.getDefaultMaxStackSize());
                    out.add(new ItemStack(item, n));
                    left -= n;
                }
            });
        }
        return out;
    }

    /** As {@link #items(GearBuild.Fill, Map, int)}; the socket is the part's place and does not change what it comes back as. */
    public static List<ItemStack> items(GearBuild.Fill part, GearType.Socket socket, Map<ResourceLocation, Material> materials, int count) {
        return items(part, materials, count);
    }

    /** The stacks a player would put on the table to make {@code design}: each part as it would be held. */
    public static List<ItemStack> stacks(GearBuild design, Map<ResourceLocation, Material> materials) {
        List<ItemStack> out = new ArrayList<>();
        for (GearBuild.Fill p : design.fills())
            out.addAll(items(p, materials, p.count()));
        return out;
    }

    /** As {@link #stacks(GearBuild, Map)}; the type is kept for callers that hold it. */
    public static List<ItemStack> stacks(GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        return stacks(design, materials);
    }

    /** {@code stacks} in the Engineering Table's nine grid slots, largest first, or empty if they do not fit. */
    public static Optional<List<ItemStack>> layout(List<ItemStack> stacks) {
        return layout(stacks, ModularAssembly.GRID_SLOTS);
    }

    /** {@code stacks} in the {@code n} slots of a table, largest first, or empty if they do not fit. */
    public static Optional<List<ItemStack>> layout(List<ItemStack> stacks, int n) {
        if (stacks.size() > n || stacks.stream().anyMatch(s -> s.getCount() > ModularAssembly.CAPACITY))
            return Optional.empty();
        ItemStack[] slots = new ItemStack[n];
        List<ItemStack> sorted = new ArrayList<>(stacks);
        sorted.sort(Comparator.comparingInt((ItemStack s) -> s.getCount()).reversed());
        for (int i = 0; i < sorted.size(); i++)
            slots[i] = sorted.get(i);
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : slots)
            out.add(s == null ? ItemStack.EMPTY : s);
        return Optional.of(out);
    }

    // --- makeable -------------------------------------------------------------------------------

    /**
     * What the Engineering Table makes from {@code design}'s parts, if it makes {@code design}'s type from them: the build is put on the table
     * and read back. No blueprint is given: a sheet gates nothing, and the parts of a drawing fit it as drawn. A build with more parts than the
     * grid holds is made as a player makes it: its laid parts on the grid, its optional sockets fitted onto the result.
     */
    public static Optional<ModularAssembly.Match> make(GearBuild design, Map<ResourceLocation, GearType> types, Map<ResourceLocation, Material> materials) {
        GearType type = types.get(design.type());
        if (type == null)
            return Optional.empty();
        // a drawing has no components, so an upgrade that needs one is baked as if a middling one were fitted
        ModularBake.drawing(true);
        try {
            if (layout(stacks(design, materials)).isPresent())
                return onGrid(design, types, materials);
            List<String> extras = optionals(type);
            GearBuild core = design;
            for (String e : extras)
                core = core.with(e, List.of());
            return onGrid(core, types, materials).filter(m -> {
                GearBuild read = ModularStacks.build(m.tool());
                GearBuild whole = read;
                for (String e : extras)
                    if (design.sockets().containsKey(e))
                        whole = whole.with(e, design.sockets().get(e));
                return ModularStacks.assemble(m.tool(), whole, materials);
            });
        } finally {
            ModularBake.drawing(false);
        }
    }

    private static Optional<ModularAssembly.Match> onGrid(GearBuild design, Map<ResourceLocation, GearType> types, Map<ResourceLocation, Material> materials) {
        return layout(stacks(design, materials))
                .flatMap(slots -> ModularAssembly.infer(slots, ItemStack.EMPTY, materials, types))
                .filter(m -> m.type().equals(design.type()));
    }

    public static Optional<ModularAssembly.Match> make(GearBuild design, GearData data, Map<ResourceLocation, Material> materials) {
        return make(design, data.all(), materials);
    }

    /** The item {@code design} makes at the Engineering Table, with the edge it was drawn with: what {@code /feedback give build} hands out. */
    public static Optional<ItemStack> build(GearBuild design, Map<ResourceLocation, GearType> types, Map<ResourceLocation, Material> materials) {
        return make(design, types, materials).flatMap(m -> {
            GearBuild made = ModularStacks.build(m.tool());
            GearType type = types.get(made.type());
            Edge edge = type.carried().has("edged") && type.carried().get("edged").getAsBoolean() ? design.edge() : Edge.STANDARD;
            // The edge and the beam colour it was drawn with, which the parts alone do not carry.
            GearBuild drawn = made.withEdge(edge).withColour(design.colour());
            return drawn.equals(made) || ModularStacks.assemble(m.tool(), drawn, materials)
                    ? Optional.of(m.tool()) : Optional.empty();
        });
    }

    public static Optional<ItemStack> build(GearBuild design, GearData data, Map<ResourceLocation, Material> materials) {
        return build(design, data.all(), materials);
    }

    public static Optional<ModularFigures> predict(GearBuild design, GearData data, Map<ResourceLocation, Material> materials) {
        return predict(design, data.all(), materials);
    }

    /** What {@code design} bakes to, as drawn and new: the figures of the item the table would make. The blueprint's prediction. */
    public static Optional<ModularFigures> predict(GearBuild design, Map<ResourceLocation, GearType> types, Map<ResourceLocation, Material> materials) {
        return build(design, types, materials).map(ModularStacks::figures);
    }

    /**
     * The figures {@code design} bakes to, worked out straight from the drawing: no item is made, so it costs a fifth to a tenth of
     * {@link #predict}. For ranking many candidates (the board's material sort); a build the behaviour cannot bake is empty. The
     * {@code ToolDesigns} game test holds it equal to {@link #predict} for every type's starter.
     */
    public static Optional<ModularFigures> figuresOf(GearBuild design, GearData data, Map<ResourceLocation, Material> materials) {
        GearType type = data.any(design.type());
        // a dish's figures are its meal's, which the assembled item settles (food state, serving): predict stays its path
        if (type == null || type.behaviour().equals(GearType.DISH))
            return Optional.empty();
        boolean was = ModularBake.drawing();
        ModularBake.drawing(true);
        try {
            Map<String, Float> stats = io.github.soundgoodizerfan.feedback.modular.schema.GearBehaviours.bake(design, data, materials, 0, design.edge(), true);
            return stats.isEmpty() ? Optional.empty() : Optional.of(new ModularFigures(stats, 0));
        } finally {
            ModularBake.drawing(was);
        }
    }

    // --- reading a design back onto the sheet ---------------------------------------------------

    /** Which optional sockets a design has on, and how many fills each socket holds. */
    public record Opened(Set<String> extras, Map<String, Integer> sizes) {}

    /** The extras and counts {@code design} has, or empty if its sockets are none of the type's. */
    public static Optional<Opened> open(GearBuild design, GearType type) {
        Map<String, Integer> sizes = new LinkedHashMap<>();
        Set<String> on = new LinkedHashSet<>();
        for (Map.Entry<String, List<GearBuild.Fill>> e : design.sockets().entrySet()) {
            GearType.Socket socket = type.sockets().get(e.getKey());
            if (socket == null)
                return Optional.empty();
            sizes.put(e.getKey(), shaped(socket) ? e.getValue().size() : e.getValue().stream().mapToInt(GearBuild.Fill::count).sum());
            if (socket.optional() || socket.min() <= 0)
                on.add(e.getKey());
        }
        return Optional.of(new Opened(on, sizes));
    }

    // --- the check ------------------------------------------------------------------------------

    /**
     * Problems between what can be drawn and what the table makes: the starter build of every type, and a plain drawing of its required sockets
     * in the first material that fits each, must be read back by the Engineering Table as that same type. A fault here is a type whose data the table
     * and the blueprint would disagree about.
     */
    public static List<String> consistency(Map<ResourceLocation, GearType> types, Map<ResourceLocation, Material> materials) {
        CACHE.set(new Cache());
        try {
            List<String> out = new ArrayList<>();
            GearData data = GearData.known();
            for (ResourceLocation id : types.keySet().stream().sorted().toList()) {
                GearType type = types.get(id);
                // A type whose defaults do not cover its required sockets just has no starter (it is not handed out bare).
                starter(id, data, materials).filter(d -> make(d, types, materials).isEmpty()).ifPresent(d ->
                        out.add(id + "'s starter build is not read back as " + id + " by the Engineering Table: " + d.sockets().keySet()));
                // shortcut: only the required sockets and the extras the type names a default for (a belt's buckle, which a plain band needs) are drawn;
                // the old audit also tried every combination of optional ones.
                Set<String> extras = type.carried().has("defaults") ? type.carried().getAsJsonObject("defaults").keySet() : Set.of();
                Map<String, Integer> drawnCounts = counts(type, extras);
                Optional<GearBuild> d = plain(id, types, drawnCounts, false, materials);
                if (d.isEmpty())
                    out.add(id + " " + drawnCounts + " cannot be drawn: some socket has no material or no shape");
                else if (make(d.get(), types, materials).isEmpty())
                    out.add(id + " " + drawnCounts + " is drawn but the Engineering Table does not read it back as " + id);
            }
            return out;
        } finally {
            CACHE.remove();
        }
    }

    // --- the material audit ---------------------------------------------------------------------

    /**
     * Does the material a part is made of change anything? For every type, in its starter build, every material each socket takes is put in that
     * socket and the bake is compared: one line per place with the tried count, the distinct outcomes and which figures moved. A place with one
     * outcome is a material that is drawn but never read. Dev only: it bakes a build hundreds of times per place.
     */
    public static List<String> materialAudit(Map<ResourceLocation, GearType> types, Map<ResourceLocation, Material> materials) {
        CACHE.set(new Cache());
        try {
            List<String> out = new ArrayList<>();
            GearData data = GearData.known();
            for (ResourceLocation id : types.keySet().stream().sorted().toList()) {
                GearType type = types.get(id);
                Optional<GearBuild> base = starter(id, data, materials);
                if (base.isEmpty())
                    continue;
                for (String socketName : base.get().sockets().keySet()) {
                    GearType.Socket socket = type.sockets().get(socketName);
                    GearBuild.Fill was = base.get().fill(socketName);
                    GearPart gp = data.parts().get(was.part());
                    PartBenchShaping.Option shape = shaped(socket) ? standard(socket, types) : null;
                    Set<String> outcomes = new LinkedHashSet<>(), moved = new LinkedHashSet<>();
                    float[] first = null;
                    int tried = 0;
                    for (Material.Located l : sample(materials(type, socketName, shape, materials))) {
                        GearBuild.Fill now = gp == null ? was : was.withMaterials(slots(gp, l.id()));
                        Optional<ModularFigures> f = safeBake(base.get().with(socketName, List.of(now)), materials);
                        tried++;
                        if (f.isEmpty())
                            continue;
                        outcomes.add(new java.util.TreeMap<>(f.get().stats()).toString());
                        float[] v = new float[ModularFigures.Fig.values().length];
                        for (ModularFigures.Fig g : ModularFigures.Fig.values())
                            v[g.ordinal()] = f.get().get(g);
                        if (first == null)
                            first = v;
                        else
                            for (ModularFigures.Fig g : ModularFigures.Fig.values())
                                if (v[g.ordinal()] != first[g.ordinal()])
                                    moved.add(g.name());
                    }
                    if (outcomes.isEmpty() || tried < 2)
                        continue;
                    out.add(String.format("%s %s: %d tried, %d outcomes%s", id.getPath(), socketName, tried, outcomes.size(),
                            outcomes.size() == 1 ? " DEAD" : " moves " + moved));
                }
            }
            return out;
        } finally {
            CACHE.remove();
        }
    }

    public static List<String> materialAudit(GearData data, Map<ResourceLocation, Material> materials) {
        return materialAudit(data.types(), materials);
    }

    /** At most 60 materials, evenly spread through the sorted list. */
    private static List<Material.Located> sample(List<Material.Located> all) {
        List<Material.Located> sorted = all.stream().sorted(Comparator.comparing(l -> l.id().toString())).toList();
        if (sorted.size() <= 60)
            return sorted;
        List<Material.Located> out = new ArrayList<>();
        for (int i = 0; i < 60; i++)
            out.add(sorted.get(i * sorted.size() / 60));
        return out;
    }

    /** A bake that throws for a material it cannot read (a fault of its own) counts as no bake. */
    private static Optional<ModularFigures> safeBake(GearBuild d, Map<ResourceLocation, Material> materials) {
        try {
            Map<String, Float> stats = io.github.soundgoodizerfan.feedback.modular.schema.GearBehaviours.bake(d, GearData.known(), materials, 0, d.edge(), true);
            return stats.isEmpty() ? Optional.empty() : Optional.of(new ModularFigures(stats, 0));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}

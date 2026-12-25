// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.bench;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.modular.blueprint.BlueprintCredit;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ModularBlueprints;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.item.ModularStacks;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.prep.DishBake;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.treatise.Treatises;
import io.github.soundgoodizerfan.feedback.modular.type.ModularFit;
import io.github.soundgoodizerfan.feedback.modular.type.ModularNest;
import io.github.soundgoodizerfan.feedback.process.FoodCut;
import io.github.soundgoodizerfan.feedback.process.FormShape;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialNeeds;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Putting a tool together at the Engineering Table (and in the plain crafting table, which runs the same inference). The player never
 * says what is being made: <b>the parts imply the type</b>. The part benches no longer assemble; the Prep Table still puts a dish
 * together from its own {@link #DISH_SLOTS}.
 *
 * <h2>The inference</h2>
 * For each type, every non-empty slot is assigned a socket that takes its stack
 * (a part that answers the socket's word, a stock fill in a form the part takes, or a held item of the socket's nest form) such that every
 * required socket is filled and none holds more than its count. A small
 * backtracking search over at most nine slots and nine roles. Which slot a stack sits in never
 * matters: when several assignments work (the twin's two heads), the one whose parts sort lowest
 * wins, so the same parts always make the same tool.
 *
 * <h2>One set of parts, one tool</h2>
 * {@link #audit} is run when the types load: two types that accept the same part set would make
 * the answer depend on data order, so the load logs an error naming both. The patterns' letters
 * are never consulted; what is unambiguous is the roles and counts.
 *
 * <p>Tinkers' tool station is the same shape (parts in, a tool out, the type read off what is in);
 * its slot count is fixed by the type, which is the part not taken: the type here follows the parts. Complex types ({@code blueprint: true})
 * assemble only at the Engineering Table; {@link #audit} checks their laid roles fit its {@link #GRID_SLOTS}.
 */
public final class ModularAssembly {

    private ModularAssembly() {
    }

    /** The Prep Table's slots for a dish's foods. All alike: any role may sit in any. */
    public static final int DISH_SLOTS = 6;
    /** Slots the Engineering Table's crafting grid feeds {@link #infer}: the 3x3, the most any type's laid sockets may need. {@code infer} takes any count up to this. */
    public static final int GRID_SLOTS = 9;
    /** Largest stack any slot holds. An arbitrary ceiling, not a physical limit (a shaped part is one item whatever the slot). */
    public static final int CAPACITY = 8;
    /** Which table makes a type: dishes at the Prep Table, everything else (guns included) at the Engineering Table, its parts at the part benches. */
    public enum Kind { TOOL, DISH }

    /** The table {@code stack} is made at: the Prep Table for a dish, else the Engineering Table. */
    public static Kind kindOf(ItemStack stack) {
        return DishBake.buildOf(stack) != null ? Kind.DISH : Kind.TOOL;
    }

    /** The types {@code kind}'s table makes: the dishes at the Prep Table, every other type at the Engineering Table. */
    public static Map<ResourceLocation, GearType> ofKind(GearData data, Kind kind) {
        return kind == Kind.DISH ? data.dishes() : data.types();
    }

    /**
     * What the slots make.
     *
     * @param type   the type id, which is also the item.
     * @param role   for each slot, the socket it filled, or null for an empty one.
     * @param tool   the baked item.
     * @param spent  for each slot, how many items of its stack the build takes: all of a raw stock stack, as many parts as the socket wants.
     */
    public record Match(ResourceLocation type, String[] role, ItemStack tool, int[] spent) {}

    public static Optional<Match> infer(List<ItemStack> slots, ItemStack plan, Map<ResourceLocation, Material> materials, GearData data) {
        return infer(slots, plan, materials, data.types());
    }

    /**
     * The tool {@code slots} make, if they make one. Any number of slots up to the 3x3's nine: stacks of the same raw stock (one
     * material, one form) merge into the socket's count, so slot position and splitting never matter. {@code plan} is the blueprint
     * slot (empty for none): a blueprint is never required, it is the yardstick the fit is judged against
     * ({@link ModularFit#judge}) and gives credit. Every type is allowed and no start-condition bonus is given; see the overload below.
     */
    public static Optional<Match> infer(List<ItemStack> slots, ItemStack plan, Map<ResourceLocation, Material> materials,
                                        Map<ResourceLocation, GearType> types) {
        return infer(slots, plan, materials, types, t -> true, null);
    }

    public static Optional<Match> infer(List<ItemStack> slots, ItemStack plan, Map<ResourceLocation, Material> materials, GearData data,
                                        java.util.function.Predicate<GearType> may, ModularFit.Start start) {
        return infer(slots, plan, materials, data.types(), may, start);
    }

    /**
     * As above, for a bench that gates and rewards the build.
     *
     * @param may   which types the maker may assemble: the school gate ({@link Treatises#assembles} over the masks the bench finds);
     *              a type it refuses is skipped as if it did not exist.
     * @param start what the maker brought beyond the parts (fastener levels, minigame score), or null for none and for a prediction:
     *              the item then carries its fit but starts with a full bar. The fit is written onto the tool ({@code FModular.FIT}).
     */
    public static Optional<Match> infer(List<ItemStack> slots, ItemStack plan, Map<ResourceLocation, Material> materials,
                                        Map<ResourceLocation, GearType> types, java.util.function.Predicate<GearType> may,
                                        ModularFit.Start start) {
        // Stacks of one stock merge first; if nothing is made, each slot is its own part (two sockets in the same material and form, like a boot's studs and spurs).
        Optional<Match> made = infer(slots, plan, materials, types, may, start, true, false, null);
        if (made.isEmpty())
            made = infer(slots, plan, materials, types, may, start, false, false, null);
        // Last, a stack of shaped parts or components lends a socket the number it wants and keeps the rest.
        return made.isPresent() ? made : infer(slots, plan, materials, types, may, start, false, true, null);
    }

    /**
     * The dish the plate makes when each piece lies on a zone of the container: {@code slots} is the container first, then one slot per zone
     * (empty ones included, so a slot's index is its zone's), and {@code zoneRoles.get(i)} is the roles (sockets) the zone of slot {@code i}
     * takes, null for the container. A piece is only ever given a role its zone takes, and the food fill that results carries its zone
     * ({@link io.github.soundgoodizerfan.feedback.modular.prep.DishZones#ZONE}). Stacks never merge: each zone is its own piece.
     */
    public static Optional<Match> inferOnZones(List<ItemStack> slots, Map<ResourceLocation, Material> materials, Map<ResourceLocation, GearType> types,
                                               List<List<String>> zoneRoles) {
        Optional<Match> made = infer(slots, ItemStack.EMPTY, materials, types, t -> true, null, false, false, zoneRoles);
        return made.isPresent() ? made : infer(slots, ItemStack.EMPTY, materials, types, t -> true, null, false, true, zoneRoles);
    }

    private static Optional<Match> infer(List<ItemStack> slots, ItemStack plan, Map<ResourceLocation, Material> materials,
                                         Map<ResourceLocation, GearType> types, java.util.function.Predicate<GearType> may,
                                         ModularFit.Start start, boolean merge, boolean spare, List<List<String>> zoneRoles) {
        // Merge raw stock of one material and form into one entry, remembering which slots fed it.
        List<ItemStack> merged = new ArrayList<>();
        List<List<Integer>> origin = new ArrayList<>();
        List<Material.Located> what = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            ItemStack s = slots.get(i);
            if (s.isEmpty())
                continue;
            Optional<Material.Located> l = located(materials, s, types);
            if (l.isEmpty())
                return Optional.empty();
            int into = merge && mergeable(s, l.get()) ? indexOfStock(merged, what, l.get()) : -1;
            if (into >= 0) {
                merged.set(into, merged.get(into).copyWithCount(merged.get(into).getCount() + s.getCount()));
                origin.get(into).add(i);
            } else {
                merged.add(s);
                what.add(l.get());
                origin.add(new ArrayList<>(List.of(i)));
            }
        }
        if (merged.isEmpty())
            return Optional.empty();
        // A canonical order, so the slot a stack sits in never decides what it is.
        List<Integer> used = new ArrayList<>();
        for (int i = 0; i < merged.size(); i++)
            used.add(i);
        used.sort(java.util.Comparator.comparing((Integer i) -> sortKey(merged.get(i))));
        GearData data = GearData.known();
        // On the plate a food with one role claims it first, so one that could be a main or a side goes where it is still wanted.
        if (zoneRoles != null)
            used.sort(java.util.Comparator.comparingInt((Integer i) -> {
                List<String> roles = zoneRoles.get(origin.get(i).get(0));
                return roles == null ? 0 : (int) types.values().stream().flatMap(t -> roles.stream().map(t.sockets()::get))
                        .filter(s -> s != null && fillFor(s, data, merged.get(i), what.get(i), true, false, new int[1]) != null).count();
            }));
        List<GearBuild> sheets = ModularBlueprints.designs(plan);
        // By id, so the same parts always make the same type when two types take them (a flintlock's parts also make a gun).
        for (Map.Entry<ResourceLocation, GearType> e : types.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            GearType type = e.getValue();
            if (!may.test(type))
                continue;
            Best best = null;
            // A fine sheet of a type a cell hosts in the blueprint slot: a quarter of the stock (see FineHosts.fineCounts) builds the same design
            // as a fine build, placed only in finespace. Tried first; full counts still build the normal item.
            boolean fine = sheets.stream().anyMatch(d -> d.fine() && d.type().equals(e.getKey())) && io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.hostableType(e.getKey());
            int[] slotOf = new int[used.size()];
            for (int i = 0; i < used.size(); i++)
                slotOf[i] = origin.get(used.get(i)).get(0);
            if (fine)
                best = place(e.getKey(), type, data, merged, used, what, spare, true, zoneRoles, slotOf);
            if (best == null)
                best = place(e.getKey(), type, data, merged, used, what, spare, false, zoneRoles, slotOf);
            if (best == null)
                continue;
            GearBuild design = best.design;
            // A drawing the parts are made to hands its colour (a pulse gun's beam) to what is built from them.
            for (GearBuild drawn : sheets)
                if (drawn.type().equals(e.getKey()) && ModularFit.drawnTo(drawn, design, type, materials)) {
                    design = design.withColour(drawn.colour());
                    break;
                }
            final GearBuild built = design;
            ModularFit.Result judged = ModularFit.judge(sheets.stream().filter(d -> d.type().equals(e.getKey())).toList(), design, type, materials);
            ModularFit.Fit fit = ModularFit.fit(judged, start == null ? ModularFit.Start.NONE : start);
            // A coat rolled onto the wearing plate (roll cladding) rides onto the tool, where the bake reads it.
            io.github.soundgoodizerfan.feedback.process.Plating coat = null;
            // A barrel that was hurt by overpressure brings that damage into the gun it is built into.
            ItemStack hurt = ItemStack.EMPTY;
            // The primary part brings the rarity, affixes, sockets and gems it was taken apart with (Apotheosis; nothing without it).
            ItemStack primaryPart = ItemStack.EMPTY;
            boolean gun = io.github.soundgoodizerfan.feedback.weapon.GunKind.POWDER.is(type);
            for (int i = 0; i < used.size(); i++) {
                String socket = best.sockets[i];
                ItemStack stack = merged.get(used.get(i));
                if (socket.equals(type.wearing())) {
                    coat = stack.get(FDataComponents.PLATING.get());
                    if (gun && io.github.soundgoodizerfan.feedback.weapon.GunHazard.damage(stack) > 0f)
                        hurt = stack;
                }
                if (socket.equals(type.primary()))
                    primaryPart = stack;
            }
            final io.github.soundgoodizerfan.feedback.process.Plating carried = coat;
            final ItemStack barrel = hurt, primaryCarried = primaryPart;
            Optional<ItemStack> tool = ModularStacks.blank(e.getKey()).filter(stack -> {
                if (carried != null)
                    stack.set(FDataComponents.PLATING.get(), carried);
                if (!barrel.isEmpty())
                    io.github.soundgoodizerfan.feedback.weapon.GunHazard.takeFrom(stack, barrel);
                if (!primaryCarried.isEmpty())
                    io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicCarry.takeFrom(stack, primaryCarried);
                stack.set(FModular.FIT.get(), fit);
                return ModularStacks.assemble(stack, built, materials);
            });
            if (tool.isEmpty())
                continue;
            credit(tool.get(), plan, e.getKey(), design, type, materials);
            if (start != null) {
                ModularFit.start(tool.get(), fit);
                ModularFit.machineStart(tool.get(), type, start);
                ModularStacks.assemble(tool.get(), built, materials);
            }
            String[] role = new String[slots.size()];
            int[] spent = new int[slots.size()];
            for (int i = 0; i < used.size(); i++)
                for (int slot : origin.get(used.get(i))) {
                    role[slot] = best.sockets[i];
                    spent[slot] = spare && countsAsItems(slots.get(slot)) ? best.spent[i] : slots.get(slot).getCount();
                }
            return Optional.of(new Match(e.getKey(), role, tool.get(), spent));
        }
        return Optional.empty();
    }

    /** A stable key for ordering stacks: the item, the count, and what the part is. */
    private static String sortKey(ItemStack s) {
        GearBuild.Fill f = s.get(FModular.FILL.get());
        return BuiltInRegistries.ITEM.getKey(s.getItem()) + "|" + s.getCount() + "|" + (f == null ? "" : f.part() + f.variant() + f.materials());
    }

    /** Whether {@code stack} is plain stock that may merge with another of its material and form: no shaped part, held item or food state. */
    private static boolean mergeable(ItemStack stack, Material.Located what) {
        return !stack.has(FModular.FILL.get()) && !ModularNest.holdable(stack) && what.material().get(MaterialFacets.FOOD).isEmpty()
                && !what.material().traits().contains(Material.Trait.BROTH) && !stack.has(FDataComponents.PLATING.get());
    }

    private static int indexOfStock(List<ItemStack> merged, List<Material.Located> what, Material.Located l) {
        for (int i = 0; i < merged.size(); i++)
            if (what.get(i).id().equals(l.id()) && what.get(i).form().equals(l.form()) && mergeable(merged.get(i), what.get(i)))
                return i;
        return -1;
    }

    /**
     * Judges {@code made} against the sheet {@code drawn}: the parts' materials against the drawn materials' floors and bands
     * (yield strength, hardness, conductivity, insulation band, density), their axes against the drawn targets. See {@link ModularFit#against}.
     */
    public static ModularFit.Result drawnTo(GearBuild drawn, GearBuild made, GearType type, Map<ResourceLocation, Material> materials) {
        return ModularFit.against(drawn, made, type, materials);
    }

    /**
     * Writes the credit of the first sheet in {@code plan} that {@code design} is drawn to (parts in spec) onto {@code item}, whoever made it.
     * A sheet of another type, or one the parts depart from, gives nothing. A blueprint is optional: it gates no type, it only gives credit.
     */
    private static void credit(ItemStack item, ItemStack plan, ResourceLocation type, GearBuild design, GearType mt,
                               Map<ResourceLocation, Material> materials) {
        for (ItemStack sheet : ModularBlueprints.sheets(plan)) {
            GearBuild drawn = ModularStacks.build(sheet);
            BlueprintCredit credit = BlueprintCredit.of(sheet);
            if (credit != null && drawn.type().equals(type) && ModularFit.drawnTo(drawn, design, mt, materials)) {
                item.set(FModular.CREDIT.get(), credit.onItem(drawn));
                // The built thing takes the blueprint's name, whatever its type.
                if (!credit.title().isEmpty())
                    item.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, titled(credit.title()));
                return;
            }
        }
    }

    /** Drops the credit {@code stack} carries if {@code design} no longer shows the parts it was drawn with. */
    public static void keepCredit(ItemStack stack, GearBuild design, GearType type, Map<ResourceLocation, Material> materials) {
        BlueprintCredit credit = BlueprintCredit.of(stack);
        if (credit != null && credit.drawn().filter(d -> ModularFit.drawnTo(d, design, type, materials)).isEmpty()) {
            stack.remove(FModular.CREDIT.get());
            if (!credit.title().isEmpty() && titled(credit.title()).equals(stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME)))
                stack.remove(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        }
    }

    /** A blueprint's title as an item name: plain, not the italic a renamed item gets. */
    private static net.minecraft.network.chat.Component titled(String title) {
        return net.minecraft.network.chat.Component.literal(title).withStyle(s -> s.withItalic(false));
    }

    // --- the assignment ---------------------------------------------------------------------------

    /** The assignment found: the build, the socket each used stack went to, and how many items of it the build takes. */
    private static final class Best {
        GearBuild design;
        String[] sockets;
        int[] spent;
    }

    /** The first assignment of the used stacks (in order) to {@code type}'s sockets that fills every required socket, or null. */
    private static Best place(ResourceLocation id, GearType type, GearData data, List<ItemStack> merged, List<Integer> used,
                              List<Material.Located> what, boolean spare, boolean fine, List<List<String>> zoneRoles, int[] slotOf) {
        Best best = new Best();
        best.sockets = new String[used.size()];
        best.spent = new int[used.size()];
        GearBuild.Fill[] fills = new GearBuild.Fill[used.size()];
        List<String> names = new ArrayList<>(type.sockets().keySet());
        if (!assign(type, data, merged, used, what, 0, names, new HashMap<>(), best.sockets, best.spent, fills, spare, fine, zoneRoles, slotOf))
            return null;
        // A piece on the plate remembers its zone: what touches what is read from it when the dish is made.
        if (zoneRoles != null)
            for (int i = 0; i < fills.length; i++)
                if (slotOf[i] >= 1 && zoneRoles.get(slotOf[i]) != null)
                    fills[i] = fills[i].withState(io.github.soundgoodizerfan.feedback.modular.prep.DishZones.ZONE, slotOf[i] - 1);
        Map<String, List<GearBuild.Fill>> sockets = new LinkedHashMap<>();
        for (String name : names)
            for (int i = 0; i < used.size(); i++)
                if (name.equals(best.sockets[i]))
                    sockets.computeIfAbsent(name, k -> new ArrayList<>()).add(fills[i]);
        GearBuild design = new GearBuild(id, sockets);
        best.design = fine ? design.withFine(true) : design;
        return best;
    }

    /** What a fill adds to its socket's size: a shaped part, the cells it covers; plain stock, its count. The part count itself stays the number of parts. */
    public static int units(GearBuild.Fill fill, GearData data) {
        GearPart part = data.parts().get(fill.part());
        if (part == null || part.item().isEmpty())
            return Math.max(1, fill.count());
        float cells = part.variants().stream().filter(v -> v.name().equals(fill.variant())).findFirst().map(GearPart.Variant::cells).filter(c -> c > 0f).orElse(part.cells());
        return Math.max(1, Math.round(cells)) * Math.max(1, fill.count());
    }

    private static boolean assign(GearType type, GearData data, List<ItemStack> merged, List<Integer> used, List<Material.Located> what, int i,
                                  List<String> names, Map<String, Integer> filled, String[] chosen, int[] spent, GearBuild.Fill[] fills,
                                  boolean spare, boolean fine, List<List<String>> zoneRoles, int[] slotOf) {
        if (i == used.size())
            return complete(type, data, filled, chosen, fills);
        ItemStack stack = merged.get(used.get(i));
        Material.Located l = what.get(used.get(i));
        List<String> zoned = zoneRoles == null || slotOf[i] >= zoneRoles.size() ? null : zoneRoles.get(slotOf[i]);
        // On the plate an empty role is filled before a second food joins a filled one.
        List<String> order = zoned == null ? names : names.stream().sorted(java.util.Comparator.comparing((String n) -> filled.getOrDefault(n, 0) > 0)).toList();
        for (String name : order) {
            if (zoned != null && !zoned.contains(name))
                continue;
            GearType.Socket socket = type.sockets().get(name);
            if (filled.getOrDefault(name, 0) >= socket.max())
                continue;
            int[] cost = new int[1];
            GearBuild.Fill fill = fillFor(socket, data, stack, l, spare, fine, cost);
            if (fill == null)
                continue;
            // A socket's size is in cells: a shaped part fills its cells (a bow's limbs are three cells, one part, count 1), stock fills its count.
            int added = units(fill, data);
            filled.merge(name, added, Integer::sum);
            chosen[i] = name;
            fills[i] = fill;
            spent[i] = cost[0];
            if (assign(type, data, merged, used, what, i + 1, names, filled, chosen, spent, fills, spare, fine, zoneRoles, slotOf))
                return true;
            filled.merge(name, -added, Integer::sum);
            chosen[i] = null;
        }
        return false;
    }

    /**
     * Whether every required socket has its fills and no socket is part-filled, a socket on another has that one, and a socket that exists
     * only {@link GearType.Socket#when} its parent answers a word is empty unless it does. A drawing holds no finished items, so a held
     * socket is never required of one; the item is fitted when it is made.
     */
    private static boolean complete(GearType type, GearData data, Map<String, Integer> filled, String[] chosen, GearBuild.Fill[] fills) {
        java.util.function.Function<String, GearBuild.Fill> fillOf = socket -> {
            for (int k = 0; k < chosen.length; k++)
                if (socket.equals(chosen[k]))
                    return fills[k];
            return null;
        };
        for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet()) {
            int n = filled.getOrDefault(e.getKey(), 0);
            GearType.Socket s = e.getValue();
            if (!type.exists(e.getKey(), fillOf, data.parts())) {
                if (n > 0)
                    return false;
                continue;
            }
            boolean required = !s.optional() && s.min() > 0 && !(s.wants().held() && io.github.soundgoodizerfan.feedback.modular.bake.ModularBake.drawing());
            if (required && n == 0) {
                GearType.StandIn instead = type.standIn(e.getKey());
                if (instead == null || instead.missing(filled) > 0)
                    return false;
            } else if (n > 0 && n < s.min())
                return false;
            if (n > 0 && !s.on().isEmpty() && filled.getOrDefault(s.on(), 0) == 0)
                return false;
        }
        return true;
    }

    /**
     * What {@code stack} is as a fill of {@code socket}, or null when it is not what the socket wants: a shaped part answers the socket's word
     * (in a variant the socket allows), raw stock fills a part that takes its form in the number it takes, a held item is of the socket's nest form.
     * {@code cost[0]} is how many items of the stack it takes.
     */
    public static GearBuild.Fill fillFor(GearType.Socket socket, GearData data, ItemStack stack, Material.Located what, boolean spare, boolean fine, int[] cost) {
        String nest = ModularNest.form(stack);
        if (socket.wants().held()) {
            String want = socket.wants().item();
            boolean takes = !nest.isEmpty() && (want.startsWith("#")
                    ? stack.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.parse(want.substring(1)))) : want.equals(nest));
            if (!takes)
                return null;
            cost[0] = 1;
            return new GearBuild.Fill(io.github.soundgoodizerfan.feedback.Feedback.id(nest), "", Map.of("body", what.id()), nest, 1, Map.of(), 1f, 0)
                    .withHeld(stack.copyWithCount(1));
        }
        if (!nest.isEmpty())
            return null;
        GearBuild.Fill stamped = stack.get(FModular.FILL.get());
        boolean part = stamped != null && stack.getItem() instanceof ModularPartItem;
        if (part) {
            GearPart gp = data.parts().get(stamped.part());
            if (gp == null || !socket.wants().answeredBy(gp) || (!socket.variants().isEmpty() && !socket.variants().contains(stamped.variant())))
                return null;
            cost[0] = 1;
            if (!spare && stack.getCount() != 1)
                return null;
            return stamped;
        }
        for (Map.Entry<ResourceLocation, GearPart> p : data.parts().entrySet()) {
            GearPart gp = p.getValue();
            if (gp.stockFills().isEmpty() || !socket.wants().answeredBy(gp) || !FormShape.fitsAny(gp.stockFills().get().forms(), what.form()))
                continue;
            GearPart.Material main = gp.materials().values().iterator().next();
            if (!FormShape.fitsAny(main.takes(), what.form()) && !main.takes().isEmpty() || !MaterialNeeds.hasAll(what.material(), main.needs())
                    || !main.anyNeeds().isEmpty() && main.anyNeeds().stream().noneMatch(n -> MaterialNeeds.hasAll(what.material(), List.of(n))))
                continue;
            int need = gp.stockFills().get().count();
            if (fine)
                need = io.github.soundgoodizerfan.feedback.vehicle.micro.FineHosts.fineCounts(Map.of("x", need)).get("x");
            // A stack of whole parts' worth (three string for a bow's three) is one fill of all of it, up to what the socket holds; spare lends one part's worth.
            int whole = spare ? need : stack.getCount();
            if (stack.getCount() < need || whole % need != 0 || whole > Math.max(need, socket.max()))
                continue;
            need = whole;
            String variant = gp.variants().isEmpty() ? "" : gp.variants().get(0).name();
            if (stamped != null && !stamped.variant().isEmpty())
                variant = stamped.variant();
            // a hand-laid food (a dough rolled, a crust latticed) is its shape's variant
            String laid = stack.getOrDefault(FDataComponents.FOOD_SHAPE.get(), "");
            if (!laid.isEmpty() && gp.variant(laid).isPresent())
                variant = laid;
            if (!socket.variants().isEmpty() && !socket.variants().contains(variant))
                continue;
            Map<String, ResourceLocation> slots = new LinkedHashMap<>();
            gp.materials().forEach((n, m) -> slots.put(n, m.fixed().isEmpty() ? what.id() : ResourceLocation.parse(m.fixed())));
            cost[0] = need;
            GearBuild.Fill fill = new GearBuild.Fill(p.getKey(), variant, slots, what.form(), fine ? gp.stockFills().get().count() : need, Map.of(), 1f,
                    stamped == null ? 0 : stamped.flaw());
            Map<String, Float> food = dishState(stack, what);
            if (!food.isEmpty())
                fill = fill.withState(food);
            return stamped == null ? fill : fill.withAttuned(stamped.attuned());
        }
        return null;
    }

    /** Whether each item of {@code stack} is a whole piece (a shaped part or a component), so a socket takes some of the stack, not a size of it. */
    private static boolean countsAsItems(ItemStack stack) {
        return stack.getItem() instanceof ModularPartItem || ModularNest.holdable(stack);
    }

    /**
     * The state a food brings into a dish, as the Prep Table left it; empty for anything that is no food. A pot serving is food already
     * baked: its figures come off the stack, not a material block.
     */
    private static Map<String, Float> dishState(ItemStack stack, Material.Located what) {
        if (what.material().traits().contains(Material.Trait.BROTH))
            return DishBake.servingState(stack);
        return what.material().get(MaterialFacets.FOOD).isPresent() ? foodStateMap(stack, what) : Map.of();
    }

    /** What {@code stack} is made of, for a build of one of {@code types}. A food slice is its whole food to a dish and nothing to any other build, so a slice is never gear stock. */
    private static Optional<Material.Located> located(Map<ResourceLocation, Material> materials, ItemStack stack, Map<ResourceLocation, GearType> types) {
        boolean dishes = FoodCut.of(stack) != null && types.values().stream().allMatch(t -> t.behaviour().equals(GearType.DISH));
        return Material.find(materials, dishes ? FoodCut.whole(stack) : stack);
    }

    /** A food's state plus what the Prep Table did to it: its cut level, its share of the whole and evenness grade. */
    private static java.util.Map<String, Float> foodStateMap(ItemStack stack, Material.Located what) {
        java.util.Map<String, Float> state = DishBake.stateOf(foodState(stack, what));
        FoodCut cut = FoodCut.of(stack);
        if (cut != null) {
            state.put(DishBake.SHARE, FoodCut.share(stack));
            state.put("cut", (float) cut.level());
            state.put("evenness", (float) cut.grade());
        }
        io.github.soundgoodizerfan.feedback.process.FoodKnead knead = stack.get(FDataComponents.FOOD_KNEAD.get());
        if (knead != null)
            state.put(DishBake.KNEAD, (float) knead.grade());
        return state;
    }

    /** A food stack's state as it is stored (infer has no level to settle it by), else its material's own: the dish bakes from it. */
    private static io.github.soundgoodizerfan.feedback.process.FoodState foodState(ItemStack stack, Material.Located what) {
        io.github.soundgoodizerfan.feedback.process.FoodState stored = stack.get(FDataComponents.FOOD_STATE.get());
        return stored != null ? stored : DishBake.fresh(what.material().get(MaterialFacets.FOOD).get(), what.form());
    }

    // --- what the slots could still become ------------------------------------------------------

    /**
     * The dish types the non-empty slots could be on the way to (the Prep Table's fan reads this): every stack takes a distinct socket of the
     * type, whatever the counts, and none takes the finish, which is poured on after. The screen names the sockets of these so the player can
     * see what is missing.
     */
    public static List<ResourceLocation> candidates(List<ItemStack> slots, Map<ResourceLocation, Material> materials, GearData data,
                                                    Map<ResourceLocation, GearType> types) {
        List<ItemStack> stacks = new ArrayList<>();
        List<Material.Located> what = new ArrayList<>();
        for (ItemStack s : slots)
            if (!s.isEmpty()) {
                Optional<Material.Located> l = located(materials, s, types);
                if (l.isEmpty())
                    return List.of();
                stacks.add(s);
                what.add(l.get());
            }
        if (stacks.isEmpty())
            return List.of();
        List<ResourceLocation> out = new ArrayList<>();
        types.forEach((id, type) -> {
            String finish = DishBake.finish(type);
            List<String> open = new ArrayList<>();
            type.sockets().forEach((name, socket) -> {
                if (!name.equals(finish))
                    for (int i = 0; i < socket.max(); i++)
                        open.add(name);
            });
            if (reaches(type, open, data, stacks, what, null, 0))
                out.add(id);
        });
        return out;
    }

    /**
     * The sockets (by name) of the dish types that {@code dragged} could fill while the foods already in {@code slots} stay on their own sockets:
     * the roles a dragged piece can go to. Built on the same search as {@link #candidates}: a type counts for a socket when a distinct socket
     * can still be found for every other stack once the dragged piece has taken that one. Empty when the piece is not a food of the table or
     * fits no type. The finish socket is never offered (it is poured on after). {@code zoneRoles.get(i)} is the roles the zone under slot
     * {@code i} takes, as in {@link #inferOnZones} (null for any; the whole list null with no zones): a plated food only ever counts as one of those.
     */
    public static java.util.Set<String> rolesFor(List<ItemStack> slots, ItemStack dragged, Map<ResourceLocation, Material> materials, GearData data,
                                                 Map<ResourceLocation, GearType> types, List<List<String>> zoneRoles) {
        Optional<Material.Located> held = located(materials, dragged, types);
        if (dragged.isEmpty() || held.isEmpty())
            return java.util.Set.of();
        List<ItemStack> stacks = new ArrayList<>();
        List<Material.Located> what = new ArrayList<>();
        List<List<String>> zoned = new ArrayList<>();
        for (int k = 0; k < slots.size(); k++) {
            ItemStack s = slots.get(k);
            if (s.isEmpty())
                continue;
            Optional<Material.Located> l = located(materials, s, types);
            if (l.isEmpty())
                return java.util.Set.of();
            stacks.add(s);
            what.add(l.get());
            zoned.add(zoneRoles == null ? null : zoneRoles.get(k));
        }
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        types.forEach((id, type) -> {
            String finish = DishBake.finish(type);
            type.sockets().forEach((name, socket) -> {
                if (name.equals(finish) || out.contains(name) || fillFor(socket, data, dragged, held.get(), true, false, new int[1]) == null)
                    return;
                List<String> open = new ArrayList<>();
                boolean taken = false;
                for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet()) {
                    if (e.getKey().equals(finish))
                        continue;
                    for (int i = 0; i < e.getValue().max(); i++) {
                        if (!taken && e.getKey().equals(name)) {
                            taken = true;
                            continue;
                        }
                        open.add(e.getKey());
                    }
                }
                if (taken && reaches(type, open, data, stacks, what, zoned, 0))
                    out.add(name);
            });
        });
        return out;
    }

    /** Whether stacks {@code i} on each find a place of their own among the {@code open} sockets, keeping to the roles in {@code zoned} (null for any). */
    private static boolean reaches(GearType type, List<String> open, GearData data, List<ItemStack> stacks, List<Material.Located> what,
                                   List<List<String>> zoned, int i) {
        if (i == stacks.size())
            return true;
        List<String> roles = zoned == null ? null : zoned.get(i);
        // Places in one socket are alike, so each socket is tried once.
        for (String name : new java.util.LinkedHashSet<>(open)) {
            if (roles != null && !roles.contains(name)
                    || fillFor(type.sockets().get(name), data, stacks.get(i), what.get(i), true, false, new int[1]) == null)
                continue;
            open.remove(name);
            if (reaches(type, open, data, stacks, what, zoned, i + 1))
                return true;
            open.add(name);
        }
        return false;
    }


    // --- the load-time check --------------------------------------------------------------------

    /**
     * The types' check: any whose laid sockets need more than its table's slots (nine at the Engineering Table, six at the Prep Table), and what the Blueprint Table can draw
     * against what the table makes ({@link ToolDesigns#consistency}). Needs the materials, so it is run once both tables have loaded.
     * shortcut: the old pairwise check that two types never accept the same parts is not ported; two types that do are told apart by id order.
     */
    public static List<String> auditGear(GearData data, Map<ResourceLocation, Material> materials) {
        List<String> out = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            int slots = kind == Kind.DISH ? DISH_SLOTS : GRID_SLOTS;
            ofKind(data, kind).forEach((id, t) -> {
                long laid = t.sockets().values().stream().filter(s -> !s.optional() && s.min() > 0).count();
                if (laid > slots)
                    out.add(id + " has " + laid + " required sockets, more than the " + slots + " slots of its table");
            });
        }
        Map<ResourceLocation, GearType> types = data.types();
        out.addAll(ToolDesigns.consistency(types, materials));
        out.addAll(io.github.soundgoodizerfan.feedback.modular.item.RelicBuilds.audit(data, materials));
        return out;
    }
}

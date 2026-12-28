// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.registry.FModular;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.process.MaterialTable;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.part.ModularPartItem;
import io.github.soundgoodizerfan.feedback.modular.type.Modular;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Vanilla tools, weapons and armour go the way of the furnace (spec 7): their recipes are off,
 * and whatever of them still turns up -- a chest, a mob's hand, a villager's offer, a pocket -- is
 * made into the modular item it would have been. The canonical design of a vanilla item is read off
 * the material table, which already names it: iron's {@code pickaxe} form is
 * {@code minecraft:iron_pickaxe}, so that item is an iron head on a type's default handle. Nothing
 * here knows an item id; the table does, and a pack that adds a material with a {@code sword} form
 * converts its own sword with no edit.
 *
 * <p>The converted item keeps everything the vanilla one carried -- enchantments, name, trim, how
 * worn -- and is the same stack, so a player who never opens a bench never sees a difference but
 * the tooltip.
 */
public final class ModularConvert {

    private ModularConvert() {
    }

    /** A {@code defaults} value meaning "the vanilla item's own material" (a sword's guard and pommel are cut from the same metal as its blade). */
    public static final ResourceLocation SAME = ResourceLocation.fromNamespaceAndPath("feedback", "same");

    private static int cachedGeneration = -1;
    private static final Map<Item, Optional<Material.Located>> LOCATED = new HashMap<>();

    private static Optional<Material.Located> locate(Item item) {
        // A client without a world has no server table: key the cache on its synced copy instead.
        int generation = MaterialTable.generation() > 0 ? MaterialTable.generation()
                : -2 - System.identityHashCode(io.github.soundgoodizerfan.feedback.process.ClientMaterials.get());
        if (generation != cachedGeneration) {
            LOCATED.clear();
            cachedGeneration = generation;
        }
        return LOCATED.computeIfAbsent(item, i -> Material.find(io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow(), i));
    }

    /** Whether the stack is a vanilla item that has a modular type to become. Cheap enough to ask every second. */
    public static boolean convertible(ItemStack stack) {
        if (io.github.soundgoodizerfan.feedback.potion.VanillaPotions.convertible(stack))
            return true;
        if (stack.isEmpty() || stack.getItem() instanceof Modular || ModularStacks.build(stack) != null)
            return false;
        // A vanilla enchanted book is a rite, when an attunement names something it holds.
        if (io.github.soundgoodizerfan.feedback.modular.attunement.Rites.convertibleBook(stack))
            return io.github.soundgoodizerfan.feedback.modular.attunement.Rites.fromBook(stack).isPresent();
        Optional<Material.Located> found = locate(stack.getItem());
        return found.isPresent() && (typeFor(found.get()) != null || partItem(stack.getItem(), found.get()) != null);
    }

    /**
     * The shaped part a vanilla item already is, if the material table names its form after one: wood's {@code ceramic_bowl}
     * form is {@code minecraft:bowl}, so that bowl is a wooden bowl part. Only vanilla ids, so a part is never converted twice.
     */
    private static Item partItem(Item item, Material.Located located) {
        if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft"))
            return null;
        Item part = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("feedback", located.form()));
        return part instanceof ModularPartItem ? part : null;
    }

    /** The cells of stock a part is shaped from, read off the part that has this item: what its volume and size scale with. */
    private static int cells(Item part) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(part);
        for (GearPart p : GearData.known().parts().values())
            if (!p.item().isEmpty() && (p.item().contains(":") ? ResourceLocation.parse(p.item()) : Feedback.id(p.item())).equals(id))
                return Math.max(1, (int) Math.ceil(p.cells()));
        return 1;
    }

    /**
     * The type a vanilla form becomes: its id, the type, the hafted face's part path (null for a type of its own), the stock the primary
     * part is, and the face's {@code carry.face} (its {@code defaults} and {@code vanilla_haft}; empty for a type of its own).
     */
    private record Hit(ResourceLocation id, GearType type, String face, String stock, com.google.gson.JsonObject faceCarry) {
    }

    private static Hit typeFor(Material.Located located) {
        GearData data = GearData.known();
        for (Map.Entry<ResourceLocation, GearType> e : data.types().entrySet()) {
            com.google.gson.JsonObject vanilla = e.getValue().carried().has("vanilla") ? e.getValue().carried().getAsJsonObject("vanilla") : null;
            if (vanilla != null && vanilla.has(located.form()) && BuiltInRegistries.ITEM.containsKey(e.getKey()))
                return new Hit(e.getKey(), e.getValue(), null, vanilla.get(located.form()).getAsString(), new com.google.gson.JsonObject());
        }
        GearType hafted = data.types().get(Feedback.id("hafted_tool"));
        if (hafted == null)
            return null;
        // A hafted head part names the vanilla forms it replaces in its own carry.face.vanilla.
        for (Map.Entry<ResourceLocation, GearPart> p : data.parts().entrySet()) {
            com.google.gson.JsonObject carry = io.github.soundgoodizerfan.feedback.modular.schema.GearBake.carry(p.getValue().carry());
            com.google.gson.JsonObject face = carry.has("face") ? carry.getAsJsonObject("face") : null;
            if (face != null && face.has("vanilla") && face.getAsJsonObject("vanilla").has(located.form()))
                return new Hit(Feedback.id("hafted_tool"), hafted, p.getKey().getPath(),
                        face.getAsJsonObject("vanilla").get(located.form()).getAsString(), face);
        }
        return null;
    }

    public static ItemStack convert(ItemStack vanilla) {
        return convert(vanilla, 0L);
    }

    /**
     * The modular item {@code vanilla} becomes, or the stack itself if it is not one of those. The
     * head is drawn from the family of shapes its canonical one belongs to (a pickaxe head may come
     * out heavy, a prospector's, a miner's): the same stack and {@code salt} always roll the same,
     * so a source passes what tells its stacks apart (a mob, a slot) and a plain stack is otherwise alike.
     */
    public static ItemStack convert(ItemStack vanilla, long salt) {
        return convert(vanilla, salt, true);
    }

    /** {@code roll} false keeps the canonical shape (a crafted bootstrap tool is the standard one, not a draw). */
    public static ItemStack convert(ItemStack vanilla, long salt, boolean roll) {
        if (!convertible(vanilla))
            return vanilla;
        if (io.github.soundgoodizerfan.feedback.potion.VanillaPotions.convertible(vanilla))
            return io.github.soundgoodizerfan.feedback.potion.VanillaPotions.convert(vanilla);
        if (io.github.soundgoodizerfan.feedback.modular.attunement.Rites.convertibleBook(vanilla))
            return io.github.soundgoodizerfan.feedback.modular.attunement.Rites.fromBook(vanilla).orElse(vanilla);
        Material.Located located = locate(vanilla.getItem()).get();
        Item partItem = partItem(vanilla.getItem(), located);
        if (partItem != null) {
            ItemStack part = new ItemStack(partItem, vanilla.getCount());
            part.applyComponents(vanilla.getComponentsPatch());
            part.set(FModular.FILL.get(), GearBuild.Fill.stock(located.id(), located.form(), cells(partItem)));
            return part;
        }
        Hit hit = typeFor(located);
        GearType type = hit.type();
        GearData data = GearData.known();
        Map<ResourceLocation, GearType> types = data.types();
        Map<ResourceLocation, Material> materials = io.github.soundgoodizerfan.feedback.process.MaterialIngredient.materialsNow();
        // A relic is a specific named thing: its authored build, exactly, never a roll of its family's shapes (a relic with no build keeps the canonical shape).
        if (located.material().get(MaterialFacets.RELIC).isPresent()) {
            Optional<GearBuild> authored = RelicBuilds.forItem(located, data, materials);
            if (authored.isPresent()) {
                GearBuild made = authored.get();
                GearType madeType = data.types().get(made.type());
                float wear = vanilla.isDamageableItem() ? vanilla.getDamageValue() / (float) vanilla.getMaxDamage() : 0f;
                // The face's own wear is what the bar follows, so a worn found head carries it on the head.
                if (hit.face() != null && made.fill(madeType.primary()) != null)
                    made = made.with(madeType.primary(), List.of(made.fill(madeType.primary()).withState("worn", Math.min(0.99f, wear))));
                return finish(vanilla, made, madeType, made.type(), materials, wear);
            }
            if (located.material().get(MaterialFacets.RELIC).flatMap(Material.Relic::build).isPresent())
                return vanilla;
            roll = false;
        }
        Map<String, List<GearBuild.Fill>> parts = new java.util.LinkedHashMap<>();
        net.minecraft.util.RandomSource dice = net.minecraft.util.RandomSource.create(
                31L * (31L * BuiltInRegistries.ITEM.getKey(vanilla.getItem()).hashCode() + vanilla.getComponentsPatch().hashCode()) + salt);
        // A crystal cannot be forged into a head or a plate (diamond is not a metal): what vanilla
        // made of it is the body of the type's default metal with the crystal set in it.
        boolean set = located.material().kind().filter(k -> k == Material.Kind.CRYSTAL).isPresent();
        // The type's defaults, with the head's own on top (a sword's guard, a mace's breeze-rod haft).
        com.google.gson.JsonObject defaults = type.carried().has("defaults") ? type.carried().getAsJsonObject("defaults").deepCopy() : new com.google.gson.JsonObject();
        if (hit.faceCarry().has("defaults"))
            hit.faceCarry().getAsJsonObject("defaults").entrySet().forEach(e -> defaults.add(e.getKey(), e.getValue()));
        java.util.Set<String> extras = new java.util.LinkedHashSet<>();
        if (set && type.sockets().containsKey("studs"))
            extras.add("studs");
        // A hafted tool's crystal is a tip set in the steel head.
        if (set && hit.face() != null && type.sockets().containsKey("tip"))
            extras.add("tip");
        defaults.keySet().forEach(k -> {
            if (k.startsWith(located.form() + ":"))
                extras.add(k.substring(k.indexOf(':') + 1));
        });
        // A trident is the type's long-hafted pattern (the one with two sticks) with a pommel.
        boolean trident = located.form().equals("trident");
        if (trident && type.sockets().containsKey("pommel"))
            extras.add("pommel");
        Map<String, Integer> counts = new java.util.LinkedHashMap<>(ToolDesigns.counts(type, extras));
        // Vanilla made these on two sticks: the face's vanilla_haft says how many lengths of haft the form has.
        com.google.gson.JsonObject hafts = hit.faceCarry().has("vanilla_haft") ? hit.faceCarry().getAsJsonObject("vanilla_haft") : null;
        if (hafts != null && hafts.has(located.form()) && counts.containsKey("haft"))
            counts.put("haft", hafts.get(located.form()).getAsInt());
        if (set && counts.containsKey("studs"))
            counts.put("studs", Math.min(ModularTuning.CONVERT_STUDS, type.sockets().get("studs").max()));
        float carried = vanilla.isDamageableItem() ? vanilla.getDamageValue() / (float) vanilla.getMaxDamage() : 0f;
        for (Map.Entry<String, Integer> c : counts.entrySet()) {
            String role = c.getKey();
            GearType.Socket r = type.sockets().get(role);
            boolean primary = role.equals(type.primary());
            boolean studs = set && (role.equals("studs") || role.equals("tip"));
            String own = defaults.has(located.form() + ":" + role) ? defaults.get(located.form() + ":" + role).getAsString()
                    : defaults.has(role) ? defaults.get(role).getAsString() : null;
            // A default keyed "<vanilla form>:<socket>" beats the socket's own.
            ResourceLocation material = studs ? located.id()
                    : primary ? (set ? located.material().get(MaterialFacets.SET_IN).orElse(ModularTuning.CRYSTAL_BODY) : located.id()) : own == null ? null : ResourceLocation.parse(own);
            // A variant named for the vanilla form (a trident, a mace) is the shape that form was; else the standard.
            List<PartBenchShaping.Option> all = ToolDesigns.shapes(r, types);
            final String face = primary ? hit.face() : null;
            List<PartBenchShaping.Option> onFace = face == null ? all : all.stream().filter(o -> o.partId().getPath().equals(face)).toList();
            PartBenchShaping.Option shape = onFace.stream().filter(o -> o.variant().name().equals(located.form())).findFirst()
                    .orElse(onFace.isEmpty() ? ToolDesigns.standard(r, types) : onFace.get(0));
            // A role that follows the vanilla material is rolled like the primary one, and falls back to its own default if the stock does not take it.
            boolean same = SAME.equals(material);
            if (same)
                material = set ? located.material().get(MaterialFacets.SET_IN).orElse(ModularTuning.CRYSTAL_BODY) : located.id();
            Material m = material == null ? null : materials.get(material);
            if (m == null) {
                if (r.optional())
                    continue;
                return vanilla;
            }
            PartBenchShaping.Option base = shape;
            if (roll && shape != null && (same || primary)) {
                List<PartBenchShaping.Option> family = onFace.stream().filter(o -> o.item().equals(base.item())).toList();
                if (!family.isEmpty())
                    shape = family.get(dice.nextInt(family.size()));
            }
            // The primary part is the form vanilla made it in (an ingot, a length of chain); the rest are standard stock.
            Optional<Material.Located> l = primary && !set
                    ? Optional.of(new Material.Located(material, m, hit.stock()))
                    : ToolDesigns.located(r, shape, material, materials);
            if (l.isEmpty() && shape != base) {
                shape = base;
                l = ToolDesigns.located(r, shape, material, materials);
            }
            if (l.isEmpty() && same && own != null && !SAME.toString().equals(own))
                l = ToolDesigns.located(r, shape, ResourceLocation.parse(own), materials);
            if (l.isEmpty()) {
                // an extra the stock cannot make (a guard of a material that is no structure) is left off, not a reason to leave the item vanilla
                if (r.optional())
                    continue;
                return vanilla;
            }
            GearBuild.Fill made = ToolDesigns.part(role, r, l.get(), shape, c.getValue());
            // A trident is three-tined and a thrown weapon: a short slim blade with three tines and a counterweight, so it balances for the hand.
            if (trident && primary)
                made = made.withAxis("tines", ModularTuning.TRIDENT_TINES).withAxis("length", ModularTuning.TRIDENT_LENGTH)
                        .withAxis("width", ModularTuning.TRIDENT_WIDTH);
            else if (trident && role.equals("pommel"))
                made = made.withAxis("weight", ModularTuning.TRIDENT_WEIGHT);
            // The face's own wear is what the bar follows, so the vanilla wear goes on the face that carries it.
            if (hit.face() != null && primary)
                made = made.withState("worn", Math.min(0.99f, carried));
            // Another mod's robe goes on looking like itself: the plate remembers the piece it was.
            if (primary && vanilla.is(HostLook.KEEPS_LOOK))
                made = made.withLook(HostLook.remember(vanilla));
            parts.put(role, List.of(made));
        }
        return finish(vanilla, new GearBuild(hit.id(), parts), type, hit.id(), materials, carried);
    }

    /** The stack of {@code build}: what vanilla enchanted it with becomes attunements, and its name, trim, carried attributes and wear stay. */
    private static ItemStack finish(ItemStack vanilla, GearBuild build, GearType type, ResourceLocation typeId, Map<ResourceLocation, Material> materials,
                                    float carried) {
        // What vanilla enchanted it with becomes attunements on the parts where they do what they did; the vanilla enchantments go, so nothing counts twice.
        net.minecraft.world.item.enchantment.ItemEnchantments enchants = vanilla.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        if (!enchants.isEmpty()) {
            // A part an enchantment belongs on that vanilla never drew (an armour piece's lining) is there if the type names what it is made of.
            for (String socket : io.github.soundgoodizerfan.feedback.modular.attunement.Rites.wants(type, enchants)) {
                com.google.gson.JsonObject defaults = type.carried().has("defaults") ? type.carried().getAsJsonObject("defaults") : new com.google.gson.JsonObject();
                if (!build.sockets().getOrDefault(socket, List.of()).isEmpty() || !defaults.has(socket))
                    continue;
                GearType.Socket s = type.sockets().get(socket);
                PartBenchShaping.Option shape = ToolDesigns.standard(s, GearData.known().types());
                Optional<Material.Located> stock = ToolDesigns.located(s, shape, ResourceLocation.parse(defaults.get(socket).getAsString()), materials);
                if (stock.isPresent())
                    build = build.with(socket, List.of(ToolDesigns.part(socket, s, stock.get(), shape, Math.max(1, s.min()))));
            }
            build = io.github.soundgoodizerfan.feedback.modular.attunement.Rites.attuneConverted(build, type, enchants, materials);
        }
        ItemStack out = new ItemStack(BuiltInRegistries.ITEM.get(typeId), vanilla.getCount());
        out.applyComponents(vanilla.getComponentsPatch());
        out.remove(net.minecraft.core.component.DataComponents.ENCHANTMENTS);
        out.remove(net.minecraft.core.component.DataComponents.MAX_DAMAGE);
        float worn = carried;
        out.remove(net.minecraft.core.component.DataComponents.DAMAGE);
        if (!ModularStacks.assemble(out, build, materials))
            return vanilla;
        out.setDamageValue(Math.min(out.getMaxDamage() - 1, Math.round(worn * out.getMaxDamage())));
        ModularStacks.refresh(out);
        io.github.soundgoodizerfan.feedback.compat.irons.IronsCompat.carry(vanilla, out);
        return out;
    }
}

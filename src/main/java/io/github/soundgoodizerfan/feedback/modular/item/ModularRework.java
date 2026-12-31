// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.item;

import io.github.soundgoodizerfan.feedback.process.MaterialFacets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FDataComponents;
import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;
import io.github.soundgoodizerfan.feedback.modular.bench.ModularAssembly;
import io.github.soundgoodizerfan.feedback.modular.blueprint.ToolDesigns;
import io.github.soundgoodizerfan.feedback.modular.type.ModularNest;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearData;
import io.github.soundgoodizerfan.feedback.modular.schema.GearHead;
import io.github.soundgoodizerfan.feedback.modular.schema.GearPart;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;
import io.github.soundgoodizerfan.feedback.registry.FModular;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Working on a tool that is already made, at the Engineering Table's Repair and Fit tabs ({@code EngineeringRework}):
 *
 * <ul>
 *   <li><b>Repair.</b> The stuff the wearing part is made of: each piece puts back its share of the
 *       durability (spec 2.3, 11).</li>
 *   <li><b>Swap a part.</b> A different material in as many cells as the part has (or one shaped
 *       part) replaces it; a swapped wearing part is a fresh one and sheds its plating.</li>
 *   <li><b>Add.</b> A tip, a binding or a gun's fitting is put on a finished tool, one piece of what the role takes.
 *       Armour takes its lining and studs (a pair) the same way, on the plate it was shaped as.</li>
 *   <li><b>Take apart.</b> The parts come out: shaped parts as {@code MadeOf} stacks, raw stock as
 *       stacks. A worn wearing part comes back short by what the wear spent, so taking a worn tool
 *       apart and putting it together again is not a free repair.</li>
 * </ul>
 *
 * Tinkers' repair keyed on tool id and material id, which is identity, so repair here is by
 * property: the item is made of this stuff.
 */
public final class ModularRework {

    private ModularRework() {
    }

    /** Which of the three things {@link #rework} does is allowed: {@code ALL} allows each; the Engineering Table splits them across tabs. */
    public enum Mode {
        ALL(true, true, true), MEND(true, false, false), SWAP(false, true, false), ADD(false, false, true);

        final boolean mend, swap, add;

        Mode(boolean mend, boolean swap, boolean add) {
            this.mend = mend;
            this.swap = swap;
            this.add = add;
        }
    }

    /** What {@code stock} does to {@code tool}: the changed item, or empty if nothing it does. */
    public static Optional<ItemStack> rework(ItemStack tool, List<ItemStack> stock, Map<ResourceLocation, Material> materials, GearData data) {
        return rework(tool, stock, materials, data, Mode.ALL);
    }

    public static Optional<ItemStack> rework(ItemStack tool, List<ItemStack> stock, Map<ResourceLocation, Material> materials,
                                             Map<ResourceLocation, GearType> types) {
        return rework(tool, stock, materials, types, Mode.ALL);
    }

    public static Optional<ItemStack> rework(ItemStack tool, List<ItemStack> stock, Map<ResourceLocation, Material> materials, GearData data, Mode mode) {
        return rework(tool, stock, materials, data.types(), mode);
    }

    /** As {@link #rework(ItemStack, List, Map, GearData)}, doing only what {@code mode} allows (mend, swap and add never overlap). */
    public static Optional<ItemStack> rework(ItemStack tool, List<ItemStack> stock, Map<ResourceLocation, Material> materials,
                                             Map<ResourceLocation, GearType> types, Mode mode) {
        // a prototype keeps its one design: its parts may change material, never shape or number
        return reworked(tool, stock, materials, types, mode).filter(io.github.soundgoodizerfan.feedback.modular.treatise.Prototypes::toDesign);
    }

    private static Optional<ItemStack> reworked(ItemStack tool, List<ItemStack> stock, Map<ResourceLocation, Material> materials,
                                                Map<ResourceLocation, GearType> types, Mode mode) {
        GearBuild design = ModularStacks.build(tool);
        GearType type = design == null ? null : types.get(design.type());
        if (type == null || stock.isEmpty())
            return Optional.empty();
        GearData data = GearData.known();
        String wearSocket = type.wearing();
        GearBuild.Fill wearing = design.fill(wearSocket);
        // A relic is not made of stock: its own list of repair items puts back an eighth of the life each.
        if (mode.mend && wearing != null) {
            Material wornMaterial = materials.get(wearing.material());
            var relic = wornMaterial == null ? java.util.Optional.<Material.Relic>empty() : wornMaterial.get(MaterialFacets.RELIC);
            if (relic.isPresent() && !relic.get().repair().isEmpty()) {
                if (tool.getDamageValue() == 0 || !stock.stream().allMatch(o -> relic.get().repair().contains(BuiltInRegistries.ITEM.getKey(o.getItem()))))
                    return Optional.empty();
                ItemStack mended = tool.copy();
                mended.setCount(1);
                int items = stock.stream().mapToInt(ItemStack::getCount).sum();
                mended.setDamageValue(Math.max(0, tool.getDamageValue() - Math.round(tool.getMaxDamage() / 8f * items)));
                ModularStacks.refresh(mended);
                return Optional.of(mended);
            }
        }
        Material.Located what = Material.find(materials, stock.get(0)).orElse(null);
        if (what == null)
            return Optional.empty();
        for (ItemStack o : stock) {
            Material.Located l = Material.find(materials, o).orElse(null);
            if (l == null || !l.id().equals(what.id()) || !l.form().equals(what.form()))
                return Optional.empty();
        }
        ItemStack out = tool.copy();
        out.setCount(1);
        ItemStack lot = stock.get(0).copyWithCount(stock.size());
        boolean wearTakes = wearing != null && type.sockets().containsKey(wearSocket)
                && ModularAssembly.fillFor(type.sockets().get(wearSocket), data, lot, what, true, false, new int[1]) != null;
        // A gun mends its bore: stock of the barrel's own material takes wear off by its cells over the barrel's cells. Overpressure
        // damage ({@code GUN_DAMAGE}) is not wear and stock does not mend it; a new barrel (a swap) is what answers it.
        if (mode.mend && type.behaviour().equals("ranged") && wearing != null && wearing.material().equals(what.id()) && wearTakes) {
            float wear = io.github.soundgoodizerfan.feedback.weapon.GunCondition.wear(tool);
            if (wear <= 0f)
                return Optional.empty();
            float cells = 0;
            for (ItemStack o : stock)
                cells += o.getCount() * (float) io.github.soundgoodizerfan.feedback.registry.FormItems.volume(what.form()) / ModularTuning.CELL_MB;
            out.set(io.github.soundgoodizerfan.feedback.registry.FWeapons.GUN_WEAR.get(), Math.max(0f, wear - cells / Math.max(1, wearing.count())));
            ModularStacks.refresh(out);
            return Optional.of(out);
        }
        // A hafted tool mends face by face: stock of a face's own material puts that face's life back.
        if (mode.mend && type.behaviour().equals("swung")) {
            Optional<ItemStack> mended = mendFace(tool, stock, what, type, data);
            if (mended.isPresent())
                return mended;
        }
        // Repair: the stuff the wearing part is made of puts its share of the durability back.
        // A shaped part (a bracer's shell, a breastplate) is judged on its form, as a head is: no raw stock fills its socket whole.
        if (mode.mend && !type.behaviour().equals("swung") && wearing != null && wearing.material().equals(what.id()) && (wearTakes || madeFrom(wearing, what, data))) {
            if (tool.getDamageValue() == 0)
                return Optional.empty();
            int share = tool.getMaxDamage() / Math.max(wearing.count(), ModularAssembly.units(wearing.withCount(1), data));
            float cells = 0;
            for (ItemStack o : stock)
                cells += o.getCount() * (float) io.github.soundgoodizerfan.feedback.registry.FormItems.volume(what.form()) / ModularTuning.CELL_MB;
            out.setDamageValue(Math.max(0, tool.getDamageValue() - Math.round(share * cells)));
            ModularStacks.refresh(out);
            return Optional.of(out);
        }
        // Swap: a different material, in as many cells as the part has (or one shaped part), replaces that part.
        // A held modular item is never a swap (its slot is taken out and refilled whole); it only goes into an empty socket, below.
        for (String name : ModularAssembly.order(type, data, lot, design)) {
            GearType.Socket socket = type.sockets().get(name);
            if (!mode.swap || ModularNest.holdable(stock.get(0)))
                break;
            GearBuild.Fill part = design.fill(name);
            if (part == null)
                continue;
            int[] cost = new int[1];
            GearBuild.Fill fresh = ModularAssembly.fillFor(socket, data, lot, what, false, false, cost);
            if (fresh == null || cost[0] != stock.size()
                    || (fresh.material().equals(part.material()) && fresh.part().equals(part.part()) && fresh.variant().equals(part.variant())))
                continue;
            // A part swaps for its own kind, or into the socket made for it; it never pushes out what another socket is made for.
            GearPart kind = data.parts().get(fresh.part());
            if (!fresh.part().equals(part.part()) && kind != null && !socket.wants().names(kind))
                continue;
            if (name.equals(wearSocket)) {
                out.setDamageValue(0);
                if (type.behaviour().equals("ranged"))
                    io.github.soundgoodizerfan.feedback.weapon.GunHazard.takeFrom(out, stock.get(0));
                // The new wearing stock brings its own coat (roll cladding), or none.
                if (stock.get(0).has(FDataComponents.PLATING.get()))
                    out.set(FDataComponents.PLATING.get(), stock.get(0).get(FDataComponents.PLATING.get()));
                else
                    out.remove(FDataComponents.PLATING.get());
            }
            List<GearBuild.Fill> now = new ArrayList<>(design.sockets().get(name));
            now.set(0, fresh);
            return ModularStacks.assemble(out, design.with(name, now), materials) ? Optional.of(out) : Optional.empty();
        }
        // Add: an optional part (a tip, a binding, a gun's fitting or sight, an armour piece's lining or studs), as many pieces as
        // its socket asks, on a tool made without one; a build the bake refuses (a second muzzle device on a gun) is refused here too.
        // A finished module is held whole by a socket that wants its nest form (never laid at assembly, so marked after).
        if (!mode.add)
            return Optional.empty();
        for (String name : ModularAssembly.order(type, data, lot, null)) {
            GearType.Socket socket = type.sockets().get(name);
            if (!ModularNest.holdable(stock.get(0)) && !socket.optional() || design.fill(name) != null)
                continue;
            // An addon sits on a mount some part of the item offers (a suppressor on a muzzle, a sight on a rail), else there is nowhere to fit it.
            if (!socket.on().isEmpty() && design.fill(socket.on()) == null)
                continue;
            int[] cost = new int[1];
            GearBuild.Fill fresh = ModularAssembly.fillFor(socket, data, lot, what, false, false, cost);
            if (fresh == null || cost[0] != stock.size())
                continue;
            return ModularStacks.assemble(out, design.with(name, List.of(fresh)), materials) ? Optional.of(out) : Optional.empty();
        }
        return Optional.empty();
    }

    /**
     * Mending a hafted tool: stock of a face's own material puts that face's life back, a cell of it giving back its share of the
     * part's cells. The most worn face that takes the stock is the one mended; a face that was spent works again once it has life.
     * Empty when nothing is worn or no face is made of the stock.
     */
    private static Optional<ItemStack> mendFace(ItemStack tool, List<ItemStack> stock, Material.Located what, GearType type, GearData data) {
        GearBuild d = ModularStacks.build(tool);
        if (d == null)
            return Optional.empty();
        String bestSocket = null;
        float bestWorn = 0f;
        for (String socket : type.heads()) {
            GearBuild.Fill p = d.fill(socket);
            float worn = p == null ? 0f : p.state("worn", 0f);
            // A head is a shaped part no raw stock fills whole, so the stock is judged on its form: the face's own material, in a form it is made from.
            if (p != null && p.material().equals(what.id()) && worn > bestWorn && madeFrom(p, what, data)) {
                bestSocket = socket;
                bestWorn = worn;
            }
        }
        if (bestSocket == null)
            return Optional.empty();
        GearBuild.Fill best = d.fill(bestSocket);
        float cells = 0;
        for (ItemStack o : stock)
            cells += o.getCount() * (float) io.github.soundgoodizerfan.feedback.registry.FormItems.volume(what.form()) / ModularTuning.CELL_MB;
        float worn = Math.max(0f, bestWorn - cells / Math.max(1, best.count()));
        GearBuild next = d.with(bestSocket, List.of(best.withState("worn", worn).withState(GearHead.SPENT, 0f)));
        ItemStack out = tool.copy();
        out.setCount(1);
        out.set(FModular.BUILD.get(), next);
        float worst = 0f;
        boolean allSpent = true;
        for (String socket : type.heads()) {
            GearBuild.Fill p = next.fill(socket);
            if (p == null)
                continue;
            boolean spent = p.state(GearHead.SPENT, 0f) > 0f;
            worst = Math.max(worst, spent ? 1f : p.state("worn", 0f));
            allSpent &= spent;
        }
        int max = Math.max(1, out.getMaxDamage());
        out.setDamageValue(allSpent ? max - 1 : Math.min(max - 2, Math.round(worst * max)));
        ModularStacks.rebake(out);
        return Optional.of(out);
    }

    /** Whether the main material of {@code face}, a shaped part, is taken in the form {@code what} is (an ingot for a head made of lumps, say). */
    private static boolean madeFrom(GearBuild.Fill face, Material.Located what, GearData data) {
        var part = data.parts().get(face.part());
        if (part == null || part.materials().isEmpty())
            return false;
        var takes = part.materials().values().iterator().next().takes();
        return takes.isEmpty() || io.github.soundgoodizerfan.feedback.process.FormShape.fitsAny(takes, what.form());
    }

    /** The outcome of {@link #addAll}: the fitted item and the pieces each group used, or why it was refused ({@code failed} is the group that did not fit). */
    public record Added(Optional<ItemStack> out, int[] used, int failed) {
        public boolean ok() {
            return out.isPresent();
        }
    }

    public static Added addAll(ItemStack tool, List<List<ItemStack>> groups, Map<ResourceLocation, Material> materials, GearData data) {
        return addAll(tool, groups, materials, data.types());
    }

    /**
     * Fits several attachments at once. Each group is the stack of one attachment (its pieces, in order); the groups go on one after the
     * other, each onto the item the last made, so every addon is checked against the others fitted (a clashing extra, a second muzzle
     * device, is refused by the bake exactly as one at a time). A group takes the fewest pieces of its stack that fit (a shaped part one,
     * stock as many as its socket's bulk). All or nothing: when one group does not fit, nothing is fitted and {@code failed} names it.
     */
    public static Added addAll(ItemStack tool, List<List<ItemStack>> groups, Map<ResourceLocation, Material> materials,
                               Map<ResourceLocation, GearType> types) {
        ItemStack now = tool;
        int[] used = new int[groups.size()];
        for (int g = 0; g < groups.size(); g++) {
            List<ItemStack> pieces = groups.get(g);
            Optional<ItemStack> next = Optional.empty();
            for (int n = 1; n <= pieces.size() && next.isEmpty(); n++) {
                next = rework(now, pieces.subList(0, n), materials, types, Mode.ADD);
                used[g] = n;
            }
            if (next.isEmpty())
                return new Added(Optional.empty(), used, g);
            now = next.get();
        }
        return new Added(groups.isEmpty() ? Optional.empty() : Optional.of(now), used, groups.isEmpty() ? 0 : -1);
    }

    /**
     * The parts {@code tool} is made of, as items. A shaped part is its kind's item carrying what it
     * was made of; raw stock is the item of its material and form. The wearing part, if the tool is
     * worn, comes back with the share the wear spent taken off, rounded down (a shaped part that is
     * short comes back as raw stock: the shape went with the metal).
     */
    public static List<ItemStack> dismantle(ItemStack tool, Map<ResourceLocation, Material> materials, GearData data) {
        return dismantle(tool, materials, data.types(), 0f);
    }

    public static List<ItemStack> dismantle(ItemStack tool, Map<ResourceLocation, Material> materials, GearData data, float relief) {
        return dismantle(tool, materials, data.types(), relief);
    }

    public static List<ItemStack> dismantle(ItemStack tool, Map<ResourceLocation, Material> materials,
                                            Map<ResourceLocation, GearType> types) {
        return dismantle(tool, materials, types, 0f);
    }

    /** The share of the wearing part a worn {@code tool} gives back; {@code relief} (negative) takes that fraction off the wear it holds. */
    public static float kept(ItemStack tool, float relief) {
        return Math.min(1f, 1f - ModularStacks.worn(tool) * Math.max(0f, 1f + relief));
    }

    /** As {@link #dismantle(ItemStack, Map, GearData)}, the wear held being lessened by {@code relief} (the Salvage skill). */
    public static List<ItemStack> dismantle(ItemStack tool, Map<ResourceLocation, Material> materials,
                                            Map<ResourceLocation, GearType> types, float relief) {
        GearBuild design = ModularStacks.build(tool);
        GearType type = design == null ? null : types.get(design.type());
        List<ItemStack> out = new ArrayList<>();
        if (type == null)
            return out;
        float kept = kept(tool, relief);
        for (Map.Entry<String, GearType.Socket> e : type.sockets().entrySet()) {
            for (GearBuild.Fill part : design.sockets().getOrDefault(e.getKey(), List.of())) {
                if (!part.held().isEmpty()) {
                    out.add(part.held().copy());
                    continue;
                }
                int count = e.getKey().equals(type.wearing()) ? (int) Math.floor(part.count() * kept) : part.count();
                if (count <= 0)
                    continue;
                var back = ToolDesigns.items(part, e.getValue(), materials, count);
                io.github.soundgoodizerfan.feedback.weapon.GunHazard.leaveWith(tool, e.getKey(), type, back);
                // Rarity, affixes, sockets and socketed gems ride the primary part and come back with it (Apotheosis; nothing without it).
                if (e.getKey().equals(type.primary()))
                    back.forEach(b -> io.github.soundgoodizerfan.feedback.compat.apotheosis.ApothicCarry.leaveWith(tool, b));
                out.addAll(back);
            }
        }
        // A soul channeler's focus is the player's own item: it comes out with the parts.
        ItemStack focus = io.github.soundgoodizerfan.feedback.weapon.spell.SpellGuns.focus(tool);
        if (!focus.isEmpty())
            out.add(focus);
        return out;
    }
}

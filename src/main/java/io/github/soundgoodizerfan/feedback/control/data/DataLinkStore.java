// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.net.DataLinksPayload;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Every data link in a dimension, saved with the level and mirrored to the clients watching its chunk. A node
 * never stores its own links: {@link DataNode#getNodeLinks()} reads here, keyed by {@link DataNodeRef}, so a
 * block that is a data node persists and syncs its links without a line of its own. The client copy is only
 * ever read (drawing, the Programmer); the server's is the one mutated.
 */
public final class DataLinkStore extends SavedData {

    private static final String NAME = "feedback_data_links", LINKS = "Links", NODE = "Node", TO = "To", COLORS = "Colors", COLOR = "C",
            NAMES = "Names", TAGGED = "Tagged", NAME_TEXT = "N", NAME_AUTO = "A";

    private final Map<DataNodeRef, Set<DataNodeRef>> links = new HashMap<>();
    private final Map<Long, Set<DataNodeRef>> byChunk = new HashMap<>();
    /** Link colors: a Controller's ref, then each node bound to it and the color it was given. */
    private final Map<DataNodeRef, Map<DataNodeRef, Integer>> colors = new HashMap<>();
    /** Link names: a controller's ref, then each node it reaches and what it calls it. Server only. */
    private final Map<DataNodeRef, Map<DataNodeRef, Named>> names = new HashMap<>();
    /** Names Name Tags gave devices. Server only. */
    private final Map<DataNodeRef, String> tagged = new HashMap<>();

    /** The client's mirror, filled by {@link DataLinksPayload}; one level at a time on a client. */
    private static final DataLinkStore CLIENT = new DataLinkStore();

    /** Bumped on every change anywhere, so a Controller can tell its bindings may be stale. */
    private static volatile int epoch;

    private static final Set<DataNodeRef> NONE = java.util.Collections.emptySet();

    public static int epoch() {
        return epoch;
    }

    /** A node came or went without a link changing (a mounted instrument): bindings may be stale. */
    public static void touch() {
        epoch++;
    }

    private static DataLinkStore of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(DataLinkStore::new, DataLinkStore::load), NAME);
    }

    /** The live link set of {@code ref}: mutate it only on the server, and call {@link #changed} after. */
    public static Set<DataNodeRef> linksOf(Level level, DataNodeRef ref) {
        if (level == null)
            return NONE;
        if (level instanceof ServerLevel server)
            return of(server).links.computeIfAbsent(ref, r -> {
                of(server).byChunk.computeIfAbsent(new ChunkPos(r.pos()).toLong(), c -> new HashSet<>()).add(r);
                return new HashSet<>();
            });
        return CLIENT.links.getOrDefault(ref, NONE);
    }

    /** Marks {@code ref}'s links edited: saved, and sent to the players watching its chunk. */
    public static void changed(Level level, DataNodeRef ref) {
        epoch++;
        if (!(level instanceof ServerLevel server))
            return;
        DataLinkStore store = of(server);
        store.setDirty();
        PacketDistributor.sendToPlayersTrackingChunk(server, new ChunkPos(ref.pos()),
                DataLinksPayload.of(List.of(ref), store.links, store.colors));
    }

    private int sweepCursor;

    /**
     * Forgets nodes whose block is gone: a node in a loaded chunk that no longer resolves loses its entry, its colors and its
     * place in every far end's links, so a block placed there later starts with none of them. Looks at a slice of the entries
     * each call; nothing here loads a chunk.
     */
    public static void sweep(ServerLevel level) {
        DataLinkStore store = of(level);
        List<DataNodeRef> keys = new ArrayList<>(store.links.keySet());
        if (keys.isEmpty())
            return;
        int slice = Math.min(keys.size(), 64);
        for (int i = 0; i < slice; i++) {
            DataNodeRef key = keys.get(Math.floorMod(store.sweepCursor + i, keys.size()));
            Set<DataNodeRef> mine = store.links.get(key);
            if (mine == null)
                continue;
            if (!level.isLoaded(key.pos())) {
                continue;
            }
            if (mine.isEmpty()) {
                store.drop(key);
                continue;
            }
            if (DataNode.resolveOrNull(level, key) != null)
                continue;
            for (DataNodeRef other : new ArrayList<>(mine)) {
                Set<DataNodeRef> far = store.links.get(other);
                if (far != null)
                    far.remove(key);
                forgetColor(level, key, other);
                send(level, other, store);
            }
            store.drop(key);
            store.setDirty();
            send(level, key, store);
            epoch++;
        }
        store.sweepCursor = Math.floorMod(store.sweepCursor + slice, Math.max(1, keys.size()));
    }

    private void drop(DataNodeRef key) {
        links.remove(key);
        colors.remove(key);
        names.remove(key);
        tagged.remove(key);
        names.values().forEach(m -> m.remove(key));
        Set<DataNodeRef> chunk = byChunk.get(new ChunkPos(key.pos()).toLong());
        if (chunk != null) {
            chunk.remove(key);
            if (chunk.isEmpty())
                byChunk.remove(new ChunkPos(key.pos()).toLong());
        }
    }

    private static void send(ServerLevel level, DataNodeRef ref, DataLinkStore store) {
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(ref.pos()), DataLinksPayload.of(List.of(ref), store.links, store.colors));
    }

    /** Sends a player every link in a chunk it has just started to watch. */
    public static void sendChunk(net.minecraft.server.level.ServerPlayer player, ServerLevel level, ChunkPos chunk) {
        DataLinkStore store = of(level);
        Set<DataNodeRef> refs = store.byChunk.get(chunk.toLong());
        if (refs == null)
            return;
        List<DataNodeRef> live = new ArrayList<>();
        for (DataNodeRef ref : refs)
            if (!store.links.getOrDefault(ref, NONE).isEmpty() || store.colors.containsKey(ref))
                live.add(ref);
        if (!live.isEmpty())
            PacketDistributor.sendToPlayer(player, DataLinksPayload.of(live, store.links, store.colors));
    }

    /**
     * Blocks were carried to new positions (the Lift): every node and link end at an old position follows it, so a vehicle
     * keeps its wiring when it is lifted or lowered.
     */
    public static void moved(ServerLevel level, Map<net.minecraft.core.BlockPos, net.minecraft.core.BlockPos> moves) {
        DataLinkStore store = of(level);
        // The wire between two nodes keeps its grade when either end is carried to a new position.
        List<Object[]> wires = new ArrayList<>();
        for (Map.Entry<DataNodeRef, Set<DataNodeRef>> entry : store.links.entrySet())
            for (DataNodeRef other : entry.getValue())
                if (entry.getKey().compareTo(other) < 0 && (moves.containsKey(entry.getKey().pos()) || moves.containsKey(other.pos())))
                    wires.add(new Object[]{follow(entry.getKey(), moves), follow(other, moves), DataWires.wireOf(level, entry.getKey(), other)});
        java.util.Set<DataNodeRef> touched = new HashSet<>(store.links.keySet());
        touched.addAll(store.colors.keySet());
        Map<DataNodeRef, Set<DataNodeRef>> moved = new HashMap<>();
        boolean any = false;
        for (Map.Entry<DataNodeRef, Set<DataNodeRef>> entry : store.links.entrySet()) {
            DataNodeRef key = follow(entry.getKey(), moves);
            Set<DataNodeRef> to = new HashSet<>();
            for (DataNodeRef other : entry.getValue())
                to.add(follow(other, moves));
            any |= !key.equals(entry.getKey()) || !to.equals(entry.getValue());
            moved.put(key, to);
        }
        Map<DataNodeRef, Map<DataNodeRef, Integer>> recoloured = new HashMap<>();
        for (Map.Entry<DataNodeRef, Map<DataNodeRef, Integer>> entry : store.colors.entrySet()) {
            Map<DataNodeRef, Integer> tints = new HashMap<>();
            entry.getValue().forEach((n, c) -> tints.put(follow(n, moves), c));
            DataNodeRef key = follow(entry.getKey(), moves);
            any |= !key.equals(entry.getKey());
            recoloured.put(key, tints);
        }
        Map<DataNodeRef, Map<DataNodeRef, Named>> renamed = new HashMap<>();
        for (Map.Entry<DataNodeRef, Map<DataNodeRef, Named>> entry : store.names.entrySet()) {
            Map<DataNodeRef, Named> mine = new HashMap<>();
            entry.getValue().forEach((n, name) -> mine.put(follow(n, moves), name));
            DataNodeRef key = follow(entry.getKey(), moves);
            any |= !key.equals(entry.getKey());
            renamed.put(key, mine);
        }
        Map<DataNodeRef, String> retagged = new HashMap<>();
        store.tagged.forEach((n, name) -> retagged.put(follow(n, moves), name));
        if (!any)
            return;
        store.names.clear();
        store.names.putAll(renamed);
        store.tagged.clear();
        store.tagged.putAll(retagged);
        store.colors.clear();
        store.colors.putAll(recoloured);
        store.links.clear();
        store.links.putAll(moved);
        store.byChunk.clear();
        for (DataNodeRef ref : moved.keySet())
            store.byChunk.computeIfAbsent(new ChunkPos(ref.pos()).toLong(), c -> new HashSet<>()).add(ref);
        store.setDirty();
        epoch++;
        for (Object[] wire : wires)
            DataWires.recordWire(level, (DataNodeRef) wire[0], (DataNodeRef) wire[1], (DataWires.Wire) wire[2]);
        // Clients drop every old ref and learn every new one.
        java.util.Set<DataNodeRef> resend = new HashSet<>(touched);
        resend.addAll(store.links.keySet());
        resend.addAll(store.colors.keySet());
        for (DataNodeRef ref : resend)
            send(level, ref, store);
    }

    private static DataNodeRef follow(DataNodeRef ref, Map<net.minecraft.core.BlockPos, net.minecraft.core.BlockPos> moves) {
        net.minecraft.core.BlockPos to = moves.get(ref.pos());
        return to == null ? ref : new DataNodeRef(to, ref.side(), ref.voxel());
    }

    /** The color {@code controller} gave its link to {@code node}, or -1 for none. */
    public static int colorOf(Level level, DataNodeRef controller, DataNodeRef node) {
        if (level == null)
            return -1;
        Map<DataNodeRef, Integer> mine = (level instanceof ServerLevel server ? of(server) : CLIENT).colors.get(controller);
        return mine == null ? -1 : mine.getOrDefault(node, -1);
    }

    /** Sets (or, with -1, clears) the color {@code controller} gives its link to {@code node}; sent to the players watching. */
    public static void setColor(Level level, DataNodeRef controller, DataNodeRef node, int color) {
        if (!(level instanceof ServerLevel server))
            return;
        DataLinkStore store = of(server);
        Map<DataNodeRef, Integer> mine = store.colors.computeIfAbsent(controller, c -> new HashMap<>());
        boolean differs = color < 0 ? mine.remove(node) != null : !Integer.valueOf(color).equals(mine.put(node, color));
        if (mine.isEmpty())
            store.colors.remove(controller);
        if (differs)
            changed(level, controller);
    }

    /** A link between {@code a} and {@code b} is gone: forget any color either end gave the other. */
    public static void forgetColor(Level level, DataNodeRef a, DataNodeRef b) {
        if (!(level instanceof ServerLevel server))
            return;
        DataLinkStore store = of(server);
        boolean had = false;
        for (DataNodeRef[] pair : new DataNodeRef[][]{{a, b}, {b, a}}) {
            Map<DataNodeRef, Integer> mine = store.colors.get(pair[0]);
            if (mine != null && mine.remove(pair[1]) != null) {
                had = true;
                if (mine.isEmpty())
                    store.colors.remove(pair[0]);
            }
        }
        if (had) {
            changed(level, a);
            changed(level, b);
        }
    }

    // --- names (Feedtape's link("name"); spec §12) -------------------------------------------------

    /** A controller's name for a node: given by the player ({@code auto} false) or made when first seen. */
    private record Named(String text, boolean auto) {
    }

    /**
     * What {@code controller} calls {@code node}: the player's name for it there, else the name a Name Tag gave the device, else
     * the name made when the controller first saw it ({@code kind_N}, the node's first data kind or block, numbered from 1).
     * Names belong to the controller: two controllers may call one damper differently. Server only.
     */
    public static String nameOf(ServerLevel level, DataNodeRef controller, DataNodeRef node, String kind) {
        DataLinkStore store = of(level);
        Map<DataNodeRef, Named> mine = store.names.computeIfAbsent(controller, c -> new HashMap<>());
        Named named = mine.get(node);
        if (named != null && !named.auto)
            return named.text;
        String tag = store.tagged.get(node);
        if (tag != null)
            return tag;
        if (named != null)
            return named.text;
        java.util.Set<String> taken = new HashSet<>();
        mine.values().forEach(n -> taken.add(n.text));
        int i = 1;
        while (taken.contains(kind + "_" + i))
            i++;
        mine.put(node, new Named(kind + "_" + i, true));
        store.setDirty();
        return kind + "_" + i;
    }

    /** The player renames {@code controller}'s link to {@code node}; a blank name gives back the made one. */
    public static void rename(ServerLevel level, DataNodeRef controller, DataNodeRef node, String name) {
        DataLinkStore store = of(level);
        Map<DataNodeRef, Named> mine = store.names.computeIfAbsent(controller, c -> new HashMap<>());
        if (name.isBlank())
            mine.remove(node);
        else
            mine.put(node, new Named(name.strip(), false));
        store.setDirty();
        epoch++;
    }

    /** A Name Tag used on a device: every controller that has not named it itself calls it this. Blank clears it. */
    public static void tag(ServerLevel level, DataNodeRef node, String name) {
        DataLinkStore store = of(level);
        if (name.isBlank())
            store.tagged.remove(node);
        else
            store.tagged.put(node, name.strip());
        store.setDirty();
        epoch++;
    }

    /** Client: the color some Controller gave its link to {@code node} (for tinting the node), or -1. */
    public static int tintOf(DataNodeRef node) {
        for (Map<DataNodeRef, Integer> tints : CLIENT.colors.values()) {
            Integer color = tints.get(node);
            if (color != null)
                return color;
        }
        return -1;
    }

    /** Client: a node's links as the server last said. */
    public static void receive(DataLinksPayload payload) {
        epoch++;
        for (DataLinksPayload.Entry entry : payload.entries()) {
            if (entry.links().isEmpty())
                CLIENT.links.remove(entry.node());
            else
                CLIENT.links.put(entry.node(), new HashSet<>(entry.links()));
            if (entry.tints().isEmpty())
                CLIENT.colors.remove(entry.node());
            else {
                Map<DataNodeRef, Integer> tints = new HashMap<>();
                entry.tints().forEach(t -> tints.put(t.node(), t.color()));
                CLIENT.colors.put(entry.node(), tints);
            }
        }
    }

    /** Client: a chunk left view; its nodes' links go with it. */
    public static void forgetClientChunk(ChunkPos chunk) {
        CLIENT.links.keySet().removeIf(ref -> new ChunkPos(ref.pos()).equals(chunk));
        CLIENT.colors.keySet().removeIf(ref -> new ChunkPos(ref.pos()).equals(chunk));
        epoch++;
    }

    public static void clearClient() {
        CLIENT.links.clear();
        CLIENT.colors.clear();
        epoch++;
    }

    /** Every node that has links in the chunk, for drawing; the client's copy. */
    public static Iterable<Map.Entry<DataNodeRef, Set<DataNodeRef>>> clientEntries() {
        return CLIENT.links.entrySet();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Map.Entry<DataNodeRef, Set<DataNodeRef>> entry : links.entrySet()) {
            if (entry.getValue().isEmpty())
                continue;
            CompoundTag one = new CompoundTag();
            one.put(NODE, entry.getKey().toTag());
            ListTag to = new ListTag();
            for (DataNodeRef other : entry.getValue())
                to.add(other.toTag());
            one.put(TO, to);
            list.add(one);
        }
        tag.put(LINKS, list);
        ListTag tinted = new ListTag();
        for (Map.Entry<DataNodeRef, Map<DataNodeRef, Integer>> entry : colors.entrySet())
            for (Map.Entry<DataNodeRef, Integer> tint : entry.getValue().entrySet()) {
                CompoundTag one = new CompoundTag();
                one.put(NODE, entry.getKey().toTag());
                one.put(TO, tint.getKey().toTag());
                one.putInt(COLOR, tint.getValue());
                tinted.add(one);
            }
        tag.put(COLORS, tinted);
        ListTag named = new ListTag();
        for (Map.Entry<DataNodeRef, Map<DataNodeRef, Named>> entry : names.entrySet())
            for (Map.Entry<DataNodeRef, Named> name : entry.getValue().entrySet()) {
                CompoundTag one = new CompoundTag();
                one.put(NODE, entry.getKey().toTag());
                one.put(TO, name.getKey().toTag());
                one.putString(NAME_TEXT, name.getValue().text);
                one.putBoolean(NAME_AUTO, name.getValue().auto);
                named.add(one);
            }
        tag.put(NAMES, named);
        ListTag tags = new ListTag();
        for (Map.Entry<DataNodeRef, String> entry : tagged.entrySet()) {
            CompoundTag one = new CompoundTag();
            one.put(NODE, entry.getKey().toTag());
            one.putString(NAME_TEXT, entry.getValue());
            tags.add(one);
        }
        tag.put(TAGGED, tags);
        return tag;
    }

    private static DataLinkStore load(CompoundTag tag, HolderLookup.Provider registries) {
        DataLinkStore store = new DataLinkStore();
        for (Tag t : tag.getList(LINKS, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            DataNodeRef node = DataNodeRef.fromTag(one.getCompound(NODE));
            Set<DataNodeRef> to = new HashSet<>();
            for (Tag other : one.getList(TO, Tag.TAG_COMPOUND))
                to.add(DataNodeRef.fromTag((CompoundTag) other));
            store.links.put(node, to);
            store.byChunk.computeIfAbsent(new ChunkPos(node.pos()).toLong(), c -> new HashSet<>()).add(node);
        }
        for (Tag t : tag.getList(COLORS, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            store.colors.computeIfAbsent(DataNodeRef.fromTag(one.getCompound(NODE)), c -> new HashMap<>())
                    .put(DataNodeRef.fromTag(one.getCompound(TO)), one.getInt(COLOR));
        }
        for (Tag t : tag.getList(NAMES, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            store.names.computeIfAbsent(DataNodeRef.fromTag(one.getCompound(NODE)), c -> new HashMap<>())
                    .put(DataNodeRef.fromTag(one.getCompound(TO)), new Named(one.getString(NAME_TEXT), one.getBoolean(NAME_AUTO)));
        }
        for (Tag t : tag.getList(TAGGED, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            store.tagged.put(DataNodeRef.fromTag(one.getCompound(NODE)), one.getString(NAME_TEXT));
        }
        return store;
    }
}

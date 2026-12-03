// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.fitting.mount;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

import org.jetbrains.annotations.Nullable;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.control.data.DataLinkStore;
import io.github.soundgoodizerfan.feedback.control.data.DataNodeRef;
import io.github.soundgoodizerfan.feedback.net.InstrumentSyncPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Every mounted instrument of a dimension, saved with the level and mirrored to the clients watching its chunk. Kept beside the
 * world rather than in a block entity, so that any block face can carry one. Nothing here ticks per block: only instruments that
 * ask for samples are visited each tick, and every mount's host is checked once every {@link #CHECK_TICKS}.
 */
public final class InstrumentStore extends SavedData {

    private static final String NAME = "feedback_instruments", LIST = "Mounts", POS = "Pos", FACE = "Face", FRONT = "Front",
            HOST = "Host", ITEM = "Item";

    /** How often every loaded mount's host block is checked, ticks. */
    private static final int CHECK_TICKS = 10;

    private final Map<DataNodeRef, Mount> mounts = new HashMap<>();
    private final Map<Long, Set<Mount>> byChunk = new HashMap<>();
    /** The mounts whose instrument asks for samples, and every mount that hears world events. */
    private final Set<Mount> sampled = new LinkedHashSet<>();
    private final Set<Mount> listeners = new LinkedHashSet<>();

    /** The client's mirror, filled by {@link InstrumentSyncPayload}; one level at a time on a client. */
    private static final InstrumentStore CLIENT = new InstrumentStore();

    private ServerLevel server;

    private static InstrumentStore of(ServerLevel level) {
        InstrumentStore store = level.getDataStorage().computeIfAbsent(
                new Factory<>(InstrumentStore::new, (tag, registries) -> load(level, tag, registries)), NAME);
        store.server = level;
        return store;
    }

    /** The mount on {@code face} of {@code pos}, or null. Never loads a chunk. */
    @Nullable
    public static Mount get(Level level, BlockPos pos, Direction face) {
        if (level == null || face == null)
            return null;
        InstrumentStore store = level instanceof ServerLevel s ? of(s) : CLIENT;
        if (store.mounts.isEmpty())
            return null;
        Mount mount = store.mounts.get(new DataNodeRef(pos, face));
        if (mount != null && store == CLIENT)
            mount.level = level;
        return mount;
    }

    /** Every instrument on {@code pos}. */
    public static List<Mount> on(Level level, BlockPos pos) {
        List<Mount> out = new ArrayList<>();
        for (Direction face : Direction.values()) {
            Mount mount = get(level, pos, face);
            if (mount != null)
                out.add(mount);
        }
        return out;
    }

    /** The positions that carry a mount inside the box, bounds included. */
    public static List<BlockPos> within(ServerLevel level, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        List<BlockPos> out = new ArrayList<>();
        for (Mount mount : of(level).mounts.values()) {
            BlockPos p = mount.pos();
            if (p.getX() >= minX && p.getX() <= maxX && p.getY() >= minY && p.getY() <= maxY && p.getZ() >= minZ && p.getZ() <= maxZ)
                out.add(p);
        }
        return out;
    }

    /** Leaves one of {@code stack} on the face. The caller has checked that the face is free. */
    public static Mount mount(ServerLevel level, BlockPos pos, Direction face, ItemStack stack, Direction front) {
        InstrumentStore store = of(level);
        Mount mount = new Mount(level, pos, face, stack.copyWithCount(1), front, null);
        mount.host = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        store.add(mount);
        store.changed(level, new ChunkPos(pos));
        Feedback.LOGGER.debug("instrument: {} mounted on {} {} of {}", mount.stack().getItem(), pos.toShortString(), face, mount.host);
        return mount;
    }

    /** Takes the instrument off the face and returns it, its wires forgotten; empty if there was none. */
    public static ItemStack remove(ServerLevel level, BlockPos pos, Direction face) {
        InstrumentStore store = of(level);
        Mount mount = store.mounts.get(new DataNodeRef(pos, face));
        if (mount == null)
            return ItemStack.EMPTY;
        Feedback.LOGGER.debug("instrument: {} off {} {}", mount.stack().getItem(), pos.toShortString(), face);
        mount.unlinkAll();
        store.drop(mount);
        store.changed(level, new ChunkPos(pos));
        return mount.getPickItem();
    }

    /** Pops every instrument on {@code pos} off as items: the block is gone. */
    public static void dropAll(ServerLevel level, BlockPos pos) {
        for (Direction face : Direction.values()) {
            ItemStack stack = remove(level, pos, face);
            if (!stack.isEmpty())
                Block.popResource(level, pos, stack);
        }
    }

    /** A mount's stack changed (its mode): saved and sent again. */
    public static void touched(Mount mount) {
        if (mount.stored && mount.level instanceof ServerLevel level)
            of(level).changed(level, new ChunkPos(mount.pos()));
    }

    /** Runs {@code action} on every loaded mount that hears world events. */
    public static void listening(ServerLevel level, BiConsumer<Mount, Listener> action) {
        InstrumentStore store = of(level);
        if (store.listeners.isEmpty())
            return;
        for (Mount mount : store.listeners)
            if (level.isLoaded(mount.pos()))
                action.accept(mount, (Listener) mount.instrument());
    }

    static void tick(ServerLevel level) {
        InstrumentStore store = of(level);
        if (store.mounts.isEmpty())
            return;
        long now = level.getGameTime();
        if (now % CHECK_TICKS == 0) {
            List<Mount> gone = null;
            for (Mount mount : store.mounts.values())
                if (level.isLoaded(mount.pos())
                        && !BuiltInRegistries.BLOCK.getKey(level.getBlockState(mount.pos()).getBlock()).equals(mount.host)) {
                    if (gone == null)
                        gone = new ArrayList<>();
                    gone.add(mount);
                }
            if (gone != null)
                for (Mount mount : gone) {
                    ItemStack stack = remove(level, mount.pos(), mount.face());
                    if (!stack.isEmpty())
                        Block.popResource(level, mount.pos(), stack);
                }
        }
        for (Mount mount : store.sampled)
            if (now % mount.instrument().samplePeriod() == 0 && level.isLoaded(mount.pos()))
                mount.instrument().sample(mount);
    }

    /**
     * Blocks are about to be carried from {@code from} to {@code to} (a Lift, a joint, a weld): their instruments go with them,
     * turned as the blocks are. {@code moves} maps each old position to its new one.
     */
    public static void moved(ServerLevel from, ServerLevel to, Map<BlockPos, BlockPos> moves, Rotation rotation) {
        InstrumentStore source = of(from);
        if (source.mounts.isEmpty())
            return;
        List<Mount> carried = new ArrayList<>();
        for (Mount mount : source.mounts.values())
            if (moves.containsKey(mount.pos()))
                carried.add(mount);
        if (carried.isEmpty())
            return;
        Feedback.LOGGER.debug("instrument: carrying {} mounts from {} to {}", carried.size(), from.dimension().location(), to.dimension().location());
        Set<ChunkPos> touched = new LinkedHashSet<>();
        for (Mount mount : carried) {
            source.drop(mount);
            touched.add(new ChunkPos(mount.pos()));
        }
        for (ChunkPos chunk : touched)
            source.changed(from, chunk);
        InstrumentStore target = of(to);
        touched.clear();
        for (Mount old : carried) {
            BlockPos pos = moves.get(old.pos());
            Mount mount = new Mount(to, pos, rotation.rotate(old.face()), old.stack(), rotation.rotate(old.front()), null);
            mount.host = old.host;
            target.add(mount);
            touched.add(new ChunkPos(pos));
        }
        for (ChunkPos chunk : touched)
            target.changed(to, chunk);
    }

    private void add(Mount mount) {
        mount.stored = true;
        mounts.put(mount.getNodeRef(), mount);
        byChunk.computeIfAbsent(new ChunkPos(mount.pos()).toLong(), c -> new LinkedHashSet<>()).add(mount);
        if (mount.instrument().samplePeriod() > 0)
            sampled.add(mount);
        if (mount.instrument() instanceof Listener)
            listeners.add(mount);
    }

    private void drop(Mount mount) {
        mount.stored = false;
        mounts.remove(mount.getNodeRef());
        long key = new ChunkPos(mount.pos()).toLong();
        Set<Mount> chunk = byChunk.get(key);
        if (chunk != null) {
            chunk.remove(mount);
            if (chunk.isEmpty())
                byChunk.remove(key);
        }
        sampled.remove(mount);
        listeners.remove(mount);
    }

    private void changed(ServerLevel level, ChunkPos chunk) {
        setDirty();
        DataLinkStore.touch();
        PacketDistributor.sendToPlayersTrackingChunk(level, chunk, payload(chunk));
    }

    private InstrumentSyncPayload payload(ChunkPos chunk) {
        List<InstrumentSyncPayload.Entry> entries = new ArrayList<>();
        for (Mount mount : byChunk.getOrDefault(chunk.toLong(), Set.of()))
            entries.add(new InstrumentSyncPayload.Entry(mount.pos(), mount.face(), mount.front(), mount.stack()));
        return new InstrumentSyncPayload(chunk.toLong(), entries);
    }

    static void sendChunk(ServerPlayer player, ServerLevel level, ChunkPos chunk) {
        InstrumentStore store = of(level);
        if (store.byChunk.containsKey(chunk.toLong()))
            PacketDistributor.sendToPlayer(player, store.payload(chunk));
    }

    // --- client mirror -----------------------------------------------------------------------------

    /** Client: a chunk's instruments as the server last said. */
    public static void receive(Level level, InstrumentSyncPayload payload) {
        forgetClientChunk(new ChunkPos(payload.chunk()));
        for (InstrumentSyncPayload.Entry entry : payload.entries())
            if (entry.stack().getItem() instanceof Mountable)
                CLIENT.add(new Mount(level, entry.pos(), entry.face(), entry.stack(), entry.front(), null));
        DataLinkStore.touch();
    }

    public static void forgetClientChunk(ChunkPos chunk) {
        for (Mount mount : List.copyOf(CLIENT.byChunk.getOrDefault(chunk.toLong(), Set.of())))
            CLIENT.drop(mount);
    }

    public static void clearClient() {
        CLIENT.mounts.clear();
        CLIENT.byChunk.clear();
        CLIENT.sampled.clear();
        CLIENT.listeners.clear();
    }

    /** Client: every mounted instrument it knows of, for drawing; each given the level to read blocks from. */
    public static Iterable<Mount> clientMounts(Level level) {
        for (Mount mount : CLIENT.mounts.values())
            mount.level = level;
        return CLIENT.mounts.values();
    }

    // --- persistence -------------------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Mount mount : mounts.values()) {
            CompoundTag one = new CompoundTag();
            one.putLong(POS, mount.pos().asLong());
            one.putInt(FACE, mount.face().get3DDataValue());
            one.putInt(FRONT, mount.front().get3DDataValue());
            one.putString(HOST, mount.host.toString());
            one.put(ITEM, mount.stack().save(registries));
            list.add(one);
        }
        tag.put(LIST, list);
        return tag;
    }

    private static InstrumentStore load(ServerLevel level, CompoundTag tag, HolderLookup.Provider registries) {
        InstrumentStore store = new InstrumentStore();
        for (Tag t : tag.getList(LIST, Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) t;
            ItemStack stack = ItemStack.parseOptional(registries, one.getCompound(ITEM));
            if (!(stack.getItem() instanceof Mountable)) {
                if (!stack.isEmpty())
                    Feedback.LOGGER.warn("instrument: {} can no longer be mounted; forgotten", stack);
                continue;
            }
            Mount mount = new Mount(level, BlockPos.of(one.getLong(POS)), Direction.from3DDataValue(one.getInt(FACE)), stack,
                    Direction.from3DDataValue(one.getInt(FRONT)), null);
            mount.host = ResourceLocation.parse(one.getString(HOST));
            store.add(mount);
        }
        return store;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import io.github.soundgoodizerfan.feedback.Feedback;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Welds, Create's Super Glue as a design: two corners make a box, everything in it is one weld group, and a joint whose
 * front is welded moves that group alone (touching members only). An unwelded front keeps the gather of everything touching.
 *
 * <p>A voxel's group is stored in its cell ({@code MicroCellBlockEntity#weld}), a full block's here by position and
 * carried along by {@code SubLevelAssemblyMixin}. Stored ids are never rewritten: joining or removing a group points
 * its id at another (0 is none) in one table, read through {@link #find}. Server only.
 */
@EventBusSubscriber(modid = Feedback.MOD_ID)
public final class Welds {

    private static final int N = MicroCellBlockEntity.N;
    /** Longest side of one weld box, in voxels: 32 blocks. */
    private static final int MAX_SIDE = 32 * N;
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.2f, 0.9f, 0.8f), 0.5f);
    private static final int SHOW_RADIUS = 8;

    private Welds() {
    }

    /** One level's full-block welds; the overworld's also holds the id table, so ids mean the same everywhere. */
    private static final class Data extends SavedData {
        final Long2IntOpenHashMap blocks = new Long2IntOpenHashMap();
        final Int2IntOpenHashMap joined = new Int2IntOpenHashMap();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            long[] at = tag.getLongArray("At");
            int[] ids = tag.getIntArray("Ids"), from = tag.getIntArray("From"), to = tag.getIntArray("To");
            for (int i = 0; i < Math.min(at.length, ids.length); i++)
                data.blocks.put(at[i], ids[i]);
            for (int i = 0; i < Math.min(from.length, to.length); i++)
                data.joined.put(from[i], to[i]);
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            long[] at = blocks.keySet().toLongArray();
            int[] ids = new int[at.length];
            for (int i = 0; i < at.length; i++)
                ids[i] = blocks.get(at[i]);
            int[] from = joined.keySet().toIntArray(), to = new int[from.length];
            for (int i = 0; i < from.length; i++)
                to[i] = joined.get(from[i]);
            tag.putLongArray("At", at);
            tag.putIntArray("Ids", ids);
            tag.putIntArray("From", from);
            tag.putIntArray("To", to);
            return tag;
        }
    }

    private static Data data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load), "feedback_welds");
    }

    /** The group a stored id stands for now; 0 is none. */
    private static int find(ServerLevel level, int id) {
        // Negative ids are full-size parts (BigParts), never weld groups.
        if (id < 0)
            return 0;
        Int2IntOpenHashMap joined = data(level.getServer().overworld()).joined;
        while (id != 0 && joined.containsKey(id))
            id = joined.get(id);
        return id;
    }

    private static void point(ServerLevel level, int id, int to) {
        Data table = data(level.getServer().overworld());
        table.joined.put(id, to);
        table.setDirty();
    }

    /** The weld group of the voxel at voxel coordinates {@code v}; 0 if unwelded or empty. */
    public static int voxel(ServerLevel level, BlockPos v) {
        if (!(level.getBlockEntity(MicroPlacer.cellOf(v.getX(), v.getY(), v.getZ())) instanceof MicroCellBlockEntity cell))
            return 0;
        int i = index(v);
        return cell.get(i) == null ? 0 : find(level, cell.weld(i));
    }

    /** The weld group of the full block at {@code pos}; for a cell, of its first welded voxel. 0 if unwelded. */
    public static int block(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MicroCellBlockEntity cell) {
            for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++) {
                int g = cell.get(i) == null ? 0 : find(level, cell.weld(i));
                if (g != 0)
                    return g;
            }
            return 0;
        }
        return level.getBlockState(pos).isAir() ? 0 : find(level, data(level).blocks.get(pos.asLong()));
    }

    /**
     * The full blocks of {@code front}'s group touching it face to face (it included), never {@code a} nor {@code b};
     * null if there are more than {@code max}.
     */
    public static List<BlockPos> connected(ServerLevel level, BlockPos front, BlockPos a, BlockPos b, int max) {
        int group = block(level, front);
        Set<BlockPos> found = new LinkedHashSet<>(List.of(front));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(found);
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (var d : net.minecraft.core.Direction.values()) {
                BlockPos n = p.relative(d);
                if (n.equals(a) || n.equals(b) || found.contains(n) || block(level, n) != group)
                    continue;
                if (found.size() >= max)
                    return null;
                found.add(n);
                queue.add(n);
            }
        }
        return new ArrayList<>(found);
    }

    /**
     * {@code seeds} and every full block or cell glued to one of them by a weld group, touching or not (a box weld spans
     * gaps). Never {@code never}; null if there are more than {@code max}.
     */
    public static List<BlockPos> expand(ServerLevel level, java.util.Collection<BlockPos> seeds, Set<BlockPos> never, int max) {
        Set<BlockPos> found = new LinkedHashSet<>(seeds);
        Set<Integer> groups = new java.util.HashSet<>();
        BlockPos lo = null, hi = null;
        for (BlockPos p : seeds) {
            int g = block(level, p);
            if (g == 0)
                continue;
            groups.add(g);
            lo = lo == null ? p : BlockPos.min(lo, p);
            hi = hi == null ? p : BlockPos.max(hi, p);
        }
        if (groups.isEmpty())
            return new ArrayList<>(found);
        for (Long2IntMap.Entry e : data(level).blocks.long2IntEntrySet()) {
            BlockPos p = BlockPos.of(e.getLongKey());
            if (groups.contains(find(level, e.getIntValue())) && !never.contains(p) && !level.getBlockState(p).isAir())
                found.add(p);
        }
        // Cells keep their weld ids inside: look through the span one weld box can reach.
        int reach = MAX_SIDE / N;
        for (BlockPos mutable : BlockPos.betweenClosed(lo.offset(-reach, -reach, -reach), hi.offset(reach, reach, reach))) {
            if (!(level.getBlockEntity(mutable) instanceof MicroCellBlockEntity cell) || never.contains(mutable))
                continue;
            for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++)
                if (cell.get(i) != null && groups.contains(find(level, cell.weld(i)))) {
                    found.add(mutable.immutable());
                    break;
                }
        }
        return found.size() > max ? null : new ArrayList<>(found);
    }

    /**
     * Welds everything in the box between voxel coordinates {@code a} and {@code b}, joining any group already in it.
     * Returns how many voxels and full blocks the box held, or -1 if it is too long.
     */
    public static int weld(ServerLevel level, BlockPos a, BlockPos b) {
        BlockPos lo = BlockPos.min(a, b), hi = BlockPos.max(a, b);
        if (hi.getX() - lo.getX() >= MAX_SIDE || hi.getY() - lo.getY() >= MAX_SIDE || hi.getZ() - lo.getZ() >= MAX_SIDE)
            return -1;
        Data data = data(level);
        int group = 0, count = 0;
        Set<Integer> others = new LinkedHashSet<>();
        List<Runnable> writes = new ArrayList<>();
        int[] id = new int[1];
        for (BlockPos mutable : BlockPos.betweenClosed(MicroPlacer.cellOf(lo.getX(), lo.getY(), lo.getZ()), MicroPlacer.cellOf(hi.getX(), hi.getY(), hi.getZ()))) {
            BlockPos p = mutable.immutable();
            if (level.getBlockEntity(p) instanceof MicroCellBlockEntity cell) {
                boolean any = false;
                for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++) {
                    BlockPos v = voxelAt(p, i);
                    if (cell.get(i) == null || v.getX() < lo.getX() || v.getY() < lo.getY() || v.getZ() < lo.getZ()
                            || v.getX() > hi.getX() || v.getY() > hi.getY() || v.getZ() > hi.getZ())
                        continue;
                    others.add(find(level, cell.weld(i)));
                    int index = i;
                    writes.add(() -> cell.setWeld(index, id[0]));
                    any = true;
                    count++;
                }
                if (any)
                    writes.add(cell::commit);
            } else if (!level.getBlockState(p).isAir()) {
                others.add(find(level, data.blocks.get(p.asLong())));
                writes.add(() -> data.blocks.put(p.asLong(), id[0]));
                count++;
            }
        }
        if (count == 0)
            return 0;
        others.remove(0);
        for (int other : others) {
            if (group == 0)
                group = other;
            else
                point(level, other, group);
        }
        while (group == 0 || (others.isEmpty() && data(level.getServer().overworld()).joined.containsKey(group)))
            group = ThreadLocalRandom.current().nextInt();
        id[0] = group;
        writes.forEach(Runnable::run);
        data.setDirty();
        return count;
    }

    /** Dissolves the group holding voxel {@code v}, or the full block it lies in; false when nothing there is welded. */
    public static boolean cutAt(ServerLevel level, BlockPos v) {
        BlockPos p = MicroPlacer.cellOf(v.getX(), v.getY(), v.getZ());
        int group = level.getBlockEntity(p) instanceof MicroCellBlockEntity ? voxel(level, v) : block(level, p);
        cut(level, group);
        return group != 0;
    }

    /** Dissolves a whole group. */
    public static void cut(ServerLevel level, int group) {
        if (group != 0)
            point(level, group, 0);
    }

    /** Called before Sable moves blocks: full-block welds go where their blocks go. */
    public static void moved(ServerLevel level, SubLevelAssemblyHelper.AssemblyTransform transform, Iterable<BlockPos> blocks) {
        Data from = data(level), to = data(transform.getLevel());
        Long2IntOpenHashMap taken = new Long2IntOpenHashMap();
        for (BlockPos p : blocks) {
            int id = from.blocks.remove(p.asLong());
            if (id != 0)
                taken.put(transform.apply(p).asLong(), id);
        }
        if (taken.isEmpty())
            return;
        for (Long2IntMap.Entry e : taken.long2IntEntrySet())
            to.blocks.put(e.getLongKey(), e.getIntValue());
        from.setDirty();
        to.setDirty();
    }

    /** Dust at the corners of every welded voxel and full block near {@code player}. */
    // shortcut: particles, not a drawn outline; sync the groups and render lines if they are hard to read.
    public static void show(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos centre = player.pick(6, 1f, false) instanceof net.minecraft.world.phys.BlockHitResult hit
                ? hit.getBlockPos() : player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-SHOW_RADIUS, -SHOW_RADIUS, -SHOW_RADIUS),
                centre.offset(SHOW_RADIUS, SHOW_RADIUS, SHOW_RADIUS))) {
            if (level.getBlockEntity(p) instanceof MicroCellBlockEntity cell) {
                for (int i = 0; i < MicroCellBlockEntity.VOXELS; i++)
                    if (cell.get(i) != null && find(level, cell.weld(i)) != 0) {
                        BlockPos v = voxelAt(p, i);
                        dust(player, (v.getX() + 0.5) / N, (v.getY() + 0.5) / N, (v.getZ() + 0.5) / N, 0.6 / N);
                    }
            } else if (data(level).blocks.containsKey(p.asLong()) && block(level, p) != 0)
                dust(player, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 0.52);
        }
    }

    private static void dust(ServerPlayer player, double x, double y, double z, double half) {
        for (int c = 0; c < 8; c++)
            player.serverLevel().sendParticles(player, DUST, false, x + ((c & 1) == 0 ? -half : half),
                    y + ((c & 2) == 0 ? -half : half), z + ((c & 4) == 0 ? -half : half), 1, 0, 0, 0, 0);
    }

    private static BlockPos voxelAt(BlockPos cell, int index) {
        for (int x = 0; x < N; x++)
            for (int y = 0; y < N; y++)
                for (int z = 0; z < N; z++)
                    if (MicroCellBlockEntity.index(x, y, z) == index)
                        return new BlockPos(cell.getX() * N + x, cell.getY() * N + y, cell.getZ() * N + z);
        throw new IllegalArgumentException("voxel " + index);
    }

    private static int index(BlockPos v) {
        return MicroCellBlockEntity.index(Math.floorMod(v.getX(), N), Math.floorMod(v.getY(), N), Math.floorMod(v.getZ(), N));
    }

    /** A block broken or newly placed has no weld; a move does not fire these. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void broken(BlockEvent.BreakEvent event) {
        forget(event.getLevel(), event.getPos());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        forget(event.getLevel(), event.getPos());
    }

    // shortcut: a welded block destroyed by an explosion or piston leaves its entry until something is placed there by hand.
    private static void forget(net.minecraft.world.level.LevelAccessor access, BlockPos pos) {
        if (access instanceof Level level && level instanceof ServerLevel server && data(server).blocks.remove(pos.asLong()) != 0)
            data(server).setDirty();
    }
}

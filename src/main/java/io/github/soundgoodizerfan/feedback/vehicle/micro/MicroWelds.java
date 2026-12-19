// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.vehicle.micro;

import io.github.soundgoodizerfan.feedback.machine.bearing.JointPart;
import io.github.soundgoodizerfan.feedback.machine.bearing.RotaryBearingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.GlobalPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Welds: which motes are one piece. Every voxel carries a weld group (an int, {@link MicroCellBlockEntity#weld});
 * two voxels touching face to face are one piece only if their groups are equal. A mote placed against another
 * joins that one's group, a mote placed against a block or the air starts its own, and the Weld Tool joins two
 * groups or cuts one in two. 0 is a voxel from before welds were remembered: it is welded to every voxel it
 * touches, so old builds work as they did until their welds are cut.
 *
 * <p>A joint moves the voxels welded in front of it ({@link #moving}), which is also what hovering one shows.
 * Pure voxel-coordinate reading, so the client can ask the same question the server answers when it assembles.
 */
public final class MicroWelds {

    private static final int N = MicroCellBlockEntity.N;
    /** Most voxels one weld group is followed across: the same ceiling a joint's moving part has. */
    public static final int MAX = 4096;

    private MicroWelds() {
    }

    /** A fresh weld group. */
    public static int newId() {
        return java.util.concurrent.ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE);
    }

    /** True if two touching voxels in these weld groups are one piece. */
    public static boolean connects(int a, int b) {
        return a == 0 || b == 0 || a == b;
    }

    @Nullable
    private static MicroCellBlockEntity cellAt(Level level, BlockPos v) {
        BlockPos c = MicroPlacer.cellOf(v.getX(), v.getY(), v.getZ());
        return level.hasChunkAt(c) && level.getBlockEntity(c) instanceof MicroCellBlockEntity cell ? cell : null;
    }

    private static int indexOf(BlockPos v) {
        return MicroCellBlockEntity.index(Math.floorMod(v.getX(), N), Math.floorMod(v.getY(), N), Math.floorMod(v.getZ(), N));
    }

    /** The weld group of the voxel at voxel coordinates {@code v}, or -1 if there is none. */
    public static int weldAt(Level level, BlockPos v) {
        MicroCellBlockEntity cell = cellAt(level, v);
        return cell == null || cell.get(indexOf(v)) == null ? -1 : cell.weld(indexOf(v));
    }

    @Nullable
    public static BlockState stateAt(Level level, BlockPos v) {
        MicroCellBlockEntity cell = cellAt(level, v);
        return cell == null ? null : cell.get(indexOf(v));
    }

    /** The voxel coordinates of voxel {@code index} of the cell at {@code cell}. */
    public static BlockPos voxel(BlockPos cell, int index) {
        return new BlockPos(cell.getX() * N + (index & 3), cell.getY() * N + (index >> 2 & 3), cell.getZ() * N + (index >> 4));
    }

    /** The voxels welded to {@code start} through face contact (it included), never into {@code blocked}; empty if {@code start} holds none. */
    public static Set<BlockPos> component(Level level, BlockPos start, Set<BlockPos> blocked, int cap) {
        Set<BlockPos> out = new LinkedHashSet<>();
        if (weldAt(level, start) < 0 || blocked.contains(start))
            return out;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        out.add(start);
        queue.add(start);
        while (!queue.isEmpty() && out.size() < cap) {
            BlockPos v = queue.poll();
            int wv = weldAt(level, v);
            for (Direction d : Direction.values()) {
                BlockPos n = v.relative(d);
                if (out.contains(n) || blocked.contains(n))
                    continue;
                int wn = weldAt(level, n);
                if (wn < 0 || !connects(wv, wn))
                    continue;
                out.add(n);
                queue.add(n);
            }
        }
        return out;
    }

    /** True if joint voxel {@code n} has its front on voxel {@code v}: its base is behind it, so the moving part never takes it. */
    public static boolean facesInto(Level level, BlockPos n, BlockPos v) {
        BlockState s = stateAt(level, n);
        return s != null && s.getBlock() instanceof JointPart && s.hasProperty(RotaryBearingBlock.FACING)
                && n.relative(s.getValue(RotaryBearingBlock.FACING)).equals(v);
    }

    /**
     * The voxels the joint at {@code joint} facing {@code f} would move if assembled now: the welded part in
     * front of it, never the joint nor its base, never a joint facing into it (the base keeps priority).
     * Mirrors the search {@code MicroBearings} makes when it assembles.
     */
    public static Set<BlockPos> moving(Level level, BlockPos joint, Direction f) {
        BlockPos front = joint.relative(f), host = joint.relative(f.getOpposite());
        Set<BlockPos> out = new LinkedHashSet<>();
        if (weldAt(level, front) < 0)
            return out;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        out.add(front);
        queue.add(front);
        while (!queue.isEmpty() && out.size() < MAX) {
            BlockPos v = queue.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = v.relative(d);
                if (n.equals(joint) || n.equals(host) || out.contains(n) || weldAt(level, n) < 0 || facesInto(level, n, v))
                    continue;
                if (!connects(weldAt(level, v), weldAt(level, n)))
                    continue;
                out.add(n);
                queue.add(n);
            }
        }
        return out;
    }

    // --- the Weld Tool -------------------------------------------------------------------------

    private record Pending(GlobalPos cell, int index) {
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    /** The Weld Tool used on voxel {@code index} of {@code cell}: the first click picks a mote, the second a mote touching it. */
    public static void use(Player player, MicroCellBlockEntity cell, int index) {
        if (!(cell.getLevel() instanceof ServerLevel level) || cell.get(index) == null)
            return;
        GlobalPos here = GlobalPos.of(level.dimension(), cell.getBlockPos());
        Pending first = PENDING.remove(player.getUUID());
        if (first == null) {
            PENDING.put(player.getUUID(), new Pending(here, index));
            player.displayClientMessage(Component.translatable("message.feedback.weld.first"), true);
            return;
        }
        if (first.cell().dimension() != level.dimension() || !level.hasChunkAt(first.cell().pos())) {
            player.displayClientMessage(Component.translatable("message.feedback.weld.pick"), true);
            return;
        }
        BlockPos a = voxel(first.cell().pos(), first.index()), b = voxel(cell.getBlockPos(), index);
        if (a.equals(b)) {
            player.displayClientMessage(Component.translatable("message.feedback.weld.pick"), true);
            return;
        }
        if (a.distManhattan(b) != 1) {
            player.displayClientMessage(Component.translatable("message.feedback.weld.not_touching"), true);
            return;
        }
        if (weldAt(level, a) < 0 || weldAt(level, b) < 0) {
            player.displayClientMessage(Component.translatable("message.feedback.weld.pick"), true);
            return;
        }
        weldOrCut(level, player, a, b);
    }

    private static void weldOrCut(ServerLevel level, Player player, BlockPos a, BlockPos b) {
        Set<BlockPos> ofA = component(level, a, Set.of(), MAX), ofB = component(level, b, Set.of(), MAX);
        if (ofA.size() >= MAX || ofB.size() >= MAX) {
            player.displayClientMessage(Component.translatable("message.feedback.weld.too_big"), true);
            return;
        }
        if (!connects(weldAt(level, a), weldAt(level, b))) {
            // Two pieces: one group now. Wild (0) voxels in either become explicit, so nothing stays welded by default.
            Set<BlockPos> all = new HashSet<>(ofA);
            all.addAll(ofB);
            label(level, all, newId());
            player.displayClientMessage(Component.translatable("message.feedback.weld.welded", all.size()), true);
            return;
        }
        // One piece: cut between the two. B's side (what reaches B without going through A) is split off.
        Set<BlockPos> bSide = component(level, b, Set.of(a), MAX);
        Set<BlockPos> aSide = new HashSet<>(ofA);
        aSide.removeAll(bSide);
        label(level, aSide, newId());
        label(level, bSide, newId());
        player.displayClientMessage(Component.translatable("message.feedback.weld.cut", aSide.size(), bSide.size()), true);
    }

    private static void label(ServerLevel level, Set<BlockPos> voxels, int id) {
        for (BlockPos v : voxels) {
            MicroCellBlockEntity cell = cellAt(level, v);
            if (cell != null)
                cell.setWeld(indexOf(v), id);
        }
    }
}

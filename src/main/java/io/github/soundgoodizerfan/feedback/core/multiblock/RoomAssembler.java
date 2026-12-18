// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Room mode: the sealed room round a body, any outline. Box mode needs an empty box; a room holds things (a reactor stands in its
 * containment), so this floods the air from the start cells and tests every solid cell the air touches with the caller's
 * {@link BoxAssembler.WallTest}. Cells the caller {@code ignore}s (the body inside) are neither wall nor hole. A room is sealed when the
 * flood stops inside {@code maxAir} cells and every cell it touches passes: a hole or a flood that runs on is a flaw, and the
 * result still lists the air and walls found, so the machine can run as an unsealed one. Never refused.
 * <p>
 * Cost: up to {@code maxAir} air cells and their six neighbours read per scan; callers scan on a slow timer.
 */
public final class RoomAssembler {

    /** How far from its origin a room fill reaches before the room counts as open (blocks): the cold room's and a fire's. */
    public static final int ROOM_RADIUS = 7;


    private static final int MAX_FLAWS = 8;

    /** A wall cell, the direction pointing out of the room through it, and what the test made of it. */
    public record Wall<W>(BlockPos pos, Direction out, W figure) {
    }

    public record Result<W>(boolean sealed, List<BlockPos> air, List<Wall<W>> walls, List<Structure.Flaw> flaws) {
    }

    private RoomAssembler() {
    }

    public static <W> Result<W> scan(Level level, Collection<BlockPos> starts, int maxAir, BoxAssembler.WallTest<W> test,
                                     Predicate<BlockPos> ignore) {
        return scan(level, starts, maxAir, test, ignore, (l, p) -> l.getBlockState(p).isAir());
    }

    /** As above, with the caller deciding which cells are room: {@code inside} replaces the air test (a cell with no collision, say). */
    public static <W> Result<W> scan(Level level, Collection<BlockPos> starts, int maxAir, BoxAssembler.WallTest<W> test,
                                     Predicate<BlockPos> ignore, java.util.function.BiPredicate<Level, BlockPos> inside) {
        Set<BlockPos> air = new HashSet<>();
        Set<BlockPos> tested = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<Wall<W>> walls = new ArrayList<>();
        List<Structure.Flaw> flaws = new ArrayList<>();
        boolean sealed = true;
        for (BlockPos s : starts)
            if (level.isLoaded(s) && inside.test(level, s) && air.add(s))
                queue.add(s);
        if (queue.isEmpty())
            return new Result<>(false, List.of(), List.of(), List.of(new Structure.Flaw(null, "no room")));
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            if (air.size() > maxAir) {
                sealed = false;
                flaws.add(new Structure.Flaw(at, "open: the room runs on past " + maxAir + " blocks"));
                break;
            }
            for (Direction d : Direction.values()) {
                BlockPos n = at.relative(d);
                if (air.contains(n) || ignore.test(n) || !tested.add(n))
                    continue;
                if (!level.isLoaded(n)) {
                    sealed = false;
                    if (flaws.size() < MAX_FLAWS)
                        flaws.add(new Structure.Flaw(n, "not loaded"));
                    continue;
                }
                if (inside.test(level, n)) {
                    tested.remove(n);
                    air.add(n);
                    queue.add(n);
                    continue;
                }
                W w = test.test(level, n, level.getBlockState(n));
                if (w == null) {
                    sealed = false;
                    if (flaws.size() < MAX_FLAWS)
                        flaws.add(new Structure.Flaw(n.immutable(), "not a wall"));
                } else {
                    walls.add(new Wall<>(n.immutable(), d, w));
                }
            }
        }
        return new Result<>(sealed, new ArrayList<>(air), walls, flaws);
    }

    /** What a flood makes of the cell across a face. */
    public enum Face {
        /** Beyond the bounds or unloaded: counted at every face that meets it, never entered. */
        OUT,
        /** Holds the room in: counted at every face that meets it. */
        WALL,
        /** A room cell that leaks (sky above it): counted once, never entered. */
        HOLE,
        /** A room cell: entered once. */
        ROOM
    }

    @FunctionalInterface
    public interface Probe {
        Face face(Level level, BlockPos from, BlockPos across);
    }

    @FunctionalInterface
    public interface FaceVisitor {
        /** Called per face for OUT and WALL, once per cell for HOLE and ROOM (the first face that reaches it). */
        void visit(BlockPos from, BlockPos across, Face kind);
    }

    /**
     * Face mode: floods outward from {@code origin} (not itself counted) by the probe, telling the visitor of every face it meets, so a
     * caller can sum a leak per wall face and per opening. A gap never stops the flood and never un-forms the room: the caller reads
     * the openings as it likes. Returns the room cells as packed longs.
     */
    public static it.unimi.dsi.fastutil.longs.LongOpenHashSet flood(Level level, BlockPos origin, Probe probe, FaceVisitor visitor) {
        var interior = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        var seen = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        for (BlockPos cell = queue.poll(); cell != null; cell = queue.poll())
            for (Direction d : Direction.values()) {
                BlockPos n = cell.relative(d);
                if (n.equals(origin))
                    continue;
                Face k = probe.face(level, cell, n);
                if ((k == Face.ROOM || k == Face.HOLE) && !seen.add(n.asLong()))
                    continue;
                visitor.visit(cell, n, k);
                if (k == Face.ROOM) {
                    interior.add(n.asLong());
                    queue.add(n.immutable());
                }
            }
        return interior;
    }
}

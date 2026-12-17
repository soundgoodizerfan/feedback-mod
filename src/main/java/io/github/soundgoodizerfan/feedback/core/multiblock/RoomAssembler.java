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
        Set<BlockPos> air = new HashSet<>();
        Set<BlockPos> tested = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<Wall<W>> walls = new ArrayList<>();
        List<Structure.Flaw> flaws = new ArrayList<>();
        boolean sealed = true;
        for (BlockPos s : starts)
            if (level.isLoaded(s) && level.getBlockState(s).isAir() && air.add(s))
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
                if (level.getBlockState(n).isAir()) {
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
}

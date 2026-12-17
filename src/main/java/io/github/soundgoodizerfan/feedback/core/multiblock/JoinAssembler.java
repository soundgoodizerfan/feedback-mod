// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Join mode: blocks of one kind ({@link Joinable#join()} instances equal) that touch become one
 * {@link JoinedStructure}, but only as a full cuboid (Create's tank rule), so footprint and height
 * stay readable. {@link #group} floods the touching blocks; {@link #cuboids} cuts the group into
 * cuboids, greedily from the lowest, north-west block: along x, then z, then y, each step only
 * while the whole row or layer is present and the cap holds. What does not complete a cuboid stays
 * a smaller one (down to a single block), never refused.
 */
final class JoinAssembler {

    private JoinAssembler() {
    }

    /** Every block of the seed's kind connected to it across the rule's joining faces. */
    static List<Joinable> group(Joinable seed, Function<BlockPos, Joinable> partAt) {
        JoinRule rule = seed.join();
        List<Joinable> out = new ArrayList<>();
        Map<Joinable, Boolean> seen = new HashMap<>();
        ArrayDeque<Joinable> queue = new ArrayDeque<>();
        seen.put(seed, true);
        queue.add(seed);
        while (!queue.isEmpty()) {
            Joinable at = queue.poll();
            out.add(at);
            for (Direction d : Direction.values()) {
                if (rule.horizontalOnly && d.getAxis().isVertical())
                    continue;
                Joinable n = partAt.apply(at.pos().relative(d));
                if (n != null && n.join() == rule && seen.put(n, true) == null)
                    queue.add(n);
            }
        }
        return out;
    }

    static List<List<Joinable>> cuboids(List<Joinable> group, JoinRule rule) {
        Map<Long, Joinable> free = new HashMap<>();
        for (Joinable p : group)
            free.put(p.pos().asLong(), p);
        List<Joinable> order = new ArrayList<>(group);
        order.sort(Comparator.<Joinable>comparingInt(p -> p.pos().getY())
                .thenComparingInt(p -> p.pos().getZ()).thenComparingInt(p -> p.pos().getX()));
        List<List<Joinable>> out = new ArrayList<>();
        for (Joinable first : order) {
            if (!free.containsKey(first.pos().asLong()))
                continue;
            BlockPos o = first.pos();
            int dx = 1, dz = 1, dy = 1;
            while (dx < rule.cap && free.containsKey(o.offset(dx, 0, 0).asLong()))
                dx++;
            while (dx * (dz + 1) <= rule.cap && full(free, o, dx, dz + 1, 1, 0, dz))
                dz++;
            while (!rule.horizontalOnly && dx * dz * (dy + 1) <= rule.cap && full(free, o, dx, dz, dy + 1, dy, 0))
                dy++;
            List<Joinable> cut = new ArrayList<>();
            for (int y = 0; y < dy; y++)
                for (int z = 0; z < dz; z++)
                    for (int x = 0; x < dx; x++)
                        cut.add(free.remove(o.offset(x, y, z).asLong()));
            out.add(cut);
        }
        return out;
    }

    /** Whether the new layer or row (the one at {@code y0}, or at {@code z0} in the first layer) is entirely free. */
    private static boolean full(Map<Long, Joinable> free, BlockPos o, int dx, int dz, int dy, int y0, int z0) {
        int yFrom = dy > 1 ? y0 : 0;
        int zFrom = dy > 1 ? 0 : z0;
        int zTo = dy > 1 ? dz : z0 + 1;
        for (int z = zFrom; z < zTo; z++)
            for (int x = 0; x < dx; x++)
                if (!free.containsKey(o.offset(x, yFrom, z).asLong()))
                    return false;
        return true;
    }

    static JoinedStructure build(List<Joinable> cut, JoinRule rule) {
        cut.sort(Comparator.<Joinable>comparingInt(p -> p.pos().getY())
                .thenComparingInt(p -> p.pos().getZ()).thenComparingInt(p -> p.pos().getX()));
        JoinedStructure s = rule.factory.get();
        s.cells.addAll(cut);
        for (Joinable c : cut)
            if (c instanceof Part part)
                s.members.add(part);
        s.formed = true;
        s.bounds();
        return s;
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Mode B: flood a connected group of parts sharing one {@link RoleRule} and judge it against the rule. No controller. */
final class StackAssembler {

    private StackAssembler() {
    }

    /** Builds the structure around {@code seed}, claiming every part in the group. */
    static Structure assemble(Level level, Part seed, Function<net.minecraft.core.BlockPos, Part> partAt, Set<Part> seen) {
        RoleRule rule = seed.rule();
        // A satellite seed starts from the stack member it hangs on, so the flood finds it as a side part.
        if (rule.isSatellite(seed.role()))
            for (Direction d : Direction.values()) {
                Part n = partAt.apply(seed.pos().relative(d));
                if (n != null && n.rule() == rule && !rule.isSatellite(n.role()) && !seen.contains(n))
                    return assemble(level, n, partAt, seen);
            }
        List<Part> group = new ArrayList<>();
        List<Part> side = new ArrayList<>();
        ArrayDeque<Part> queue = new ArrayDeque<>();
        seen.add(seed);
        queue.add(seed);
        while (!queue.isEmpty()) {
            Part at = queue.poll();
            if (rule.isSatellite(at.role())) {
                side.add(at);
                continue;
            }
            group.add(at);
            for (Direction d : Direction.values()) {
                Part n = partAt.apply(at.pos().relative(d));
                if (n == null || n.rule() != rule || !n.connects(d.getOpposite()))
                    continue;
                // A satellite hangs on the side of any member; ordinary parts need both faces to agree.
                if ((rule.isSatellite(n.role()) || at.connects(d)) && seen.add(n))
                    queue.add(n);
            }
        }
        Direction up = rule.up;
        // shortcut: ordered by height along `up` only, so a branching tree is judged as a flat sorted list; upgrade if a tree-shaped stack appears.
        group.sort(Comparator.<Part>comparingInt(p -> p.pos().getX() * up.getStepX() + p.pos().getY() * up.getStepY()
                + p.pos().getZ() * up.getStepZ()).thenComparingLong(p -> p.pos().asLong()));

        Structure s = rule.factory.get();
        s.members.addAll(group);
        s.members.addAll(side);
        s.flaws = rule.check(group.stream().map(Part::role).toList());
        s.formed = s.flaws.isEmpty();
        return s;
    }
}

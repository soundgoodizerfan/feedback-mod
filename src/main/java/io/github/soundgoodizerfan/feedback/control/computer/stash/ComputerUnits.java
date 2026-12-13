// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.computer.stash;

import java.util.List;

/**
 * The mod's own units against each other, shared by the Converter app and the Terminal's {@code convert}. Metal is counted in Qu (one Qu is
 * a nugget, nine an ingot, eighty-one a block; a Qu of molten metal is 16 mB), volume in mB (1 mB is a litre, a bucket 1000), time in ticks
 * (20 to the second). Each unit's {@code base} is its size in the group's smallest step.
 */
public final class ComputerUnits {

    public record Unit(String key, double base) {
    }

    public record Group(String key, List<Unit> units) {
    }

    public static final List<Group> GROUPS = List.of(
            new Group("metal", List.of(new Unit("block", 81), new Unit("ingot", 9), new Unit("nugget", 1), new Unit("molten", 1 / 16.0))),
            new Group("volume", List.of(new Unit("bucket", 1000), new Unit("ingot_melt", 144), new Unit("mb", 1))),
            new Group("time", List.of(new Unit("day", 24000), new Unit("minute", 1200), new Unit("second", 20), new Unit("tick", 1))));

    private ComputerUnits() {
    }

    /** The group that has a unit called {@code key}, or null. */
    public static Group groupOf(String key) {
        for (Group g : GROUPS)
            for (Unit u : g.units())
                if (u.key().equals(key))
                    return g;
        return null;
    }

    public static Unit unit(Group g, String key) {
        for (Unit u : g.units())
            if (u.key().equals(key))
                return u;
        return null;
    }
}

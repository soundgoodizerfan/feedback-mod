// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.core.multiblock;

import java.util.function.Supplier;

/**
 * Join mode's rule for one kind of block: blocks of the kind (parts sharing this instance) that
 * touch across the joining faces become one {@link JoinedStructure}, as a full cuboid of at most
 * {@code cap} members. {@code horizontalOnly} joins on the four sides, so a joined group is one
 * layer (a firebox hearth); otherwise all six faces join (a boiler grows up as well as out).
 */
public final class JoinRule {

    public final boolean horizontalOnly;
    public final int cap;
    final Supplier<? extends JoinedStructure> factory;

    public JoinRule(boolean horizontalOnly, int cap, Supplier<? extends JoinedStructure> factory) {
        this.horizontalOnly = horizontalOnly;
        this.cap = cap <= 0 ? Integer.MAX_VALUE : cap;
        this.factory = factory;
    }

    public static JoinRule all(int cap, Supplier<? extends JoinedStructure> factory) {
        return new JoinRule(false, cap, factory);
    }

    public static JoinRule horizontal(int cap, Supplier<? extends JoinedStructure> factory) {
        return new JoinRule(true, cap, factory);
    }
}

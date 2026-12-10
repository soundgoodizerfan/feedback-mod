// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.suit;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.Feedback;

import net.minecraft.resources.ResourceLocation;

/**
 * The acts a worn suit gives as casts. A worn exo piece bakes the casts its modules give into its {@code feedback:grants} component as
 * {@code suit_<name>} ({@link #id}); {@code Casts.find} resolves the prefix ({@link SuitCasts}), and they share the five cast keys with every other
 * technique. A {@link #held} cast is worked for as long as its key is down.
 */
public enum SuitCast {
    SCAN, RAM, DASH, BURST, EMP, VENT, HEAL, REEL, VOLLEY, RIPPLE, BLADE;

    public static final String PREFIX = "suit_";

    public int bit() {
        return 1 << ordinal();
    }

    /** The technique id of this cast. */
    public String id() {
        return PREFIX + name().toLowerCase(java.util.Locale.ROOT);
    }

    public ResourceLocation location() {
        return Feedback.id(id());
    }

    /** Whether the key must stay down: the dash burns fuel for as long as it is held, the winch reels in, the blades stay out. */
    public boolean held() {
        return this == DASH || this == REEL || this == BLADE;
    }

    /** The cast named by technique id {@code id}, or null. */
    public static SuitCast of(String id) {
        if (!id.startsWith(PREFIX))
            return null;
        for (SuitCast c : values())
            if (c.id().equals(id))
                return c;
        return null;
    }

    /** The technique ids of the casts in {@code mask}. */
    public static List<ResourceLocation> grants(int mask) {
        List<ResourceLocation> out = new ArrayList<>();
        for (SuitCast c : values())
            if ((mask & c.bit()) != 0)
                out.add(c.location());
        return out;
    }
}

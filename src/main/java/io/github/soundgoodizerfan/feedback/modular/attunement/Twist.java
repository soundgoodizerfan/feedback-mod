// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;

/**
 * When a word written on a part acts. A twist is a trade: with its condition missing the word does nothing, fully met it acts at about
 * double its level. It is kept beside the word in the part's attuned map, under the word's key plus {@link #SUFFIX}, positive for
 * Momentum and negative for Stance, so a reader that only knows words passes over it.
 */
public enum Twist {
    NONE, MOMENTUM, STANCE;

    /** Follows the word's key in the attuned map. No effect id can hold a {@code ~}. */
    public static final String SUFFIX = "~momentum";

    /** What {@code attuned} says of the word at {@code key}. */
    public static Twist of(Map<String, Float> attuned, String key) {
        Float v = attuned.get(key + SUFFIX);
        return v == null || v == 0f ? NONE : v < 0f ? STANCE : MOMENTUM;
    }

    /** Whether an attuned key is a twist and not a word. */
    public static boolean is(String key) {
        return key.endsWith(SUFFIX);
    }

    /** The twist a packet names by number, {@link #NONE} for a number that names none. */
    public static Twist byIndex(int index) {
        return index > 0 && index < values().length ? values()[index] : NONE;
    }

    /** {@code attuned} with this twist on the word at {@code key}, replacing the one it had. */
    public Map<String, Float> on(Map<String, Float> attuned, String key) {
        Map<String, Float> out = new HashMap<>(attuned);
        if (this == NONE)
            out.remove(key + SUFFIX);
        else
            out.put(key + SUFFIX, this == STANCE ? -1f : 1f);
        return out;
    }

    /** The level a word written at {@code level} acts at now for whoever holds or wears it: 0 when it does nothing. */
    public int level(int level, LivingEntity holder) {
        return this == NONE ? level : Math.round(level * MomentumKinds.twist(holder, this == STANCE));
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What a tooltip adds after a line of a word with this twist; nothing for {@link #NONE}. */
    public MutableComponent note() {
        return this == NONE ? Component.empty() : Component.translatable("tooltip.feedback.attuned.twist." + id());
    }
}

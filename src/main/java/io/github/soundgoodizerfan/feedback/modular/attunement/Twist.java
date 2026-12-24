// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.attunement;

import io.github.soundgoodizerfan.feedback.modular.bake.MaterialPerks.Attunement;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.mojang.serialization.Codec;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;

/**
 * When or how a word written on a part acts. A twist is a trade: with its condition missing the word does nothing, fully met it acts at about
 * double its level; two on one word multiply. Declared in pairs, a twist and its flip. It is kept beside the word in the part's attuned map,
 * under the word's key plus {@code ~} and the pair's name, positive for the first of the pair and negative for the second, so a reader that
 * only knows words passes over it.
 *
 * <p>Echo, Lag, Adapt, Aloof, a blow's Wager and what Fury and Temper cost or give belong to the moment a word acts
 * ({@link AttunementKinds}); the rest only move the level and are settled here.
 */
public enum Twist {
    MOMENTUM, STANCE, ECHO, LAG, PACK, LONE, WAGER, HEDGE, FURY, TEMPER, ADAPT, ALOOF;

    /** A twist by its {@link #id}. */
    public static final Codec<Twist> CODEC = Codec.stringResolver(Twist::id, id -> java.util.Arrays.stream(values()).filter(t -> t.id().equals(id)).findFirst().orElse(null));
    /** Most twists one word takes. */
    public static final int MOST = 2;
    /** What a met condition multiplies a word by, and what the half-strength twists do. */
    static final float FULL = 2f, HALF = 0.5f;
    /** Ticks a machine turns before its Momentum is full, and the machines running beside it that fill its Pack. [OPEN] until played. */
    private static final float MACHINE_RUN = 600f, MACHINE_PACK = 2f;
    /** Condition below which Fury can wear a machine no further, and so does nothing. [OPEN] until played. */
    static final float MACHINE_FLOOR = 0.3f;

    /** How a word acts on a part, which decides what twists mean anything on it. */
    public enum Reach implements StringRepresentable {
        /** Part of what the piece is (its toughness, its store): nothing to twist. */
        NONE(EnumSet.noneOf(Twist.class)),
        /** Acts on or for whoever holds or wears the part, all the time. */
        ALWAYS(EnumSet.of(MOMENTUM, STANCE, PACK, LONE, WAGER, FURY, TEMPER)),
        /** Acts when a blow lands. */
        BLOW(EnumSet.complementOf(EnumSet.of(HEDGE))),
        /** As a blow, but it only takes from that blow, so there is nothing to do later. */
        BLOW_NOW(EnumSet.complementOf(EnumSet.of(HEDGE, ECHO, LAG))),
        /** Changes how a placed machine runs. */
        MACHINE(ALWAYS.takes),
        /** Acts on creatures near a placed machine, a read at a time. */
        FIELD(EnumSet.of(MOMENTUM, STANCE, ECHO, LAG, PACK, LONE, WAGER, FURY, TEMPER));

        public static final Codec<Reach> CODEC = StringRepresentable.fromEnum(Reach::values);

        private final Set<Twist> takes;

        Reach(Set<Twist> takes) {
            this.takes = takes;
        }

        public boolean takes(Twist twist) {
            return takes.contains(twist);
        }

        /** Whether it is a placed machine that acts, not someone holding or wearing the part. */
        public boolean machine() {
            return this == MACHINE || this == FIELD;
        }

        /** Whether the word acts at a blow, so the blow settles its Wager and pays its Fury. */
        public boolean blow() {
            return this == BLOW || this == BLOW_NOW;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** A placed machine as a twist sees it. {@code turning} is null for one with no works to turn; {@code condition} below 0 for one that does not wear. */
    record Works(Boolean turning, long turned, int fellows, float condition, long read, net.minecraft.util.RandomSource random) {
    }

    /** The other of the pair. */
    public Twist flip() {
        return values()[ordinal() ^ 1];
    }

    private boolean second() {
        return (ordinal() & 1) == 1;
    }

    private String suffix() {
        return "~" + (second() ? flip() : this).id();
    }

    /** The twists {@code attuned} has on the word at {@code key}. */
    public static Set<Twist> of(Map<String, Float> attuned, String key) {
        Set<Twist> out = EnumSet.noneOf(Twist.class);
        for (Twist t : values())
            if (attuned.getOrDefault(key + t.suffix(), 0f) * (t.second() ? -1 : 1) > 0f)
                out.add(t);
        return out;
    }

    /** Whether an attuned key is a twist and not a word. */
    public static boolean is(String key) {
        return key.indexOf('~') >= 0;
    }

    /** The key of the word an attuned key belongs to: a twist's word, or the word itself. */
    static String word(String key) {
        return is(key) ? key.substring(0, key.indexOf('~')) : key;
    }

    /** Takes the word at {@code key} out of {@code attuned}, and its twists with it. */
    public static void take(Map<String, Float> attuned, String key) {
        attuned.keySet().removeIf(k -> word(k).equals(key));
    }

    /** {@code attuned} with exactly {@code twists} on the word at {@code key}. */
    public static Map<String, Float> write(Set<Twist> twists, Map<String, Float> attuned, String key) {
        Map<String, Float> out = new HashMap<>(attuned);
        for (Twist t : values())
            out.remove(key + t.suffix());
        for (Twist t : twists)
            out.put(key + t.suffix(), t.second() ? -1f : 1f);
        return out;
    }

    /** {@code twists} with this one put on or taken off; it takes the place of its flip, and nothing changes past {@link #MOST}. */
    public Set<Twist> toggle(Set<Twist> twists) {
        Set<Twist> out = EnumSet.noneOf(Twist.class);
        out.addAll(twists);
        if (out.remove(this))
            return out;
        out.remove(flip());
        if (out.size() < MOST)
            out.add(this);
        return out;
    }

    /** {@code twists} as the bits a packet carries. */
    public static int bits(Set<Twist> twists) {
        return twists.stream().mapToInt(t -> 1 << t.ordinal()).sum();
    }

    /** The twists a packet's bits name: never a twist with its flip, never more than {@link #MOST}. */
    public static Set<Twist> fromBits(int bits) {
        Set<Twist> out = EnumSet.noneOf(Twist.class);
        for (Twist t : values())
            if ((bits & 1 << t.ordinal()) != 0 && !out.contains(t.flip()) && out.size() < MOST)
                out.add(t);
        return out;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What a tooltip adds after a line of a word with these twists. */
    public static MutableComponent note(Set<Twist> twists) {
        MutableComponent out = Component.empty();
        for (Twist t : twists)
            out.append(Component.translatable("tooltip.feedback.attuned.twist." + t.id()));
        return out;
    }

    /** {@code level} times {@code factor}, a half rounded down: half of level 1 is nothing. */
    static int level(int level, float factor) {
        return (int) Math.ceil(level * factor - 0.5f);
    }

    /** {@code a} as it acts for {@code holder} at this moment, or null when it does nothing. What a blow has to settle stays on it. */
    public static Attunement resolve(Attunement a, LivingEntity holder) {
        if (holder == null)
            return null;
        float factor = 1f;
        boolean lost = false;
        for (Twist t : a.twists())
            switch (t) {
                case MOMENTUM, STANCE -> factor *= MomentumKinds.twist(holder, t == STANCE);
                case PACK, LONE -> factor *= PackKinds.twist(holder, t == LONE);
                case FURY -> factor *= holder.getHealth() > 1f ? FULL : 0f;
                case TEMPER, HEDGE -> factor *= HALF;
                case WAGER -> {
                    if (!a.reach().blow()) {
                        lost = !WagerKinds.holds(holder, a.kind());
                        factor *= lost ? 1f : FULL;
                    }
                }
                default -> {
                }
            }
        return settled(a, factor, lost);
    }

    /** {@code a} as it acts on a placed machine at this read, or null when it does nothing. */
    static Attunement resolve(Attunement a, Works at) {
        float factor = 1f;
        boolean lost = false;
        for (Twist t : a.twists())
            switch (t) {
                case MOMENTUM -> factor *= at.turning() == null || !at.turning() ? 0f : FULL * Math.min(1f, at.turned() / MACHINE_RUN);
                // What has no works neither turns nor rests: Stance neither helps nor hinders it.
                case STANCE -> factor *= at.turning() == null ? 1f : at.turning() ? 0f : FULL;
                case PACK -> factor *= FULL * Math.min(1f, at.fellows() / MACHINE_PACK);
                case LONE -> factor *= at.fellows() == 0 ? FULL : 0f;
                case FURY -> factor *= at.condition() > MACHINE_FLOOR ? FULL : 0f;
                case TEMPER, HEDGE -> factor *= HALF;
                case LAG -> factor *= at.read() % 2 == 0 ? 0f : FULL;
                case WAGER -> {
                    lost = !at.random().nextBoolean();
                    factor *= lost ? 1f : FULL;
                }
                default -> {
                }
            }
        return settled(a, factor, lost);
    }

    private static Attunement settled(Attunement a, float factor, boolean lost) {
        int level = level(a.level(), factor);
        return level <= 0 || lost && a.opposite().isEmpty() ? null : a.at(level, lost);
    }

    /** No twists. */
    public static final Set<Twist> NONE = Collections.emptySet();
    /** Every twist, in pairs, for a list of them. */
    public static final List<Twist> ALL = List.of(values());
}

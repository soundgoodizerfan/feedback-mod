// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.data;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/**
 * Pushes readings to the programs that watch them (Feedtape spec §12): one per dimension, it samples only the readings some
 * running program subscribed to, each at its instrument's publish rate, and tells the subscriber when the quantised value
 * changed. An unwatched sensor costs nothing and a program whose readings stand still is not woken. The subscriber does the
 * sampling itself (its own wire and circuit noise apply); the publisher decides when, and whether anything changed.
 */
public final class Publisher {

    /** Who watches readings: a controller host. */
    public interface Subscriber {
        /** False once the subscriber is gone (its block removed, its program changed); its subscriptions are dropped. */
        boolean live();

        /** Takes the reading now, quantised; NaN when nothing arrives (a lost device). */
        double sample(Subscription subscription);

        /** The quantised value changed. */
        void published(Subscription subscription);
    }

    /** One watched reading: a node's signal on a channel, taken every {@code rate} ticks. */
    public static final class Subscription {
        public final Subscriber owner;
        public final DataNodeRef node;
        public final ResourceLocation signal;
        public final int channel;
        public final int rate;
        /** The last published value (NaN for none) and when it is next due. */
        public double value = Double.NaN;
        long due;
        boolean dropped;

        public Subscription(Subscriber owner, DataNodeRef node, ResourceLocation signal, int channel, int rate) {
            this.owner = owner;
            this.node = node;
            this.signal = signal;
            this.channel = channel;
            this.rate = Math.max(1, rate);
        }

        /** Stops this subscription at the next tick. */
        public void drop() {
            dropped = true;
        }
    }

    private static final Map<ServerLevel, List<Subscription>> BY_LEVEL = new IdentityHashMap<>();

    private Publisher() {
    }

    /** Starts watching; the first sample is taken at once, so the subscriber has a value before its first tick. */
    public static Subscription subscribe(ServerLevel level, Subscription subscription) {
        subscription.value = subscription.owner.sample(subscription);
        subscription.due = level.getGameTime() + subscription.rate;
        BY_LEVEL.computeIfAbsent(level, l -> new ArrayList<>()).add(subscription);
        return subscription;
    }

    static void tick(ServerLevel level) {
        List<Subscription> subs = BY_LEVEL.get(level);
        if (subs == null)
            return;
        long now = level.getGameTime();
        subs.removeIf(s -> s.dropped || !s.owner.live());
        for (int i = 0; i < subs.size(); i++) {
            Subscription s = subs.get(i);
            if (now < s.due)
                continue;
            s.due = now + s.rate;
            double v = s.owner.sample(s);
            if (Double.compare(v, s.value) != 0) {
                s.value = v;
                s.owner.published(s);
            }
        }
        if (subs.isEmpty())
            BY_LEVEL.remove(level);
    }

    static void clear() {
        BY_LEVEL.clear();
    }
}

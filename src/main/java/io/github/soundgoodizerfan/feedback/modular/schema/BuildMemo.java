// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.schema;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import io.github.soundgoodizerfan.feedback.Feedback;

/**
 * A memo of a pure function of a {@link GearBuild}, keyed by the build <em>instance</em> (a stack's component is one object until the stack
 * is edited, so identity is the cheap and exact key; a record's own hash would walk the whole design) and held weakly, so a dropped stack
 * drops its entry. The whole memo is emptied when its stamp changes: the caller passes the data generations and the tables the function
 * reads, so a datapack or material reload (or the client receiving new data) starts it afresh. Safe from the server and client threads.
 */
public final class BuildMemo<V> {

    private static final class Ref extends WeakReference<GearBuild> {
        private final int hash;

        Ref(GearBuild build, ReferenceQueue<GearBuild> queue) {
            super(build, queue);
            hash = System.identityHashCode(build);
        }

        @Override
        public boolean equals(Object other) {
            return this == other || other instanceof Ref ref && get() != null && get() == ref.get();
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }

    private final String name;
    private final Map<Ref, V> map = new HashMap<>();
    private final ReferenceQueue<GearBuild> queue = new ReferenceQueue<>();
    private long generation = Long.MIN_VALUE;
    private Object tableA, tableB;
    private int misses;

    public BuildMemo(String name) {
        this.name = name;
    }

    /** Empties the memo (a reload this memo's stamp does not see). */
    public synchronized void clear() {
        map.clear();
    }

    /**
     * The memoed value for {@code build}, computed by {@code compute} on a miss. {@code generation}, {@code tableA} and {@code tableB} stamp
     * what the function reads (tables compared by identity); a different stamp empties the memo first.
     */
    public V get(GearBuild build, long generation, Object tableA, Object tableB, Function<GearBuild, V> compute) {
        Ref probe = new Ref(build, null);
        synchronized (this) {
            if (generation != this.generation || tableA != this.tableA || tableB != this.tableB) {
                map.clear();
                this.generation = generation;
                this.tableA = tableA;
                this.tableB = tableB;
            }
            for (Object dead; (dead = queue.poll()) != null; )
                map.remove(dead);
            V hit = map.get(probe);
            if (hit != null)
                return hit;
        }
        V made = compute.apply(build);
        synchronized (this) {
            if (generation == this.generation && tableA == this.tableA && tableB == this.tableB)
                map.put(new Ref(build, queue), made);
            if (++misses % 5000 == 0)
                Feedback.LOGGER.debug("{} memo: {} computed, {} held", name, misses, map.size());
        }
        return made;
    }
}

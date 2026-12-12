// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Feedtape's run-time values. On the interpreter's stack a value is three slots (a double, an Object tag and a
 * resolution), so arithmetic allocates nothing: the tag of a number is its {@link Dim}; otherwise the tag is the value
 * itself ({@code Boolean}, {@code String}, {@link #NONE}, {@link Table}, {@link Shared}, {@link Closure}, {@link Device},
 * {@link Builtin}, {@link Handle}). Inside a table a number is boxed as a {@link Num}.
 */
public final class Values {

    private Values() {
    }

    /** {@code none}: what a lost device reads and an unset name holds. */
    public static final Object NONE = new Object() {
        @Override
        public String toString() {
            return "none";
        }
    };

    /** A number boxed for a table: value, dimension, and the step its instrument resolved (0 for exact). */
    public record Num(double value, Dim dim, double res) {
    }

    /** A function value: its compiled function and the values it captured (by copy) when it was made. */
    public record Closure(int fn, double[] capN, Object[] capR, double[] capRes) {
    }

    /** A library function used as a value. */
    public record Builtin(int id) {
    }

    /** A linked device, by the name its controller gave the link; resolved on every use, so a lost one reads none. */
    public record Device(String name) {
    }

    /** {@code self} and {@code events}: the host's own figures; {@code argv}: the words after the program's name when a shell started it. */
    public enum Handle { SELF, EVENTS, ARGV }

    /** {@code share(t)}: a handle naming the same table; copying the handle names it still. */
    public record Shared(Table table) {
    }

    /**
     * A table with copy-on-write storage. Plain {@code =} makes a new Table over the same {@link Store} and marks it
     * shared; the first write through either side clones it. Nested tables copy the same way, lazily.
     */
    public static final class Table {
        Store store;

        public Table() {
            store = new Store();
        }

        Table(Store store) {
            this.store = store;
        }

        /** The copy plain {@code =} makes. */
        public Table copy() {
            store.shared = true;
            return new Table(store);
        }

        private Store writable() {
            if (store.shared)
                store = store.cloneForWrite();
            return store;
        }

        public int length() {
            return store.array.size();
        }

        /** The value under {@code key} (a String, a Double or a Boolean), or null. */
        public Object get(Object key) {
            if (key instanceof Double d) {
                double v = d;
                int i = (int) v;
                if (i == v && i >= 1 && i <= store.array.size())
                    return store.array.get(i - 1);
            }
            return store.hash.get(key);
        }

        /** Sets {@code key}; {@code value} null or {@link #NONE} removes it. A whole number one past the end appends. */
        public void put(Object key, Object value) {
            Store s = writable();
            boolean remove = value == null || value == NONE;
            if (key instanceof Double d) {
                double v = d;
                int i = (int) v;
                if (i == v && i >= 1 && i <= s.array.size()) {
                    if (remove) {
                        if (i == s.array.size())
                            s.array.remove(i - 1);
                        else
                            s.array.set(i - 1, NONE);
                    } else
                        s.array.set(i - 1, value);
                    return;
                }
                if (i == v && i == s.array.size() + 1 && !remove) {
                    s.array.add(value);
                    // A hash entry for the next index moves into the array.
                    Object moved;
                    while ((moved = s.hash.remove((double) (s.array.size() + 1))) != null)
                        s.array.add(moved);
                    return;
                }
            }
            if (remove)
                s.hash.remove(key);
            else
                s.hash.put(key, value);
        }

        public void add(Object value) {
            writable().array.add(value);
        }

        public void insert(int index, Object value) {
            writable().array.add(index, value);
        }

        public Object removeAt(int index) {
            return writable().array.remove(index);
        }

        public List<Object> array() {
            return store.array;
        }

        public List<Object> arrayForWrite() {
            return writable().array;
        }

        public Map<Object, Object> hash() {
            return store.hash;
        }

        /** Keys in iteration order: the array part by index, then the rest as written. A snapshot. */
        public List<Object> keys() {
            List<Object> out = new ArrayList<>(store.array.size() + store.hash.size());
            for (int i = 1; i <= store.array.size(); i++)
                out.add((double) i);
            out.addAll(store.hash.keySet());
            return out;
        }

        Store store() {
            return store;
        }
    }

    static final class Store {
        final ArrayList<Object> array = new ArrayList<>();
        final LinkedHashMap<Object, Object> hash = new LinkedHashMap<>();
        boolean shared;

        Store cloneForWrite() {
            Store s = new Store();
            for (Object v : array)
                s.array.add(v instanceof Table t ? t.copy() : v);
            for (Map.Entry<Object, Object> e : hash.entrySet())
                s.hash.put(e.getKey(), e.getValue() instanceof Table t ? t.copy() : e.getValue());
            return s;
        }
    }

    /** A {@code for k, v in t} in progress: the table, a snapshot of its keys and how far it has got. */
    static final class Iter {
        final Table table;
        final List<Object> keys;
        int pos;

        Iter(Table table, List<Object> keys, int pos) {
            this.table = table;
            this.keys = keys;
            this.pos = pos;
        }
    }

    /**
     * Whether a value may cross to another program (a linked controller's {@code get} and {@code set}): plain data only.
     * A function names code in its own program, a share handle a table in its own memory, and {@code self} its own host.
     */
    public static boolean portable(Object v) {
        if (v instanceof Table t) {
            for (Object e : t.store.array)
                if (!portable(e))
                    return false;
            for (Object e : t.store.hash.values())
                if (!portable(e))
                    return false;
            return true;
        }
        return !(v instanceof Closure || v instanceof Builtin || v instanceof Shared || v instanceof Handle);
    }

    /** What plain {@code =} does to a value: a table copies, everything else is itself. */
    public static Object copyOf(Object v) {
        return v instanceof Table t ? t.copy() : v;
    }

    /** The table a value names, through a share handle; null if it is not a table. */
    /** An exact number as the language prints it ({@code 600 t (30 s)}, {@code 4 Tu}). */
    public static String plain(double v, Dim d) {
        return Vm.plain(v, d);
    }

    public static Table table(Object v) {
        return v instanceof Table t ? t : v instanceof Shared s ? s.table : null;
    }

    /** Feedtape's name for a value's type, as {@code type(x)} answers it. */
    public static String typeName(Object tag) {
        if (tag instanceof Dim)
            return "number";
        if (tag instanceof Boolean)
            return "boolean";
        if (tag instanceof String)
            return "text";
        if (tag instanceof Table || tag instanceof Shared)
            return "table";
        if (tag instanceof Closure || tag instanceof Builtin)
            return "function";
        if (tag instanceof Device)
            return "device";
        if (tag instanceof Handle)
            return "table";
        return "none";
    }

    /** Memory cells (spec §12): a number, boolean or none 1; text 1 per 8 characters; a table 1 plus its entries, each store once. */
    static int cells(Object tag, IdentityHashMap<Store, Boolean> seen) {
        if (tag instanceof String s)
            return 1 + s.length() / 8;
        Table t = table(tag);
        if (t != null) {
            if (seen.put(t.store, Boolean.TRUE) != null)
                return 1;
            int c = 1;
            for (Object v : t.store.array)
                c += cells(v instanceof Num n ? n.dim : v, seen);
            for (Map.Entry<Object, Object> e : t.store.hash.entrySet())
                c += cells(e.getKey(), seen) + cells(e.getValue() instanceof Num n ? n.dim : e.getValue(), seen);
            return c;
        }
        if (tag instanceof Closure c) {
            int sum = 1;
            for (Object r : c.capR)
                sum += cells(r, seen);
            return sum;
        }
        return 1;
    }
}

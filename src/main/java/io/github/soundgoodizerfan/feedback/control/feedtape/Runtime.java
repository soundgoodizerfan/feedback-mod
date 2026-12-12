// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import io.github.soundgoodizerfan.feedback.control.feedtape.Host.Fault;
import io.github.soundgoodizerfan.feedback.control.feedtape.Values.*;

/**
 * One running Feedtape program on one host: its globals, its main code, its {@code when} handlers and their queue,
 * its messages, and the limits it runs inside (spec §5, §6, §10, §12).
 *
 * <p>Each tick: conditions are checked if a reading the host pushed changed or a global was written; then queued
 * handlers run one at a time (a sleeping handler holds the handler lane); then the main code gets what is left of the
 * work budget. An overrun is paid back next tick. A fault stops the code it happened in with a message; running out
 * of memory stops the program.
 */
public final class Runtime {

    /** What the hardware gives (spec §12): operations a tick and memory cells. */
    public record Limits(int opsPerTick, int memory) {
    }

    /** One message line: plain text from {@code print}, or a lang key and its argument, at a source line (0 for none). */
    public record Line(String key, String text, int line) {
    }

    /** Most events the queue holds whatever the memory (spec §12). */
    public static final int QUEUE_CAP = 64;
    /** Lines of messages kept. */
    public static final int LINES = 8;
    /** Work a condition may take before it is given up as false. */
    static final int CONDITION_OPS = 1000;

    final Program prog;
    final Host host;
    private final Vm vm;
    private Limits limits;

    double[] gn;
    Object[] gr;
    double[] gres;
    boolean globalsWritten;
    private boolean readingsChanged = true;

    private Task main, handler;
    private final Task condition = new Task(Task.CONDITION);
    private final ArrayDeque<Integer> queue = new ArrayDeque<>();
    private boolean[] whenLast;
    long dropped;
    private int debt;

    private final ArrayDeque<Line> lines = new ArrayDeque<>();
    private Line stopped;

    private int counted, pending;
    private final Map<Integer, Ring> rings = new HashMap<>();

    public Runtime(Program prog, Host host, Limits limits) {
        this.prog = prog;
        this.host = host;
        this.limits = limits;
        this.vm = new Vm(prog, host, this);
        int g = prog.globals.length;
        gn = new double[g];
        gr = new Object[g];
        gres = new double[g];
        java.util.Arrays.fill(gr, Values.NONE);
        whenLast = new boolean[prog.whens.length];
        main = new Task(Task.MAIN);
        vm.start(main, prog.main);
    }

    public Program program() {
        return prog;
    }

    public void limits(Limits limits) {
        this.limits = limits;
    }

    /** A reading the host pushed for this program changed: conditions are checked next tick. */
    public void readingsChanged() {
        readingsChanged = true;
    }

    /** Whether the program is over: stopped, or its main code ended with no {@code when} left to wait on. */
    public boolean finished() {
        return stopped != null || idle() && prog.whens.length == 0;
    }

    public boolean stopped() {
        return stopped != null;
    }

    /** Why the program stopped, or null. */
    public Line stopReason() {
        return stopped;
    }

    public List<Line> lines() {
        return List.copyOf(lines);
    }

    public long dropped() {
        return dropped;
    }

    public int memoryUsed() {
        return counted;
    }

    /** Whether nothing is left to do but wait for a condition (the main code ended, no handler busy). */
    public boolean idle() {
        return (main == null || main.done) && handler == null && queue.isEmpty();
    }

    /** The values of the top-level variables, by name, as text; for a monitor. */
    public Map<String, String> globals() {
        Map<String, String> out = new java.util.LinkedHashMap<>();
        for (int i = 0; i < prog.globals.length; i++) {
            Object tag = gr[i];
            out.put(prog.globals[i], tag instanceof Dim d ? vm.format(gn[i], d, gres[i]) : tag instanceof String s ? "\"" + s + "\""
                    : Values.typeName(tag).equals("table") ? "table" : String.valueOf(tag));
        }
        return out;
    }

    /**
     * Another program reads this one's top-level variable {@code name} (a linked controller's {@code get}): a copy, or
     * false if there is no such variable or its value cannot cross ({@link Values#portable}).
     */
    public boolean readGlobal(String name, Host.Out out) {
        int i = globalIndex(name);
        if (i < 0 || !Values.portable(gr[i]))
            return false;
        if (gr[i] instanceof Dim d)
            out.number(gn[i], d, gres[i]);
        else
            out.value(Values.copyOf(gr[i]));
        return true;
    }

    /** Another program writes this one's top-level variable {@code name} (a linked controller's {@code set}); false if none. */
    public boolean writeGlobal(String name, double n, Object tag, double res) {
        int i = globalIndex(name);
        if (i < 0 || !Values.portable(tag))
            return false;
        gn[i] = n;
        gr[i] = Values.copyOf(tag);
        gres[i] = res;
        globalsWritten = true;
        return true;
    }

    private int globalIndex(String name) {
        for (int i = 0; i < prog.globals.length; i++)
            if (prog.globals[i].equals(name))
                return i;
        return -1;
    }

    // --- the tick -------------------------------------------------------------------------------

    public void tick() {
        if (stopped != null)
            return;
        int budget = limits.opsPerTick() - debt;
        try {
            if (readingsChanged || globalsWritten) {
                readingsChanged = false;
                globalsWritten = false;
                budget = conditions(budget);
            }
            while (budget > 0) {
                if (handler == null && !queue.isEmpty()) {
                    handler = new Task(queue.pollFirst());
                    vm.start(handler, prog.whens[handler.kind].body());
                }
                if (handler == null || handler.wake > host.now())
                    break;
                budget = vm.run(handler, budget);
                if (!handler.done)
                    break;
                handler = null;
            }
            if (budget > 0 && main != null && !main.done)
                budget = vm.run(main, budget);
            if (main != null && main.done)
                main = null;
            if (pending > 0)
                checkMemory();
        } catch (Fault fatal) {
            stop(fatal, vm.line());
        }
        debt = Math.max(0, -budget);
    }

    private int conditions(int budget) {
        for (int i = 0; i < prog.whens.length; i++) {
            condition.sp = 0;
            condition.fp = 0;
            condition.done = false;
            condition.wake = 0;
            vm.start(condition, prog.whens[i].cond());
            int left = vm.run(condition, CONDITION_OPS);
            budget -= CONDITION_OPS - left;
            boolean now = false;
            if (!condition.done) {
                message("condition_too_long", "", prog.whens[i].line());
            } else if (condition.sp > 0 && condition.r[0] instanceof Boolean b) {
                now = b;
            }
            java.util.Arrays.fill(condition.r, 0, Math.max(condition.sp, 1), null);
            if (now && !whenLast[i])
                enqueue(i);
            whenLast[i] = now;
        }
        return budget;
    }

    private void enqueue(int when) {
        if (queue.size() >= QUEUE_CAP) {
            queue.pollFirst();
            dropped++;
        }
        queue.addLast(when);
        pending++;
    }

    // --- messages -------------------------------------------------------------------------------

    void print(String text) {
        add(new Line(null, text, 0));
        if (printSink != null)
            printSink.accept(text);
    }

    private List<String> args = List.of();
    private java.util.function.Consumer<String> printSink;

    /** The words after the program's name when a shell started it: what {@code argv} holds. */
    public void args(List<String> args) {
        this.args = List.copyOf(args);
    }

    /** Told every {@code print} line as it is printed (a shell's stdout); null for none. */
    public void printSink(java.util.function.Consumer<String> sink) {
        this.printSink = sink;
    }

    /** A fresh {@code argv} table: a program may change its copy. */
    Table argv() {
        Table out = new Table();
        for (String a : args)
            out.add(a);
        return out;
    }

    void message(String key, String arg, int line) {
        add(new Line(key, arg, line));
    }

    private void add(Line line) {
        if (lines.size() >= LINES)
            lines.pollFirst();
        lines.addLast(line);
        pending += 1 + line.text().length() / 8;
    }

    /** A fault that ended a task: shown as a message at its line. */
    void fault(Task task, Fault fault, int line) {
        message(fault.key, fault.arg, line);
    }

    /** {@code pcall}'s error text: the key and argument, which the player's code may print or compare. */
    String message(String key, String arg) {
        return arg.isEmpty() ? key : key + ": " + arg;
    }

    private void stop(Fault fault, int line) {
        stopped = new Line(fault.key, fault.arg, line);
        message(fault.key, fault.arg, line);
        main = null;
        handler = null;
        queue.clear();
    }

    // --- memory ---------------------------------------------------------------------------------

    void alloc(int cells) {
        pending += cells;
    }

    boolean overMemory() {
        return counted + pending > limits.memory();
    }

    /** Counts memory exactly; over the limit the program stops (spec §10.7). */
    void checkMemory() {
        counted = count();
        pending = 0;
        if (counted > limits.memory())
            throw new Fault("out_of_memory", limits.memory(), true);
    }

    private int count() {
        IdentityHashMap<Store, Boolean> seen = new IdentityHashMap<>();
        int c = 0;
        for (int i = 0; i < gr.length; i++)
            c += Values.cells(gr[i], seen);
        for (Task task : new Task[] { main, handler })
            if (task != null) {
                c += 2 * task.fp;
                for (int i = 0; i < task.sp; i++)
                    c += task.r[i] == null ? 0 : Values.cells(task.r[i], seen);
            }
        c += queue.size();
        for (Line l : lines)
            c += 1 + l.text().length() / 8;
        for (Ring ring : rings.values())
            c += 2 * ring.ticks.length;
        return c;
    }

    // --- history --------------------------------------------------------------------------------

    /** Change events of one reading in a fixed ring, fed by the host at the instrument's publish rate. */
    private static final class Ring {
        final Device device;
        final String method;
        final long[] ticks;
        final double[] vals;
        Dim dim = Dim.NONE;
        double res;
        int head, count;

        Ring(Device device, String method, int capacity) {
            this.device = device;
            this.method = method;
            ticks = new long[capacity];
            vals = new double[capacity];
        }

        int at(int i) {
            return (head + i) % ticks.length;
        }

        void push(long tick, double value) {
            if (count == ticks.length) {
                head = (head + 1) % ticks.length;
                count--;
            }
            int slot = at(count++);
            ticks[slot] = tick;
            vals[slot] = value;
        }

        double valueAt(long tick) {
            double v = vals[at(0)];
            for (int i = 0; i < count && ticks[at(i)] <= tick; i++)
                v = vals[at(i)];
            return v;
        }
    }

    /** The host's sample of a history reading: a changed value at the instrument's publish rate. */
    public void sample(int site, long tick, double value, Dim dim, double res) {
        Ring ring = rings.get(site);
        if (ring == null)
            return;
        if (ring.dim != dim) {
            ring.count = 0;
            ring.dim = dim;
        }
        ring.res = res;
        ring.push(tick, value);
    }

    /** The sites whose history the host feeds, with the device and reading each watches; for re-subscribing after a load. */
    public Map<Integer, Map.Entry<Device, String>> historySites() {
        Map<Integer, Map.Entry<Device, String>> out = new HashMap<>();
        rings.forEach((site, ring) -> out.put(site, Map.entry(ring.device, ring.method)));
        return out;
    }

    Num history(int site, Device device, String method, long window, boolean delta) {
        Ring ring = rings.get(site);
        if (ring == null || !ring.device.equals(device) || !ring.method.equals(method)) {
            // In place before the host subscribes, so the first sample it pushes at once lands.
            ring = new Ring(device, method, 2);
            rings.put(site, ring);
            int rate = host.history(site, device, method);
            if (rate < 0) {
                rings.remove(site);
                return null;
            }
            Ring sized = new Ring(device, method, (int) Math.min(512, window / Math.max(1, rate) + 2));
            sized.dim = ring.dim;
            sized.res = ring.res;
            for (int i = 0; i < ring.count; i++)
                sized.push(ring.ticks[ring.at(i)], ring.vals[ring.at(i)]);
            ring = sized;
            rings.put(site, ring);
            pending += 2 * ring.ticks.length;
        }
        if (ring.count == 0)
            return null;
        long now = host.now();
        if (delta)
            return new Num(ring.valueAt(now) - ring.valueAt(now - window), ring.dim, ring.res);
        long from = now - window;
        double sum = 0;
        long covered = 0;
        for (int i = 0; i < ring.count; i++) {
            long start = Math.max(from, ring.ticks[ring.at(i)]);
            long end = i + 1 < ring.count ? ring.ticks[ring.at(i + 1)] : now;
            if (end > start) {
                sum += ring.vals[ring.at(i)] * (end - start);
                covered += end - start;
            }
        }
        double v = covered == 0 ? ring.vals[ring.at(ring.count - 1)] : sum / covered;
        return new Num(v, ring.dim, ring.res);
    }

    // --- saving (spec §12: the whole run state) -------------------------------------------------

    private static final int VERSION = 1;

    public void save(DataOutput out) throws IOException {
        out.writeInt(VERSION);
        out.writeUTF(fingerprint(prog.source));
        Writer w = new Writer(out);
        out.writeInt(gr.length);
        for (int i = 0; i < gr.length; i++)
            w.slot(gn[i], gr[i], gres[i]);
        w.task(main);
        w.task(handler);
        out.writeInt(queue.size());
        for (int q : queue)
            out.writeInt(q);
        out.writeInt(whenLast.length);
        for (boolean b : whenLast)
            out.writeBoolean(b);
        out.writeLong(dropped);
        out.writeInt(debt);
        out.writeInt(lines.size());
        for (Line l : lines)
            line(out, l);
        out.writeBoolean(stopped != null);
        if (stopped != null)
            line(out, stopped);
        out.writeInt(rings.size());
        for (Map.Entry<Integer, Ring> e : rings.entrySet()) {
            Ring r = e.getValue();
            out.writeInt(e.getKey());
            out.writeUTF(r.device.name());
            out.writeUTF(r.method);
            out.writeInt(r.ticks.length);
            w.dim(r.dim);
            out.writeDouble(r.res);
            out.writeInt(r.count);
            for (int i = 0; i < r.count; i++) {
                out.writeLong(r.ticks[r.at(i)]);
                out.writeDouble(r.vals[r.at(i)]);
            }
        }
    }

    /**
     * Restores a saved run of the same source; returns false (leaving a fresh start) if the source changed, the format
     * is older, or the data is damaged.
     */
    public boolean load(DataInput in) {
        try {
            if (in.readInt() != VERSION || !in.readUTF().equals(fingerprint(prog.source)))
                return false;
            Reader rd = new Reader(in);
            int g = in.readInt();
            if (g != gr.length)
                return false;
            for (int i = 0; i < g; i++) {
                rd.slot();
                gn[i] = rd.n;
                gr[i] = rd.r;
                gres[i] = rd.res;
            }
            main = rd.task();
            handler = rd.task();
            queue.clear();
            for (int i = in.readInt(); i > 0; i--)
                queue.addLast(in.readInt());
            int w = in.readInt();
            for (int i = 0; i < w; i++) {
                boolean b = in.readBoolean();
                if (i < whenLast.length)
                    whenLast[i] = b;
            }
            dropped = in.readLong();
            debt = in.readInt();
            lines.clear();
            for (int i = in.readInt(); i > 0; i--)
                lines.addLast(line(in));
            stopped = in.readBoolean() ? line(in) : null;
            rings.clear();
            for (int i = in.readInt(); i > 0; i--) {
                int site = in.readInt();
                Ring ring = new Ring(new Device(in.readUTF()), in.readUTF(), in.readInt());
                ring.dim = rd.dim();
                ring.res = in.readDouble();
                for (int k = in.readInt(); k > 0; k--)
                    ring.push(in.readLong(), in.readDouble());
                rings.put(site, ring);
            }
            readingsChanged = true;
            pending = 1;
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private static void line(DataOutput out, Line l) throws IOException {
        out.writeBoolean(l.key() != null);
        if (l.key() != null)
            out.writeUTF(l.key());
        out.writeUTF(l.text());
        out.writeInt(l.line());
    }

    private static Line line(DataInput in) throws IOException {
        String key = in.readBoolean() ? in.readUTF() : null;
        return new Line(key, in.readUTF(), in.readInt());
    }

    /** What ties saved state to its source: an edit gives a fresh start (spec §10.1). */
    static String fingerprint(String source) {
        return source.length() + ":" + source.hashCode();
    }

    /** Writes values; tables and their copy-on-write stores keep their identity, so sharing survives a save. */
    private static final class Writer {
        final DataOutput out;
        final IdentityHashMap<Object, Integer> ids = new IdentityHashMap<>();

        Writer(DataOutput out) {
            this.out = out;
        }

        void dim(Dim d) throws IOException {
            byte[] e = d.exponents();
            out.writeByte(e.length);
            out.write(e);
        }

        void slot(double n, Object r, double res) throws IOException {
            if (r instanceof Dim d) {
                out.writeByte(1);
                dim(d);
                out.writeDouble(n);
                out.writeDouble(res);
            } else
                value(r);
        }

        void value(Object v) throws IOException {
            switch (v) {
                case null -> out.writeByte(11);
                case Num num -> {
                    out.writeByte(12);
                    dim(num.dim());
                    out.writeDouble(num.value());
                    out.writeDouble(num.res());
                }
                case Boolean b -> {
                    out.writeByte(2);
                    out.writeBoolean(b);
                }
                case String s -> {
                    out.writeByte(3);
                    out.writeUTF(s);
                }
                case Table t -> {
                    out.writeByte(4);
                    table(t);
                }
                case Shared s -> {
                    out.writeByte(5);
                    table(s.table());
                }
                case Closure c -> {
                    out.writeByte(6);
                    out.writeInt(c.fn());
                    out.writeInt(c.capR().length);
                    for (int i = 0; i < c.capR().length; i++)
                        slot(c.capN()[i], c.capR()[i], c.capRes()[i]);
                }
                case Builtin b -> {
                    out.writeByte(7);
                    out.writeInt(b.id());
                }
                case Device d -> {
                    out.writeByte(8);
                    out.writeUTF(d.name());
                }
                case Handle h -> {
                    out.writeByte(9);
                    out.writeByte(h.ordinal());
                }
                case Iter it -> {
                    out.writeByte(10);
                    table(it.table);
                    out.writeInt(it.keys.size());
                    for (Object k : it.keys)
                        value(k instanceof Double d ? new Num(d, Dim.NONE, 0) : k);
                    out.writeInt(it.pos);
                }
                default -> out.writeByte(0);
            }
        }

        void table(Table t) throws IOException {
            Integer id = ids.get(t);
            out.writeInt(id == null ? -1 : id);
            if (id != null)
                return;
            ids.put(t, ids.size());
            Integer sid = ids.get(t.store);
            out.writeInt(sid == null ? -1 : sid);
            if (sid != null)
                return;
            ids.put(t.store, ids.size());
            out.writeBoolean(t.store.shared);
            out.writeInt(t.store.array.size());
            for (Object v : t.store.array)
                value(v);
            out.writeInt(t.store.hash.size());
            for (Map.Entry<Object, Object> e : t.store.hash.entrySet()) {
                value(e.getKey() instanceof Double d ? new Num(d, Dim.NONE, 0) : e.getKey());
                value(e.getValue());
            }
        }

        void task(Task t) throws IOException {
            out.writeBoolean(t != null);
            if (t == null)
                return;
            out.writeInt(t.kind);
            out.writeInt(t.sp);
            for (int i = 0; i < t.sp; i++)
                slot(t.n[i], t.r[i], t.res[i]);
            out.writeInt(t.fp);
            for (int i = 0; i < t.fp; i++) {
                out.writeInt(t.fn[i]);
                out.writeInt(t.pc[i]);
                out.writeInt(t.base[i]);
                out.writeByte(t.guard[i]);
                value(t.closure[i]);
            }
            out.writeLong(t.wake);
            out.writeBoolean(t.done);
        }
    }

    private final class Reader {
        final DataInput in;
        final List<Object> ids = new ArrayList<>();
        double n, res;
        Object r;

        Reader(DataInput in) {
            this.in = in;
        }

        Dim dim() throws IOException {
            byte[] e = new byte[in.readByte()];
            in.readFully(e);
            return Dim.of(e);
        }

        void slot() throws IOException {
            int tag = in.readByte();
            n = 0;
            res = 0;
            if (tag == 1) {
                r = dim();
                n = in.readDouble();
                res = in.readDouble();
            } else
                r = value(tag);
        }

        Object value() throws IOException {
            return value(in.readByte());
        }

        Object key() throws IOException {
            Object k = value();
            return k instanceof Num num ? (Object) num.value() : k;
        }

        Object value(int tag) throws IOException {
            return switch (tag) {
                case 11 -> null;
                case 12 -> {
                    Dim d = dim();
                    yield new Num(in.readDouble(), d, in.readDouble());
                }
                case 2 -> in.readBoolean();
                case 3 -> in.readUTF();
                case 4 -> table();
                case 5 -> new Shared(table());
                case 6 -> {
                    int fn = in.readInt();
                    if (fn < 0 || fn >= prog.fns.length)
                        throw new IOException("function");
                    int caps = in.readInt();
                    double[] cn = new double[caps], cres = new double[caps];
                    Object[] cr = new Object[caps];
                    for (int i = 0; i < caps; i++) {
                        slot();
                        cn[i] = n;
                        cr[i] = r;
                        cres[i] = res;
                    }
                    yield new Closure(fn, cn, cr, cres);
                }
                case 7 -> new Builtin(in.readInt());
                case 8 -> new Device(in.readUTF());
                case 9 -> Handle.values()[in.readByte()];
                case 10 -> {
                    Table t = table();
                    int size = in.readInt();
                    List<Object> keys = new ArrayList<>(size);
                    for (int i = 0; i < size; i++)
                        keys.add(key());
                    yield new Iter(t, keys, in.readInt());
                }
                default -> Values.NONE;
            };
        }

        Table table() throws IOException {
            int id = in.readInt();
            if (id >= 0)
                return (Table) ids.get(id);
            Table t = new Table();
            ids.add(t);
            int sid = in.readInt();
            if (sid >= 0) {
                t.store = (Store) ids.get(sid);
                return t;
            }
            Store s = new Store();
            ids.add(s);
            t.store = s;
            s.shared = in.readBoolean();
            for (int i = in.readInt(); i > 0; i--)
                s.array.add(value());
            for (int i = in.readInt(); i > 0; i--) {
                Object k = key();
                s.hash.put(k, value());
            }
            return t;
        }

        Task task() throws IOException {
            if (!in.readBoolean())
                return null;
            Task t = new Task(in.readInt());
            int sp = in.readInt();
            t.ensure(sp + 1);
            for (int i = 0; i < sp; i++) {
                slot();
                t.n[i] = n;
                t.r[i] = r;
                t.res[i] = res;
            }
            t.sp = sp;
            int fp = in.readInt();
            for (int i = 0; i < fp; i++) {
                int fn = in.readInt(), pc = in.readInt(), base = in.readInt();
                byte guard = in.readByte();
                Object c = value();
                if (fn < 0 || fn >= prog.fns.length || pc < 0 || pc > prog.fns[fn].code().length)
                    throw new IOException("frame");
                t.pushFrame(fn, base, c, guard == 1);
                t.pc[i] = pc;
            }
            t.wake = in.readLong();
            t.done = in.readBoolean();
            return t;
        }
    }
}

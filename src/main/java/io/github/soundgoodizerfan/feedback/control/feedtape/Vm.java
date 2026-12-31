// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import io.github.soundgoodizerfan.feedback.control.feedtape.Host.Fault;
import io.github.soundgoodizerfan.feedback.control.feedtape.Values.*;

/**
 * The interpreter: runs one {@link Task} over a {@link Program}'s IR until its work budget is spent, it sleeps, or it
 * ends. Frames are data in the task, so stopping mid-function and going on next tick costs nothing.
 *
 * <p>Design from CC: Tweaked and its Cobalt VM (MPL-2.0 and MIT; design only, no code): taken, an interpreter that keeps
 * frames as data so it can pause at any instruction, one pause check in the dispatch loop, timers counted in game
 * ticks, a bounded event queue, a firm cap on recursion and the reason for a stop shown on the host. Rejected: worker
 * threads and wall-clock slices (work per tick is counted in operations, set by the circuit), killing code that runs
 * long ("too long without yielding"; a Feedtape program over budget pauses instead), rebooting on unload, and tables
 * shared by reference with no memory accounting. See THIRD-PARTY-LICENSES.md.
 */
final class Vm implements Host.Args, Host.Out {

    private final Program prog;
    private final Host host;
    private final Runtime rt;

    /** The task being run and where its current host call's arguments start; reused, so a call allocates nothing. */
    private Task t;
    private int argBase, argCount;
    private boolean answered;

    Vm(Program prog, Host host, Runtime rt) {
        this.prog = prog;
        this.host = host;
        this.rt = rt;
    }

    /** Starts {@code fn} on an empty task. */
    void start(Task task, int fn) {
        Program.Fn f = prog.fns[fn];
        task.ensure(f.slots() + 1);
        for (int i = 0; i < f.slots(); i++)
            task.pushTag(Values.NONE);
        task.pushFrame(fn, 0, null, false);
    }

    /**
     * Runs {@code task} until {@code budget} operations are spent (the last may overrun), it sleeps or it ends.
     * Returns the budget left, which is negative after an overrun. A fault the program does not catch ends the
     * task with a message; a fatal one is thrown to the runtime.
     */
    int run(Task task, int budget) {
        this.t = task;
        while (!task.done && budget > 0 && task.wake <= host.now()) {
            try {
                budget = step(budget);
            } catch (Fault fault) {
                if (fault.fatal)
                    throw fault;
                if (!unwindTo(fault)) {
                    rt.fault(task, fault, line());
                    task.done = true;
                }
            } catch (StackOverflowError | ArithmeticException | IndexOutOfBoundsException | ClassCastException e) {
                rt.fault(task, new Fault("internal", e.getClass().getSimpleName()), line());
                task.done = true;
            }
        }
        return budget;
    }

    int line() {
        if (t == null || t.fp == 0)
            return 0;
        Program.Fn f = prog.fns[t.fn[t.fp - 1]];
        int pc = Math.max(0, Math.min(t.pc[t.fp - 1] - 1, f.lines().length - 1));
        return f.lines().length == 0 ? 0 : f.lines()[pc];
    }

    /** Stops at the nearest frame entered through {@code pcall}, giving it {@code {ok = false, error = ...}}; false if there is none. */
    private boolean unwindTo(Fault fault) {
        for (int k = t.fp - 1; k >= 0; k--) {
            if (t.guard[k] == 1) {
                int b = t.base[k];
                Arrays.fill(t.r, b - 1, t.sp, null);
                t.sp = b - 1;
                t.fp = k;
                Table out = new Table();
                out.put("ok", Boolean.FALSE);
                out.put("error", rt.message(fault.key, fault.arg));
                t.pushTag(out);
                return true;
            }
        }
        return false;
    }

    // --- the loop --------------------------------------------------------------------------------

    private int step(int budget) {
        Task t = this.t;
        int frame = t.fp - 1;
        Program.Fn f = prog.fns[t.fn[frame]];
        int[] code = f.code();
        int base = t.base[frame];
        int pc = t.pc[frame];
        Object[] consts = prog.consts;
        while (budget > 0) {
            int op = code[pc++];
            if (Program.costs(op))
                budget--;
            switch (op) {
                case Program.CONST -> {
                    Object c = consts[code[pc++]];
                    if (c instanceof Num num)
                        t.push(num.value(), num.dim(), num.res());
                    else
                        t.pushTag(c);
                }
                case Program.LOADL -> {
                    int s = base + code[pc++];
                    t.push(t.n[s], t.r[s], t.res[s]);
                }
                case Program.STOREL -> {
                    int s = base + code[pc++];
                    t.sp--;
                    t.n[s] = t.n[t.sp];
                    t.r[s] = Values.copyOf(t.r[t.sp]);
                    t.res[s] = t.res[t.sp];
                    t.r[t.sp] = null;
                }
                case Program.LOADG -> {
                    int g = code[pc++];
                    t.push(rt.gn[g], rt.gr[g], rt.gres[g]);
                }
                case Program.STOREG -> {
                    int g = code[pc++];
                    t.sp--;
                    rt.gn[g] = t.n[t.sp];
                    rt.gr[g] = Values.copyOf(t.r[t.sp]);
                    rt.gres[g] = t.res[t.sp];
                    t.r[t.sp] = null;
                    rt.globalsWritten = true;
                }
                case Program.LOADSELF -> t.pushTag(t.closure[frame]);
                case Program.GETF, Program.GETFW -> {
                    String name = (String) consts[code[pc++]];
                    Object obj = t.r[t.sp - 1];
                    t.sp--;
                    getField(obj, name, op == Program.GETFW);
                }
                case Program.GETI, Program.GETIW -> {
                    Object key = key(t.sp - 1);
                    Object obj = t.r[t.sp - 2];
                    t.sp -= 2;
                    Table tbl = Values.table(obj);
                    if (tbl == null)
                        throw new Fault(obj == Values.NONE ? "index_none" : "not_table", Values.typeName(obj));
                    if (op == Program.GETIW)
                        tbl.arrayForWrite();
                    pushStored(tbl.get(key));
                }
                case Program.SETF -> {
                    String name = (String) consts[code[pc++]];
                    Table tbl = targetTable(t.r[t.sp - 2]);
                    Object v = boxTop();
                    t.sp -= 2;
                    tbl.put(name, v);
                    rt.alloc(2);
                }
                case Program.SETI -> {
                    Table tbl = targetTable(t.r[t.sp - 3]);
                    Object key = key(t.sp - 2);
                    Object v = boxTop();
                    t.sp -= 3;
                    tbl.put(key, v);
                    rt.alloc(2);
                }
                case Program.NEWT -> {
                    t.pushTag(new Table());
                    rt.alloc(1);
                }
                case Program.TPUT -> {
                    Object key = key(t.sp - 2);
                    Object v = boxTop();
                    t.sp -= 2;
                    ((Table) t.r[t.sp - 1]).put(key, v);
                    rt.alloc(2);
                }
                case Program.TADD -> {
                    Object v = boxTop();
                    t.sp--;
                    ((Table) t.r[t.sp - 1]).add(v);
                    rt.alloc(1);
                }
                case Program.ADD, Program.SUB, Program.MUL, Program.DIV, Program.IDIV, Program.MOD, Program.POW -> arith(op);
                case Program.CONCAT -> {
                    String s = text(t.sp - 2) + text(t.sp - 1);
                    t.sp -= 2;
                    t.pushTag(s);
                    rt.alloc(1 + s.length() / 8);
                }
                case Program.STR -> {
                    int count = code[pc++];
                    StringBuilder b = new StringBuilder();
                    for (int k = t.sp - count; k < t.sp; k++)
                        b.append(text(k));
                    t.sp -= count;
                    t.pushTag(b.toString());
                    rt.alloc(1 + b.length() / 8);
                }
                case Program.EQ, Program.NE -> {
                    boolean eq = equal(t.sp - 2, t.sp - 1);
                    t.sp -= 2;
                    t.pushTag(eq == (op == Program.EQ));
                }
                case Program.LT, Program.LE, Program.GT, Program.GE -> {
                    int c = compare(t.sp - 2, t.sp - 1);
                    t.sp -= 2;
                    t.pushTag(switch (op) {
                        case Program.LT -> c < 0;
                        case Program.LE -> c <= 0;
                        case Program.GT -> c > 0;
                        default -> c >= 0;
                    });
                }
                case Program.NEG -> {
                    int k = t.sp - 1;
                    if (!(t.r[k] instanceof Dim))
                        throw notNumber(k);
                    t.n[k] = -t.n[k];
                }
                case Program.NOT -> {
                    int k = t.sp - 1;
                    t.r[k] = !bool(k);
                }
                case Program.JMP -> pc = code[pc];
                case Program.JMPF -> {
                    int target = code[pc++];
                    boolean v = bool(t.sp - 1);
                    t.sp--;
                    if (!v)
                        pc = target;
                }
                case Program.JMPFK, Program.JMPTK -> {
                    int target = code[pc++];
                    boolean v = bool(t.sp - 1);
                    if (v == (op == Program.JMPTK))
                        pc = target;
                    else
                        t.sp--;
                }
                case Program.JMPNN -> {
                    int target = code[pc++];
                    if (t.r[t.sp - 1] != Values.NONE)
                        pc = target;
                    else
                        t.sp--;
                }
                case Program.CALL, Program.CALLB, Program.CALLM, Program.RET -> {
                    int id = op == Program.CALLB || op == Program.CALLM ? code[pc++] : 0;
                    int count = op == Program.RET ? 0 : code[pc++];
                    t.pc[frame] = pc;
                    switch (op) {
                        case Program.CALL -> call(count, false);
                        case Program.CALLB -> builtin(id, count);
                        case Program.CALLM -> method((String) consts[id], count);
                        default -> ret();
                    }
                    return budget;
                }
                case Program.CLOSURE -> {
                    int fi = code[pc++];
                    Program.Fn inner = prog.fns[fi];
                    int caps = inner.capFrom().length;
                    double[] cn = new double[caps], cres = new double[caps];
                    Object[] cr = new Object[caps];
                    for (int k = 0; k < caps; k++) {
                        int s = base + inner.capFrom()[k];
                        cn[k] = t.n[s];
                        cr[k] = Values.copyOf(t.r[s]);
                        cres[k] = t.res[s];
                    }
                    t.pushTag(new Closure(fi, cn, cr, cres));
                    rt.alloc(1 + caps);
                }
                case Program.POP -> t.r[--t.sp] = null;
                case Program.DUP -> t.push(t.n[t.sp - 1], t.r[t.sp - 1], t.res[t.sp - 1]);
                case Program.DUP2 -> {
                    t.push(t.n[t.sp - 2], t.r[t.sp - 2], t.res[t.sp - 2]);
                    t.push(t.n[t.sp - 2], t.r[t.sp - 2], t.res[t.sp - 2]);
                }
                case Program.FORTEST -> {
                    int i = base + code[pc++], lim = base + code[pc++], st = base + code[pc++], target = code[pc++];
                    if (!(t.r[i] instanceof Dim d) || !(t.r[lim] instanceof Dim dl) || !(t.r[st] instanceof Dim ds))
                        throw new Fault("not_number", "for");
                    if (d != dl || d != ds)
                        throw new Fault("dim_mismatch", d + " / " + (d != dl ? dl : ds));
                    if (t.n[st] == 0)
                        throw new Fault("zero_step", null);
                    if (t.n[st] > 0 ? t.n[i] > t.n[lim] : t.n[i] < t.n[lim])
                        pc = target;
                }
                case Program.FORSTEP -> {
                    int i = base + code[pc++], st = base + code[pc++];
                    t.n[i] += t.n[st];
                }
                case Program.ITERPREP -> {
                    int s = base + code[pc++];
                    Object obj = t.r[--t.sp];
                    Table tbl = Values.table(obj);
                    if (tbl == null)
                        throw new Fault(obj == Values.NONE ? "index_none" : "not_table", Values.typeName(obj));
                    List<Object> keys = tbl.keys();
                    t.r[s] = new Iter(tbl, keys, 0);
                    rt.alloc(1 + keys.size());
                }
                case Program.ITERNEXT -> {
                    Iter it = (Iter) t.r[base + code[pc++]];
                    int ks = base + code[pc++], vs = base + code[pc++], target = code[pc++];
                    Object value = null;
                    Object key = null;
                    while (it.pos < it.keys.size()) {
                        key = it.keys.get(it.pos++);
                        value = it.table.get(key);
                        if (value != null && value != Values.NONE)
                            break;
                        value = null;
                    }
                    if (value == null) {
                        pc = target;
                    } else {
                        store(ks, key instanceof Double d ? new Num(d, Dim.NONE, 0) : key);
                        store(vs, value);
                    }
                }
                case Program.BUILTINV -> t.pushTag(new Builtin(code[pc++]));
                case Program.HANDLE -> {
                    Handle h = Handle.values()[code[pc++]];
                    t.pushTag(h == Handle.ARGV ? rt.argv() : h);
                }
                case Program.HALT -> {
                    t.done = true;
                    return budget;
                }
                default -> throw new Fault("internal", "op " + op);
            }
            t.pc[frame] = pc;
            if (rt.overMemory())
                rt.checkMemory();
        }
        t.pc[frame] = pc;
        return budget;
    }

    // --- values ---------------------------------------------------------------------------------

    /** Writes a stored (boxed) value into a slot. */
    private void store(int slot, Object stored) {
        if (stored instanceof Num num) {
            t.n[slot] = num.value();
            t.r[slot] = num.dim();
            t.res[slot] = num.res();
        } else {
            t.n[slot] = 0;
            t.r[slot] = Values.copyOf(stored);
            t.res[slot] = 0;
        }
    }

    private void pushStored(Object stored) {
        if (stored == null)
            t.pushTag(Values.NONE);
        else if (stored instanceof Num num)
            t.push(num.value(), num.dim(), num.res());
        else
            t.pushTag(stored);
    }

    /** The top of the stack boxed for a table, copied as plain {@code =} copies. */
    private Object boxTop() {
        int k = t.sp - 1;
        Object tag = t.r[k];
        return tag instanceof Dim d ? new Num(t.n[k], d, t.res[k]) : Values.copyOf(tag);
    }

    private Object key(int k) {
        Object tag = t.r[k];
        if (tag instanceof Dim d) {
            if (!d.plain())
                throw new Fault("key_has_unit", d.symbol());
            return t.n[k];
        }
        if (tag instanceof String || tag instanceof Boolean)
            return tag;
        throw new Fault("bad_key", Values.typeName(tag));
    }

    private Table targetTable(Object obj) {
        Table tbl = Values.table(obj);
        if (tbl == null)
            throw new Fault(obj == Values.NONE ? "index_none" : "not_table", Values.typeName(obj));
        return tbl;
    }

    private void getField(Object obj, String name, boolean forWrite) {
        if (obj == Handle.EVENTS) {
            if (name.equals("dropped")) {
                t.push(rt.dropped, Dim.NONE, 0);
                return;
            }
            throw new Fault("no_field", "events." + name);
        }
        if (obj instanceof Device || obj == Handle.SELF)
            throw new Fault("call_with_brackets", name);
        Table tbl = Values.table(obj);
        if (tbl == null)
            throw new Fault(obj == Values.NONE ? "index_none" : "not_table", Values.typeName(obj));
        if (forWrite)
            tbl.arrayForWrite();
        pushStored(tbl.get(name));
    }

    private boolean bool(int k) {
        if (t.r[k] instanceof Boolean b)
            return b;
        throw new Fault(t.r[k] == Values.NONE ? "none_in_maths" : "not_boolean", Values.typeName(t.r[k]));
    }

    private Fault notNumber(int k) {
        Object tag = t.r[k];
        return new Fault(tag == Values.NONE ? "none_in_maths" : "not_number", Values.typeName(tag));
    }

    private void arith(int op) {
        int a = t.sp - 2, b = t.sp - 1;
        if (!(t.r[a] instanceof Dim da))
            throw op == Program.ADD && t.r[a] instanceof String ? new Fault("plus_on_text", "text") : notNumber(a);
        if (!(t.r[b] instanceof Dim db))
            throw op == Program.ADD && t.r[b] instanceof String ? new Fault("plus_on_text", "text") : notNumber(b);
        double x = t.n[a], y = t.n[b], rx = t.res[a], ry = t.res[b];
        double v, res = 0;
        Dim d;
        switch (op) {
            case Program.ADD, Program.SUB -> {
                if (da != db)
                    throw new Fault("dim_mismatch", da + " / " + db);
                v = op == Program.ADD ? x + y : x - y;
                d = da;
                res = Math.max(rx, ry);
            }
            case Program.MUL -> {
                v = x * y;
                d = da.times(db);
                res = Math.abs(y) * rx + Math.abs(x) * ry;
            }
            case Program.DIV, Program.IDIV -> {
                if (y == 0)
                    throw new Fault("divide_by_zero", null);
                v = x / y;
                d = da.over(db);
                if (op == Program.IDIV)
                    v = Math.floor(v);
                else
                    res = (rx + Math.abs(v) * ry) / Math.abs(y);
            }
            case Program.MOD -> {
                if (!db.plain() && da != db)
                    throw new Fault("dim_mismatch", da + " / " + db);
                if (y == 0)
                    throw new Fault("divide_by_zero", null);
                v = x - Math.floor(x / y) * y;
                d = da;
            }
            default -> {
                if (!db.plain())
                    throw new Fault("exponent_has_unit", db);
                if (!da.plain() && y != Math.rint(y))
                    throw new Fault("exponent_not_whole", y);
                v = Math.pow(x, y);
                d = da.pow((int) y);
            }
        }
        if (!Double.isFinite(v))
            throw new Fault("not_finite", null);
        t.sp--;
        t.n[a] = v;
        t.r[a] = d;
        t.res[a] = res;
        t.r[t.sp] = null;
    }

    private boolean equal(int a, int b) {
        Object x = t.r[a], y = t.r[b];
        if (x instanceof Dim dx && y instanceof Dim dy) {
            if (dx != dy)
                throw new Fault("dim_mismatch", dx + " / " + dy);
            return t.n[a] == t.n[b];
        }
        return sameValue(x, y);
    }

    static boolean sameValue(Object x, Object y) {
        if (x instanceof Num nx && y instanceof Num ny)
            return nx.dim() == ny.dim() && nx.value() == ny.value();
        Table tx = Values.table(x), ty = Values.table(y);
        if (tx != null || ty != null)
            return tx != null && ty != null && tx.store == ty.store;
        return x == y || (x != null && x.equals(y));
    }

    private int compare(int a, int b) {
        Object x = t.r[a], y = t.r[b];
        if (x instanceof Dim dx && y instanceof Dim dy) {
            if (dx != dy)
                throw new Fault("dim_mismatch", dx + " / " + dy);
            return Double.compare(t.n[a], t.n[b]);
        }
        if (x instanceof String sx && y instanceof String sy)
            return sx.compareTo(sy);
        if (x == Values.NONE || y == Values.NONE)
            throw new Fault("none_in_maths", null);
        throw new Fault("cannot_compare", Values.typeName(x) + " / " + Values.typeName(y));
    }

    /** A value on the stack as text: numbers through their instrument's resolution, with their unit. */
    private String text(int k) {
        Object tag = t.r[k];
        if (tag instanceof Dim d)
            return format(t.n[k], d, t.res[k]);
        if (tag instanceof String s)
            return s;
        if (tag instanceof Boolean b)
            return b.toString();
        if (tag == Values.NONE)
            return "none";
        if (tag instanceof Device dev)
            return dev.name();
        throw new Fault("cannot_join", Values.typeName(tag));
    }

    String format(double v, Dim d, double res) {
        if (res > 0)
            return host.format(v, d, res);
        return plain(v, d);
    }

    /** An exact number as text: whole numbers without a point, others to six figures. Time prints as {@code 600 t (30 s)}. */
    static String plain(double v, Dim d) {
        String figure = figure(v);
        if (d.plain())
            return figure;
        if (d.isTime() && Math.abs(v) >= 20)
            return figure + " t (" + figure(v / 20) + " s)";
        return figure + " " + d.symbol();
    }

    static String figure(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e15)
            return Long.toString((long) v);
        String s = new java.math.BigDecimal(v).round(new java.math.MathContext(6)).stripTrailingZeros().toPlainString();
        return s.equals("-0") ? "0" : s;
    }

    // --- calls ----------------------------------------------------------------------------------

    /** Calls the function below the top {@code count} values. {@code guarded}: an error inside stops here (pcall). */
    private void call(int count, boolean guarded) {
        int fnSlot = t.sp - count - 1;
        Object callee = t.r[fnSlot];
        if (callee instanceof Builtin b) {
            // Shift the arguments down over the function value and run the library function.
            System.arraycopy(t.n, fnSlot + 1, t.n, fnSlot, count);
            System.arraycopy(t.r, fnSlot + 1, t.r, fnSlot, count);
            System.arraycopy(t.res, fnSlot + 1, t.res, fnSlot, count);
            t.r[--t.sp] = null;
            builtin(b.id(), count);
            return;
        }
        if (!(callee instanceof Closure c))
            throw new Fault(callee == Values.NONE ? "call_none" : "not_function", Values.typeName(callee));
        Program.Fn f = prog.fns[c.fn()];
        int base = fnSlot + 1;
        for (int k = 0; k < count; k++)
            t.r[base + k] = Values.copyOf(t.r[base + k]);
        if (count > f.params()) {
            Arrays.fill(t.r, base + f.params(), t.sp, null);
            t.sp = base + f.params();
        }
        t.ensure(f.slots() + 8);
        while (t.sp < base + f.slots())
            t.pushTag(Values.NONE);
        for (int k = 0; k < f.capTo().length; k++) {
            int s = base + f.capTo()[k];
            t.n[s] = c.capN()[k];
            t.r[s] = Values.copyOf(c.capR()[k]);
            t.res[s] = c.capRes()[k];
        }
        t.pushFrame(c.fn(), base, c, guarded);
        rt.alloc(2 + f.slots());
    }

    private void ret() {
        int k = t.sp - 1;
        double n = t.n[k], res = t.res[k];
        Object r = t.r[k];
        int frame = t.fp - 1;
        boolean guarded = t.guard[frame] == 1;
        int base = t.base[frame];
        t.fp--;
        int newSp = t.fp == 0 ? 0 : base - 1;
        Arrays.fill(t.r, newSp, t.sp, null);
        t.sp = newSp;
        if (guarded) {
            Table out = new Table();
            out.put("ok", Boolean.TRUE);
            out.put("value", r instanceof Dim d ? new Num(n, d, res) : Values.copyOf(r));
            t.pushTag(out);
        } else
            t.push(n, r, res);
        if (t.fp == 0)
            t.done = true;
    }

    private void method(String name, int count) {
        int objSlot = t.sp - count - 1;
        Object obj = t.r[objSlot];
        if (obj instanceof Device dev) {
            hostCall(objSlot, count, () -> host.call(dev, name, this, this));
            return;
        }
        if (obj == Handle.SELF) {
            hostCall(objSlot, count, () -> host.self(name, this, this));
            return;
        }
        Table tbl = Values.table(obj);
        if (tbl == null)
            throw new Fault(obj == Values.NONE ? "index_none" : "not_table", Values.typeName(obj));
        Object fn = tbl.get(name);
        t.r[objSlot] = fn == null ? Values.NONE : fn;
        call(count, false);
    }

    private void hostCall(int objSlot, int count, Runnable call) {
        argBase = objSlot + 1;
        argCount = count;
        answered = false;
        // The answer replaces the object and its arguments.
        call.run();
        Object tag = answered ? t.r[t.sp - 1] : Values.NONE;
        double n = answered ? t.n[t.sp - 1] : 0, res = answered ? t.res[t.sp - 1] : 0;
        Arrays.fill(t.r, objSlot, t.sp, null);
        t.sp = objSlot;
        t.push(n, tag, res);
    }

    @Override
    public int count() {
        return argCount;
    }

    @Override
    public double num(int i) {
        return t.n[argBase + i];
    }

    @Override
    public Object tag(int i) {
        return t.r[argBase + i];
    }

    @Override
    public double res(int i) {
        return t.res[argBase + i];
    }

    @Override
    public void number(double value, Dim dim, double resolution) {
        t.push(value, dim, resolution);
        answered = true;
    }

    @Override
    public void value(Object value) {
        if (value instanceof Num num)
            t.push(num.value(), num.dim(), num.res());
        else
            t.pushTag(value == null ? Values.NONE : value);
        answered = true;
    }

    // --- the library ----------------------------------------------------------------------------

    private int a0;

    private double n(int i) {
        return t.n[a0 + i];
    }

    private Object r(int i) {
        return t.r[a0 + i];
    }

    private Dim dim(int i) {
        if (t.r[a0 + i] instanceof Dim d)
            return d;
        throw notNumber(a0 + i);
    }

    private String str(int i) {
        if (t.r[a0 + i] instanceof String s)
            return s;
        throw new Fault("not_text", Values.typeName(t.r[a0 + i]));
    }

    private Table tbl(int i) {
        Table tb = Values.table(t.r[a0 + i]);
        if (tb == null)
            throw new Fault(t.r[a0 + i] == Values.NONE ? "index_none" : "not_table", Values.typeName(t.r[a0 + i]));
        return tb;
    }

    private void same(int i, int j) {
        Dim a = dim(i), b = dim(j);
        if (a != b)
            throw new Fault("dim_mismatch", a + " / " + b);
    }

    /** Pops the arguments and pushes one result. */
    private void result(double v, Object tag, double res, int count) {
        Arrays.fill(t.r, a0, t.sp, null);
        t.sp = a0;
        if (tag instanceof Num num)
            t.push(num.value(), num.dim(), num.res());
        else
            t.push(v, tag, res);
    }

    private void result(Object tag, int count) {
        result(0, tag, 0, count);
    }

    private void builtin(int id, int count) {
        a0 = t.sp - count;
        switch (id) {
            case Lib.PRINT -> {
                StringBuilder b = new StringBuilder();
                for (int k = 0; k < count; k++) {
                    if (k > 0)
                        b.append(' ');
                    b.append(text(a0 + k));
                }
                rt.print(b.toString());
                result(Values.NONE, count);
            }
            case Lib.LEN -> {
                Object x = r(0);
                double len = x instanceof String s ? s.length() : tbl(0).length();
                result(len, Dim.NONE, 0, count);
            }
            case Lib.SUB -> {
                String s = str(0);
                int len = s.length();
                int i = (int) n(0 + 1), j = count > 2 ? (int) n(2) : len;
                if (i < 0)
                    i = len + i + 1;
                if (j < 0)
                    j = len + j + 1;
                i = Math.max(1, i);
                j = Math.min(len, j);
                result(i > j ? "" : s.substring(i - 1, j), count);
            }
            case Lib.UPPER -> result(str(0).toUpperCase(Locale.ROOT), count);
            case Lib.LOWER -> result(str(0).toLowerCase(Locale.ROOT), count);
            case Lib.CONTAINS -> result(str(0).contains(str(1)), count);
            case Lib.SPLIT -> {
                String s = str(0), sep = str(1);
                Table out = new Table();
                if (sep.isEmpty())
                    for (char c : s.toCharArray())
                        out.add(String.valueOf(c));
                else
                    for (String part : s.split(java.util.regex.Pattern.quote(sep), -1))
                        out.add(part);
                rt.alloc(1 + out.length() + s.length() / 8);
                result(out, count);
            }
            case Lib.PAD -> {
                String s = text(a0);
                int w = (int) Math.min(256, n(1));
                String align = count > 2 ? str(2) : "left";
                int gap = Math.max(0, w - s.length());
                String out = switch (align) {
                    case "right" -> " ".repeat(gap) + s;
                    case "center" -> " ".repeat(gap / 2) + s + " ".repeat(gap - gap / 2);
                    default -> s + " ".repeat(gap);
                };
                result(out, count);
            }
            case Lib.ADD -> {
                Table tb = tbl(0);
                if (count == 2) {
                    tb.add(boxAt(a0 + 1));
                } else {
                    int i = (int) n(1);
                    if (i < 1 || i > tb.length() + 1)
                        throw new Fault("index_out_of_range", i);
                    tb.insert(i - 1, boxAt(a0 + 2));
                }
                rt.alloc(1);
                result(Values.NONE, count);
            }
            case Lib.REMOVE -> {
                Table tb = tbl(0);
                int i = count > 1 ? (int) n(1) : tb.length();
                if (i < 1 || i > tb.length()) {
                    result(Values.NONE, count);
                } else {
                    Object v = tb.removeAt(i - 1);
                    result(0, v, 0, count);
                }
            }
            case Lib.HAS -> {
                Table tb = tbl(0);
                Object needle = boxAt(a0 + 1);
                boolean found = false;
                for (Object v : tb.array())
                    found |= sameValue(v, needle);
                for (Object v : tb.hash().values())
                    found |= sameValue(v, needle);
                result(found, count);
            }
            case Lib.SORT -> {
                Table tb = tbl(0);
                boolean desc = count > 1 && Boolean.TRUE.equals(r(1));
                List<Object> list = tb.arrayForWrite();
                java.util.Comparator<Object> cmp = Vm::compareStored;
                list.sort(desc ? cmp.reversed() : cmp);
                result(Values.NONE, count);
            }
            case Lib.MIN, Lib.MAX -> minMax(id == Lib.MAX, count);
            case Lib.TYPE -> result(Values.typeName(r(0)), count);
            case Lib.UNITOF -> result(r(0) instanceof Dim d ? d.symbol() : "", count);
            case Lib.ABS -> {
                Dim d = dim(0);
                result(Math.abs(n(0)), d, t.res[a0], count);
            }
            case Lib.CLAMP -> {
                same(0, 1);
                same(0, 2);
                result(Math.max(n(1), Math.min(n(2), n(0))), dim(0), t.res[a0], count);
            }
            case Lib.ROUND -> {
                Dim d = dim(0);
                double step = 1;
                if (count > 1) {
                    if (dim(1) != d && !dim(1).plain())
                        throw new Fault("dim_mismatch", d + " / " + dim(1));
                    step = n(1);
                    if (step <= 0)
                        throw new Fault("zero_step", null);
                }
                result(Math.rint(n(0) / step) * step, d, 0, count);
            }
            case Lib.FLOOR -> result(Math.floor(n(0)), dim(0), 0, count);
            case Lib.CEIL -> result(Math.ceil(n(0)), dim(0), 0, count);
            case Lib.SQRT -> {
                Dim d = dim(0).root();
                if (d == null)
                    throw new Fault("no_root_unit", dim(0));
                if (n(0) < 0)
                    throw new Fault("not_finite", null);
                result(Math.sqrt(n(0)), d, 0, count);
            }
            case Lib.LERP -> {
                same(0, 1);
                if (!dim(2).plain())
                    throw new Fault("dim_mismatch", dim(2) + " / number");
                result(n(0) + (n(1) - n(0)) * n(2), dim(0), 0, count);
            }
            case Lib.MAP -> {
                same(0, 1);
                same(0, 2);
                same(3, 4);
                if (n(2) == n(1))
                    throw new Fault("divide_by_zero", null);
                double f = (n(0) - n(1)) / (n(2) - n(1));
                result(n(3) + (n(4) - n(3)) * f, dim(3), 0, count);
            }
            case Lib.RANDOM -> {
                if (count == 0) {
                    result(host.random(), Dim.NONE, 0, count);
                } else {
                    double lo = count == 2 ? n(0) : 1, hi = count == 2 ? n(1) : n(0);
                    if (!dim(0).plain())
                        throw new Fault("dim_mismatch", dim(0) + " / number");
                    long a = (long) Math.ceil(lo), b = (long) Math.floor(hi);
                    if (b < a)
                        throw new Fault("empty_range", null);
                    result(a + Math.floor(host.random() * (b - a + 1)), Dim.NONE, 0, count);
                }
            }
            case Lib.NUM -> {
                Object x = r(0);
                if (x instanceof Dim d) {
                    // Time counts in seconds here, so num(t) * 1s gives back t (spec §3).
                    result(d.isTime() ? n(0) / 20 : n(0), Dim.NONE, 0, count);
                } else if (x instanceof String s) {
                    double v;
                    try {
                        v = Double.parseDouble(s.trim());
                    } catch (NumberFormatException e) {
                        v = Double.NaN;
                    }
                    if (Double.isFinite(v))
                        result(v, Dim.NONE, 0, count);
                    else
                        result(Values.NONE, count);
                } else if (x == Values.NONE) {
                    result(Values.NONE, count);
                } else
                    throw new Fault("not_number", Values.typeName(x));
            }
            case Lib.TEXT -> {
                String s = r(0) instanceof Table || r(0) instanceof Shared ? "table" : r(0) instanceof Closure || r(0) instanceof Builtin ? "function"
                        : text(a0);
                result(s, count);
            }
            case Lib.SLEEP -> {
                Dim d = dim(0);
                if (!d.isTime())
                    throw new Fault("needs_time", d);
                t.wake = host.now() + Math.max(1, Math.round(n(0)));
                result(Values.NONE, count);
            }
            case Lib.ASSERT -> {
                if (!(r(0) instanceof Boolean ok))
                    throw new Fault("not_boolean", Values.typeName(r(0)));
                if (!ok)
                    throw new Fault("assert_failed", count > 1 ? text(a0 + 1) : "");
                result(Values.NONE, count);
            }
            case Lib.PCALL -> {
                // The same layout as a call: the function, then its arguments.
                call(count - 1, true);
            }
            case Lib.ERROR -> throw new Fault("error_raised", text(a0));
            case Lib.SHARE -> {
                Object x = r(0);
                if (x instanceof Shared)
                    result(x, count);
                else
                    result(new Shared(tbl(0)), count);
            }
            case Lib.PAGE -> result(host.page(text(a0)), count);
            case Lib.LINK -> {
                Device dev = host.link(str(0));
                result(dev == null ? Values.NONE : dev, count);
            }
            case Lib.FIND -> {
                Table filter = count > 0 ? tbl(0) : new Table();
                Table out = new Table();
                for (Device dev : host.find(filter))
                    out.add(dev);
                rt.alloc(1 + out.length());
                result(out, count);
            }
            case Lib.AVG, Lib.DELTA -> {
                Object obj = r(0);
                String method = str(1);
                Dim d = dim(2);
                if (!d.isTime())
                    throw new Fault("needs_time", d);
                int site = (int) n(3);
                if (!(obj instanceof Device dev)) {
                    if (obj == Values.NONE) {
                        result(Values.NONE, count);
                        return;
                    }
                    throw new Fault("history_needs_reading", Values.typeName(obj));
                }
                Num out = rt.history(site, dev, method, Math.max(1, Math.round(n(2))), id == Lib.DELTA);
                result(out == null ? Values.NONE : out, count);
            }
            default -> throw new Fault("internal", "lib " + id);
        }
    }

    private Object boxAt(int k) {
        Object tag = t.r[k];
        return tag instanceof Dim d ? new Num(t.n[k], d, t.res[k]) : Values.copyOf(tag);
    }

    static int compareStored(Object x, Object y) {
        if (x instanceof Num a && y instanceof Num b) {
            if (a.dim() != b.dim())
                throw new Fault("dim_mismatch", a.dim() + " / " + b.dim());
            return Double.compare(a.value(), b.value());
        }
        if (x instanceof String a && y instanceof String b)
            return a.compareTo(b);
        throw new Fault("cannot_sort", Values.typeName(x instanceof Num n ? n.dim() : x) + " / " + Values.typeName(y instanceof Num n ? n.dim() : y));
    }

    private void minMax(boolean max, int count) {
        List<Object> items = new ArrayList<>();
        if (count == 1) {
            Table tb = tbl(0);
            items.addAll(tb.array());
            if (items.isEmpty()) {
                result(Values.NONE, count);
                return;
            }
        } else
            for (int k = 0; k < count; k++)
                items.add(boxAt(a0 + k));
        Object best = items.get(0);
        for (Object o : items) {
            int c = compareStored(o, best);
            if (max ? c > 0 : c < 0)
                best = o;
        }
        result(0, best, 0, count);
    }
}

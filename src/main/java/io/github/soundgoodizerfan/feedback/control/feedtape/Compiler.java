// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.soundgoodizerfan.feedback.control.feedtape.Ast.*;

/**
 * Lowers a Feedtape syntax tree to {@link Program} IR and checks it. The checks are static where the compiler can know
 * (spec §1, §11): a dimension mismatch between known numbers, {@code +} on text, a non-boolean condition (no
 * truthiness), assigning a constant, a {@code when} anywhere but the top level, an unknown name, a program bigger than
 * the host holds. What only shows at run time (a sensor's unit, a lost device) the interpreter checks.
 *
 * <p>Types are inferred in two passes: the first only records the join of every assignment to each variable (a
 * variable assigned two kinds is "any" and never errs), the second compiles against those types.
 *
 * <p>Scopes: names assigned at the top level or in a {@code when} body are globals; inside a function, a new name is
 * local unless the function declares it {@code global}. Loop variables are locals of the code around them. Functions
 * capture the locals they use from around them by copy, when the function value is made.
 */
public final class Compiler {

    /** A static type: a kind, and a dimension for a number. */
    record Ty(int kind, Dim dim) {
        static final int ANY_K = 0, NUM_K = 1, BOOL_K = 2, TEXT_K = 3, TABLE_K = 4, FN_K = 5, NONE_K = 6, DEVICE_K = 7;
        static final Ty ANY = new Ty(ANY_K, null), BOOL = new Ty(BOOL_K, null), TEXT = new Ty(TEXT_K, null), TABLE = new Ty(TABLE_K, null),
                FN = new Ty(FN_K, null), NONE = new Ty(NONE_K, null), DEVICE = new Ty(DEVICE_K, null), PLAIN = new Ty(NUM_K, Dim.NONE);

        static Ty num(Dim d) {
            return new Ty(NUM_K, d);
        }

        boolean known() {
            return kind != ANY_K;
        }

        boolean isNum() {
            return kind == NUM_K;
        }

        Ty join(Ty o) {
            return o == null || this.equals(o) ? this : ANY;
        }

        String describe() {
            return switch (kind) {
                case NUM_K -> dim.plain() ? "number" : dim.symbol();
                case BOOL_K -> "boolean";
                case TEXT_K -> "text";
                case TABLE_K -> "table";
                case FN_K -> "function";
                case NONE_K -> "none";
                case DEVICE_K -> "device";
                default -> "any";
            };
        }
    }

    /**
     * What a host lets a program be: its instruction cap ({@code Integer.MAX_VALUE} for none), and whether it has a Library Rack,
     * without which a {@code global function} is an error (spec §12).
     */
    public record Limits(int size, boolean library) {
        public static final Limits NONE = new Limits(Integer.MAX_VALUE, true);

        public Limits(int size) {
            this(size, true);
        }
    }

    private final List<Diag> diags = new ArrayList<>();
    private boolean checking;
    private Limits limits = Limits.NONE;
    private final Map<Object, Map<String, Ty>> types;
    private final List<Program.Fn> fns = new ArrayList<>();
    private final List<Object> consts = new ArrayList<>();
    private final Map<Object, Integer> constIndex = new HashMap<>();
    private final List<String> globals = new ArrayList<>();
    private final Map<String, Integer> globalIndex = new HashMap<>();
    private final Set<String> constGlobals = new HashSet<>();
    private final List<Program.When> whens = new ArrayList<>();
    private int historySites;
    /** How many statements at the head of the body are library functions, compiled without findings. */
    private int libraryCount;
    private int size;

    /** The {@code global function} declarations of {@code source}, as their own text: what it offers linked controllers. */
    public static List<String> exports(String source) {
        List<String> out = new ArrayList<>();
        for (Stmt s : Parser.parse(source, new ArrayList<>()))
            if (s instanceof FuncDecl f && f.exported() && f.target() instanceof Name)
                out.add(source.substring(f.at().start(), Math.min(source.length(), f.at().end())));
        return out;
    }

    private Compiler(boolean checking, Map<Object, Map<String, Ty>> types) {
        this.checking = checking;
        this.types = types;
    }

    /** Compiles {@code source}; the result carries its findings, and runs only if none is an error. */
    public static Program compile(String source, Limits limits) {
        return compile(source, limits, List.of());
    }

    /**
     * Compiles {@code source} with library functions ahead of it: each library text's top-level {@code function} declarations
     * (Function Cards in a Library Rack, and the {@code global function}s of linked controllers' programs) are compiled first, so the
     * program calls them by name. Library code was checked where it was written; its findings are not the program's.
     */
    public static Program compile(String source, Limits limits, List<String> library) {
        List<Diag> parseDiags = new ArrayList<>();
        List<Stmt> body = new ArrayList<>();
        for (String text : library)
            for (Stmt s : Parser.parse(text, new ArrayList<>()))
                if (s instanceof FuncDecl f && f.target() instanceof Name)
                    body.add(new FuncDecl(f.at(), f.target(), f.fn(), false));
        int libraryCount = body.size();
        body.addAll(Parser.parse(source, parseDiags));
        Map<Object, Map<String, Ty>> types = new IdentityHashMap<>();
        Compiler first = new Compiler(false, types);
        first.libraryCount = libraryCount;
        first.run(body);
        Compiler c = new Compiler(true, types);
        c.limits = limits;
        c.libraryCount = libraryCount;
        int main = c.run(body);
        List<Diag> all = new ArrayList<>(parseDiags);
        all.addAll(c.diags);
        if (c.size > limits.size())
            all.add(new Diag(true, 1, 1, 1, "program_too_big", c.size + "/" + limits.size()));
        all.sort((a, b) -> a.line() != b.line() ? Integer.compare(a.line(), b.line()) : Integer.compare(a.col(), b.col()));
        boolean[] constant = new boolean[c.globals.size()];
        for (int i = 0; i < constant.length; i++)
            constant[i] = c.constGlobals.contains(c.globals.get(i));
        return new Program(c.fns.toArray(Program.Fn[]::new), c.consts.toArray(), c.globals.toArray(String[]::new), constant,
                c.whens.toArray(Program.When[]::new), main, c.size, source, List.copyOf(all));
    }

    private void error(At at, String key, Object arg) {
        if (checking)
            diags.add(Diag.error(at, key, arg));
    }

    private void warn(At at, String key, Object arg) {
        if (checking)
            diags.add(Diag.warn(at, key, arg));
    }

    // --- scopes ---------------------------------------------------------------------------------

    private enum Kind { MAIN, HANDLER, FUNCTION }

    private final class Scope {
        final Scope outer;
        final Kind kind;
        final Object typeKey;
        final Map<String, Integer> locals = new HashMap<>();
        final Set<String> constLocals = new HashSet<>();
        final Set<String> declaredGlobal = new HashSet<>();
        final List<Integer> capFrom = new ArrayList<>(), capTo = new ArrayList<>();
        final String selfName;
        final List<Integer> code = new ArrayList<>(), lines = new ArrayList<>();
        final List<Loop> loops = new ArrayList<>();
        int slots;
        int line = 1;

        Scope(Scope outer, Kind kind, Object typeKey, String selfName) {
            this.outer = outer;
            this.kind = kind;
            this.typeKey = typeKey;
            this.selfName = selfName;
        }

        int newSlot() {
            return slots++;
        }

        int local(String name) {
            return locals.computeIfAbsent(name, n -> newSlot());
        }

        /** The slot of {@code name} here, capturing it from an enclosing function if needed; -1 if no enclosing code has it. */
        int find(String name) {
            Integer s = locals.get(name);
            if (s != null)
                return s;
            if (outer == null || kind != Kind.FUNCTION || name.equals(selfName))
                return -1;
            int from = outer.find(name);
            if (from < 0)
                return -1;
            int to = newSlot();
            locals.put(name, to);
            capFrom.add(from);
            capTo.add(to);
            return to;
        }

        Map<String, Ty> types() {
            return types.computeIfAbsent(typeKey, k -> new HashMap<>());
        }
    }

    private record Loop(List<Integer> breaks, List<Integer> continues) {
    }

    private Scope scope;

    // --- emission -------------------------------------------------------------------------------

    private void emit(int op, int... operands) {
        scope.code.add(op);
        scope.lines.add(scope.line);
        for (int o : operands) {
            scope.code.add(o);
            scope.lines.add(scope.line);
        }
        size++;
    }

    private int here() {
        return scope.code.size();
    }

    /** Emits a jump with its target to be patched; returns the operand's index. */
    private int jump(int op) {
        emit(op, -1);
        return here() - 1;
    }

    private void patch(int operandIndex) {
        scope.code.set(operandIndex, here());
    }

    private int constant(Object value) {
        Object key = value instanceof Values.Num n ? n : value;
        Integer i = constIndex.get(key);
        if (i != null)
            return i;
        consts.add(value);
        constIndex.put(key, consts.size() - 1);
        return consts.size() - 1;
    }

    private int finish(Scope s, String name, int params) {
        Program.Fn fn = new Program.Fn(name, params, s.slots, s.code.stream().mapToInt(Integer::intValue).toArray(),
                s.lines.stream().mapToInt(Integer::intValue).toArray(), s.capFrom.stream().mapToInt(Integer::intValue).toArray(),
                s.capTo.stream().mapToInt(Integer::intValue).toArray());
        fns.add(fn);
        return fns.size() - 1;
    }

    // --- program --------------------------------------------------------------------------------

    private int run(List<Stmt> body) {
        collectGlobals(body, true);
        // Reserve the main function's index first so the fn list stays stable between passes.
        scope = new Scope(null, Kind.MAIN, body, null);
        boolean check = checking;
        for (int i = 0; i < body.size(); i++) {
            checking = check && i >= libraryCount;
            statement(body.get(i), true);
        }
        checking = check;
        emit(Program.CONST, constant(Values.NONE));
        emit(Program.RET);
        return finish(scope, "main", 0);
    }

    private void addGlobal(String name) {
        if (!globalIndex.containsKey(name)) {
            globalIndex.put(name, globals.size());
            globals.add(name);
        }
    }

    /** Every name the top level and its {@code when} bodies assign, every top-level function and constant, every {@code global}. */
    private void collectGlobals(List<Stmt> body, boolean top) {
        for (Stmt s : body)
            switch (s) {
                case Assign a when a.target() instanceof Name n && top -> addGlobal(n.name());
                case Const c when top -> {
                    addGlobal(c.name());
                    constGlobals.add(c.name());
                }
                case FuncDecl f when f.target() instanceof Name n && top -> addGlobal(n.name());
                case Global g -> g.names().forEach(this::addGlobal);
                case If i -> {
                    i.blocks().forEach(b -> collectGlobals(b, top));
                    if (i.otherwise() != null)
                        collectGlobals(i.otherwise(), top);
                }
                case While w -> collectGlobals(w.body(), top);
                case ForNum f -> collectGlobals(f.body(), top);
                case ForIn f -> collectGlobals(f.body(), top);
                case When w -> collectGlobals(w.body(), top);
                case Match m -> {
                    m.cases().forEach(c -> collectGlobals(c.body(), top));
                    if (m.otherwise() != null)
                        collectGlobals(m.otherwise(), top);
                }
                case FuncDecl f -> collectNested(f.fn().body());
                default -> {
                }
            }
    }

    /** Inside a function only {@code global} declarations make globals. */
    private void collectNested(List<Stmt> body) {
        for (Stmt s : body)
            switch (s) {
                case Global g -> g.names().forEach(this::addGlobal);
                case If i -> {
                    i.blocks().forEach(this::collectNested);
                    if (i.otherwise() != null)
                        collectNested(i.otherwise());
                }
                case While w -> collectNested(w.body());
                case ForNum f -> collectNested(f.body());
                case ForIn f -> collectNested(f.body());
                case Match m -> {
                    m.cases().forEach(c -> collectNested(c.body()));
                    if (m.otherwise() != null)
                        collectNested(m.otherwise());
                }
                case FuncDecl f -> collectNested(f.fn().body());
                default -> {
                }
            }
    }

    // --- statements -----------------------------------------------------------------------------

    private void block(List<Stmt> body) {
        for (Stmt s : body)
            statement(s, false);
    }

    private void statement(Stmt s, boolean top) {
        scope.line = s.at().line();
        switch (s) {
            case Assign a -> assign(a);
            case ExprStmt e -> {
                expr(e.expr());
                emit(Program.POP);
            }
            case If i -> {
                List<Integer> ends = new ArrayList<>();
                for (int k = 0; k < i.conds().size(); k++) {
                    condition(i.conds().get(k));
                    int skip = jump(Program.JMPF);
                    block(i.blocks().get(k));
                    ends.add(jump(Program.JMP));
                    patch(skip);
                }
                if (i.otherwise() != null)
                    block(i.otherwise());
                ends.forEach(this::patch);
            }
            case While w -> {
                int top0 = here();
                condition(w.cond());
                int exit = jump(Program.JMPF);
                Loop loop = loop(w.body());
                emit(Program.JMP, top0);
                patchLoop(loop, top0);
                patch(exit);
            }
            case ForNum f -> forNum(f);
            case ForIn f -> forIn(f);
            case FuncDecl f -> funcDecl(f);
            case Return r -> {
                if (r.value() != null)
                    expr(r.value());
                else
                    emit(Program.CONST, constant(Values.NONE));
                emit(Program.RET);
            }
            case Break b -> {
                if (scope.loops.isEmpty())
                    error(b.at(), "break_outside_loop", null);
                else
                    scope.loops.get(scope.loops.size() - 1).breaks.add(jump(Program.JMP));
            }
            case Continue c -> {
                if (scope.loops.isEmpty())
                    error(c.at(), "continue_outside_loop", null);
                else
                    scope.loops.get(scope.loops.size() - 1).continues.add(jump(Program.JMP));
            }
            case When w -> when(w, top);
            case Match m -> match(m);
            case Const c -> {
                Ty t = expr(c.value());
                if (scope.kind == Kind.MAIN && globalIndex.containsKey(c.name())) {
                    record(c.name(), t, true);
                    emit(Program.STOREG, globalIndex.get(c.name()));
                } else {
                    if (scope.locals.containsKey(c.name()))
                        error(c.at(), "const_assign", c.name());
                    scope.constLocals.add(c.name());
                    record(c.name(), t, false);
                    emit(Program.STOREL, scope.local(c.name()));
                }
            }
            case Global g -> {
                if (scope.kind == Kind.FUNCTION)
                    scope.declaredGlobal.addAll(g.names());
            }
        }
    }

    private Loop loop(List<Stmt> body) {
        Loop loop = new Loop(new ArrayList<>(), new ArrayList<>());
        scope.loops.add(loop);
        block(body);
        scope.loops.remove(scope.loops.size() - 1);
        return loop;
    }

    /** Points a loop's continues at {@code cont} and its breaks at the code that follows now. */
    private void patchLoop(Loop loop, int cont) {
        for (int c : loop.continues)
            scope.code.set(c, cont);
        loop.breaks.forEach(this::patch);
    }

    private void forNum(ForNum f) {
        if (globalIndex.containsKey(f.var()) && scope.kind != Kind.FUNCTION)
            warn(f.at(), "loop_var_shadows", f.var());
        Ty from = expr(f.from());
        int i = scope.local(f.var());
        emit(Program.STOREL, i);
        Ty to = expr(f.to());
        sameDim(f.to().at(), from, to);
        int lim = scope.newSlot();
        emit(Program.STOREL, lim);
        if (f.step() != null) {
            sameDim(f.step().at(), from, expr(f.step()));
        } else {
            Dim d = from.isNum() ? from.dim() : Dim.NONE;
            emit(Program.CONST, constant(new Values.Num(1, d, 0)));
        }
        int step = scope.newSlot();
        emit(Program.STOREL, step);
        record(f.var(), from, false);
        int top = here();
        emit(Program.FORTEST, i, lim, step, -1);
        int exit = here() - 1;
        Loop loop = loop(f.body());
        int cont = here();
        emit(Program.FORSTEP, i, step);
        emit(Program.JMP, top);
        patchLoop(loop, cont);
        patch(exit);
    }

    private void forIn(ForIn f) {
        Ty t = expr(f.table());
        if (t.known() && t.kind() != Ty.TABLE_K)
            error(f.table().at(), "not_table", t.describe());
        int it = scope.newSlot();
        emit(Program.ITERPREP, it);
        int k = f.key() == null ? scope.newSlot() : scope.local(f.key());
        int v = scope.local(f.value());
        record(f.value(), Ty.ANY, false);
        if (f.key() != null)
            record(f.key(), Ty.ANY, false);
        int top = here();
        emit(Program.ITERNEXT, it, k, v, -1);
        int exit = here() - 1;
        Loop loop = loop(f.body());
        emit(Program.JMP, top);
        patchLoop(loop, top);
        patch(exit);
    }

    private void match(Match m) {
        expr(m.subject());
        int tmp = scope.newSlot();
        emit(Program.STOREL, tmp);
        List<Integer> ends = new ArrayList<>();
        for (Case c : m.cases()) {
            List<Integer> toBody = new ArrayList<>();
            int next = -1;
            for (int k = 0; k < c.values().size(); k++) {
                emit(Program.LOADL, tmp);
                expr(c.values().get(k));
                emit(Program.EQ);
                next = jump(Program.JMPF);
                if (k < c.values().size() - 1) {
                    toBody.add(jump(Program.JMP));
                    patch(next);
                }
            }
            toBody.forEach(this::patch);
            block(c.body());
            ends.add(jump(Program.JMP));
            patch(next);
        }
        if (m.otherwise() != null)
            block(m.otherwise());
        ends.forEach(this::patch);
    }

    private void when(When w, boolean top) {
        if (!top || scope.kind != Kind.MAIN) {
            error(w.at(), "when_top_level", null);
            return;
        }
        Scope outer = scope;
        scope = new Scope(null, Kind.HANDLER, w.cond(), null);
        scope.line = w.at().line();
        condition(w.cond());
        emit(Program.RET);
        int cond = finish(scope, "when", 0);
        scope = new Scope(null, Kind.HANDLER, w, null);
        scope.line = w.at().line();
        block(w.body());
        emit(Program.CONST, constant(Values.NONE));
        emit(Program.RET);
        int body = finish(scope, "when", 0);
        scope = outer;
        whens.add(new Program.When(cond, body, w.at().line()));
    }

    private void funcDecl(FuncDecl f) {
        if (f.exported() && !limits.library())
            error(f.at(), "global_needs_library", f.target() instanceof Name n ? n.name() : "");
        if (f.exported() && scope.kind != Kind.MAIN)
            error(f.at(), "global_function_top_level", "");
        if (f.target() instanceof Name n) {
            boolean local = scope.kind == Kind.FUNCTION && !scope.declaredGlobal.contains(n.name());
            closure(f.fn(), local ? n.name() : null);
            if (local) {
                record(n.name(), Ty.FN, false);
                emit(Program.STOREL, scope.local(n.name()));
            } else
                storeName(n, Ty.FN, f.at());
        } else {
            Field fld = (Field) f.target();
            writePath(fld.object());
            closure(f.fn(), null);
            emit(Program.SETF, constant(fld.name()));
        }
    }

    private void closure(FuncLit fn, String selfName) {
        Scope outer = scope;
        scope = new Scope(outer, Kind.FUNCTION, fn, selfName);
        scope.line = fn.at().line();
        Set<String> seen = new HashSet<>();
        for (String p : fn.params()) {
            if (!seen.add(p))
                error(fn.at(), "duplicate_param", p);
            scope.local(p);
            record(p, Ty.ANY, false);
        }
        block(fn.body());
        emit(Program.CONST, constant(Values.NONE));
        emit(Program.RET);
        Scope inner = scope;
        scope = outer;
        int index = finish(inner, fn.name() == null ? "function" : fn.name(), fn.params().size());
        emit(Program.CLOSURE, index);
    }

    private void assign(Assign a) {
        Expr target = a.target();
        if (target instanceof Name n) {
            if (n.name().equals("self") || n.name().equals("events") || n.name().equals("argv")) {
                error(n.at(), "reserved_name", n.name());
                return;
            }
            Ty t;
            if (a.op().equals("=")) {
                t = expr(a.value());
            } else {
                Ty cur = loadName(n);
                Ty v = expr(a.value());
                t = arith(a.at(), a.op().substring(0, 1), cur, v);
            }
            storeName(n, t, a.at());
        } else if (target instanceof Field f) {
            writePath(f.object());
            if (a.op().equals("=")) {
                expr(a.value());
            } else {
                emit(Program.DUP);
                emit(Program.GETF, constant(f.name()));
                Ty v = expr(a.value());
                arith(a.at(), a.op().substring(0, 1), Ty.ANY, v);
            }
            emit(Program.SETF, constant(f.name()));
        } else if (target instanceof Index i) {
            writePath(i.object());
            expr(i.key());
            if (a.op().equals("=")) {
                expr(a.value());
            } else {
                emit(Program.DUP2);
                emit(Program.GETI);
                Ty v = expr(a.value());
                arith(a.at(), a.op().substring(0, 1), Ty.ANY, v);
            }
            emit(Program.SETI);
        }
    }

    /** Pushes the table a path names, each step made writable, so a write through it changes only this copy. */
    private void writePath(Expr e) {
        switch (e) {
            case Field f -> {
                writePath(f.object());
                emit(Program.GETFW, constant(f.name()));
            }
            case Index i -> {
                writePath(i.object());
                expr(i.key());
                emit(Program.GETIW);
            }
            default -> expr(e);
        }
    }

    private void storeName(Name n, Ty t, At at) {
        String name = n.name();
        Integer slot = scope.locals.get(name);
        if (slot != null) {
            if (scope.constLocals.contains(name))
                error(at, "const_assign", name);
            record(name, t, false);
            emit(Program.STOREL, slot);
            return;
        }
        boolean global = globalIndex.containsKey(name) && (scope.kind != Kind.FUNCTION || scope.declaredGlobal.contains(name));
        if (global) {
            if (constGlobals.contains(name))
                error(at, "const_assign", name);
            record(name, t, true);
            emit(Program.STOREG, globalIndex.get(name));
            return;
        }
        if (globalIndex.containsKey(name))
            warn(at, "local_shadows_global", name);
        record(name, t, false);
        emit(Program.STOREL, scope.local(name));
    }

    private void record(String name, Ty t, boolean global) {
        if (checking)
            return;
        Map<String, Ty> m = global ? types.computeIfAbsent(this.getClass(), k -> new HashMap<>()) : scope.types();
        m.merge(name, t, Ty::join);
    }

    private Ty typeOf(String name, boolean global) {
        Map<String, Ty> m = global ? types.get(this.getClass()) : scope.types();
        Ty t = m == null ? null : m.get(name);
        return t == null ? Ty.ANY : t;
    }

    // --- expressions ----------------------------------------------------------------------------

    private void condition(Expr e) {
        Ty t = expr(e);
        if (t.known() && t.kind() != Ty.BOOL_K)
            error(e.at(), "not_boolean", t.describe());
    }

    private Ty loadName(Name n) {
        String name = n.name();
        if (name.equals("self")) {
            emit(Program.HANDLE, Values.Handle.SELF.ordinal());
            return Ty.ANY;
        }
        if (name.equals("events")) {
            emit(Program.HANDLE, Values.Handle.EVENTS.ordinal());
            return Ty.ANY;
        }
        if (name.equals("argv")) {
            emit(Program.HANDLE, Values.Handle.ARGV.ordinal());
            return Ty.TABLE;
        }
        int slot = scope.find(name);
        if (slot >= 0) {
            emit(Program.LOADL, slot);
            return scope.kind == Kind.FUNCTION && scope.capTo.contains(slot) ? Ty.ANY : typeOf(name, false);
        }
        if (name.equals(scope.selfName)) {
            emit(Program.LOADSELF);
            return Ty.FN;
        }
        Integer g = globalIndex.get(name);
        if (g != null) {
            emit(Program.LOADG, g);
            return typeOf(name, true);
        }
        Lib.Fn lib = Lib.named(name);
        if (lib != null) {
            emit(Program.BUILTINV, lib.id());
            return Ty.FN;
        }
        error(n.at(), name.equals(NodeGraph.EMPTY) ? "empty_input" : "unknown_name", name);
        emit(Program.CONST, constant(Values.NONE));
        return Ty.ANY;
    }

    private Ty expr(Expr e) {
        switch (e) {
            case Num n -> {
                emit(Program.CONST, constant(new Values.Num(n.value(), n.dim(), 0)));
                return Ty.num(n.dim());
            }
            case Str s -> {
                if (s.parts().size() == 1 && s.parts().get(0) instanceof String text) {
                    emit(Program.CONST, constant(text));
                    return Ty.TEXT;
                }
                for (Object part : s.parts()) {
                    if (part instanceof String text)
                        emit(Program.CONST, constant(text));
                    else
                        expr((Expr) part);
                }
                emit(Program.STR, s.parts().size());
                return Ty.TEXT;
            }
            case Bool b -> {
                emit(Program.CONST, constant(b.value()));
                return Ty.BOOL;
            }
            case NoneLit nl -> {
                emit(Program.CONST, constant(Values.NONE));
                return Ty.NONE;
            }
            case Name n -> {
                return loadName(n);
            }
            case Field f -> {
                expr(f.object());
                emit(Program.GETF, constant(f.name()));
                return Ty.ANY;
            }
            case Index i -> {
                expr(i.object());
                expr(i.key());
                emit(Program.GETI);
                return Ty.ANY;
            }
            case Call c -> {
                return call(c);
            }
            case MethodCall m -> {
                expr(m.object());
                for (Expr a : m.args())
                    expr(a);
                emit(Program.CALLM, constant(m.name()), m.args().size());
                return Ty.ANY;
            }
            case Binary b -> {
                Ty l = expr(b.left());
                Ty r = expr(b.right());
                return binary(b, l, r);
            }
            case Logic l -> {
                Ty a = expr(l.left());
                if (!l.op().equals("??") && a.known() && a.kind() != Ty.BOOL_K)
                    error(l.left().at(), "not_boolean", a.describe());
                int skip = jump(l.op().equals("and") ? Program.JMPFK : l.op().equals("or") ? Program.JMPTK : Program.JMPNN);
                Ty b = expr(l.right());
                if (!l.op().equals("??") && b.known() && b.kind() != Ty.BOOL_K)
                    error(l.right().at(), "not_boolean", b.describe());
                patch(skip);
                return l.op().equals("??") ? (a.kind() == Ty.NONE_K ? b : a.join(b)) : Ty.BOOL;
            }
            case Unary u -> {
                Ty t = expr(u.operand());
                if (u.op().equals("not")) {
                    if (t.known() && t.kind() != Ty.BOOL_K)
                        error(u.at(), "not_boolean", t.describe());
                    emit(Program.NOT);
                    return Ty.BOOL;
                }
                if (t.known() && !t.isNum())
                    error(u.at(), "not_number", t.describe());
                emit(Program.NEG);
                return t;
            }
            case IfExpr i -> {
                condition(i.cond());
                int other = jump(Program.JMPF);
                Ty a = expr(i.then());
                int end = jump(Program.JMP);
                patch(other);
                Ty b = expr(i.otherwise());
                patch(end);
                return a.join(b);
            }
            case TableLit t -> {
                emit(Program.NEWT);
                for (Entry entry : t.entries()) {
                    if (entry.key() == null) {
                        expr(entry.value());
                        emit(Program.TADD);
                    } else {
                        expr(entry.key());
                        expr(entry.value());
                        emit(Program.TPUT);
                    }
                }
                return Ty.TABLE;
            }
            case FuncLit f -> {
                closure(f, null);
                return Ty.FN;
            }
        }
    }

    private Ty call(Call c) {
        if (c.fn() instanceof Name n && scope.find(n.name()) < 0 && !globalIndex.containsKey(n.name()) && !n.name().equals(scope.selfName)) {
            Lib.Fn lib = Lib.named(n.name());
            if (lib != null)
                return builtin(c, lib);
        }
        Ty f = expr(c.fn());
        if (f.known() && f.kind() != Ty.FN_K)
            error(c.fn().at(), "not_function", f.describe());
        for (Expr a : c.args())
            expr(a);
        emit(Program.CALL, c.args().size());
        return Ty.ANY;
    }

    private Ty builtin(Call c, Lib.Fn lib) {
        List<Expr> args = c.args();
        if (args.size() < lib.min() || args.size() > lib.max()) {
            error(c.at(), "wrong_arg_count", lib.name());
            return Ty.ANY;
        }
        if (lib.id() == Lib.AVG || lib.id() == Lib.DELTA) {
            if (!(args.get(0) instanceof MethodCall m) || !m.args().isEmpty()) {
                error(args.get(0).at(), "history_needs_reading", lib.name());
                return Ty.ANY;
            }
            expr(m.object());
            emit(Program.CONST, constant(m.name()));
            Ty d = expr(args.get(1));
            if (d.isNum() && !d.dim().isTime())
                error(args.get(1).at(), "needs_time", d.describe());
            emit(Program.CONST, constant(new Values.Num(historySites++, Dim.NONE, 0)));
            emit(Program.CALLB, lib.id(), 4);
            return Ty.ANY;
        }
        Ty first = null;
        for (int k = 0; k < args.size(); k++) {
            Ty t = k == 0 && Lib.mutates(lib.id()) ? writeArg(args.get(k)) : expr(args.get(k));
            if (k == 0)
                first = t;
        }
        if (lib.id() == Lib.SLEEP && first.isNum() && !first.dim().isTime())
            error(args.get(0).at(), "needs_time", first.describe());
        if (lib.id() == Lib.ASSERT && first.known() && first.kind() != Ty.BOOL_K)
            error(args.get(0).at(), "not_boolean", first.describe());
        emit(Program.CALLB, lib.id(), args.size());
        return switch (lib.ret()) {
            case NUM -> Ty.num(Dim.NONE).equals(first) ? Ty.PLAIN : Ty.ANY;
            case PLAIN -> Ty.PLAIN;
            case BOOL -> Ty.BOOL;
            case TEXT -> Ty.TEXT;
            case TABLE -> Ty.TABLE;
            case NONE -> Ty.NONE;
            case SAME -> first != null && first.isNum() ? first : Ty.ANY;
            case DEVICE -> Ty.ANY;
            default -> Ty.ANY;
        };
    }

    private Ty writeArg(Expr e) {
        if (e instanceof Field || e instanceof Index) {
            writePath(e);
            return Ty.ANY;
        }
        return expr(e);
    }

    private Ty binary(Binary b, Ty l, Ty r) {
        String op = b.op();
        switch (op) {
            case "..":
                for (Ty t : new Ty[] { l, r })
                    if (t.kind() == Ty.TABLE_K || t.kind() == Ty.FN_K)
                        error(b.at(), "cannot_join", t.describe());
                emit(Program.CONCAT);
                return Ty.TEXT;
            case "==", "!=":
                if (l.isNum() && r.isNum() && l.dim() != r.dim())
                    error(b.at(), "dim_mismatch", l.describe() + " / " + r.describe());
                emit(op.equals("==") ? Program.EQ : Program.NE);
                return Ty.BOOL;
            case "<", ">", "<=", ">=":
                if (l.isNum() && r.isNum() && l.dim() != r.dim())
                    error(b.at(), "dim_mismatch", l.describe() + " / " + r.describe());
                else if (l.known() && r.known() && !(l.isNum() && r.isNum()) && !(l.kind() == Ty.TEXT_K && r.kind() == Ty.TEXT_K))
                    error(b.at(), "cannot_compare", l.describe() + " / " + r.describe());
                emit(switch (op) {
                    case "<" -> Program.LT;
                    case ">" -> Program.GT;
                    case "<=" -> Program.LE;
                    default -> Program.GE;
                });
                return Ty.BOOL;
            default:
                return arith(b.at(), op, l, r);
        }
    }

    private Ty arith(At at, String op, Ty l, Ty r) {
        for (Ty t : new Ty[] { l, r })
            if (t.known() && !t.isNum()) {
                error(at, t.kind() == Ty.TEXT_K && op.equals("+") ? "plus_on_text" : "not_number", t.describe());
                l = Ty.ANY;
            }
        Ty out = Ty.ANY;
        switch (op) {
            case "+", "-" -> {
                if (l.isNum() && r.isNum()) {
                    if (l.dim() != r.dim())
                        error(at, "dim_mismatch", l.describe() + " / " + r.describe());
                    else
                        out = l;
                }
                emit(op.equals("+") ? Program.ADD : Program.SUB);
            }
            case "*" -> {
                if (l.isNum() && r.isNum())
                    out = Ty.num(l.dim().times(r.dim()));
                emit(Program.MUL);
            }
            case "/", "//" -> {
                if (l.isNum() && r.isNum())
                    out = Ty.num(l.dim().over(r.dim()));
                emit(op.equals("/") ? Program.DIV : Program.IDIV);
            }
            case "%" -> {
                if (l.isNum() && r.isNum() && !r.dim().plain() && l.dim() != r.dim())
                    error(at, "dim_mismatch", l.describe() + " / " + r.describe());
                out = l.isNum() ? l : Ty.ANY;
                emit(Program.MOD);
            }
            case "^" -> {
                if (r.isNum() && !r.dim().plain())
                    error(at, "exponent_has_unit", r.describe());
                out = l.isNum() && l.dim().plain() ? l : Ty.ANY;
                emit(Program.POW);
            }
            default -> {
            }
        }
        return out;
    }

    private void sameDim(At at, Ty a, Ty b) {
        if (a.isNum() && b.isNum() && a.dim() != b.dim())
            error(at, "dim_mismatch", a.describe() + " / " + b.describe());
    }
}

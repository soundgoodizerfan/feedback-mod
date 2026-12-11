// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.List;

/**
 * A compiled Feedtape program: the intermediate representation (IR) both the text compiler and the node editor
 * produce, and the only thing the runtime runs. Functions hold flat {@code int} code (an opcode then its operands);
 * constants live in one pool. Never saved: a host keeps the source and compiles it again.
 */
public final class Program {

    /** Opcodes. Operands follow inline; the comment gives them. */
    public static final int
            CONST = 0,      // k: push consts[k]
            LOADL = 1,      // slot
            STOREL = 2,     // slot (copies a table)
            LOADG = 3,      // global
            STOREG = 4,     // global (copies a table)
            LOADSELF = 5,   // the running closure (a local function calling itself)
            GETF = 6,       // k: object.name
            SETF = 7,       // k: object.name = value (object, value popped)
            GETI = 8,       // object[key]
            SETI = 9,       // object[key] = value
            NEWT = 10,      // push an empty table
            TPUT = 11,      // table key value -> table (literal entry)
            TADD = 12,      // table value -> table (positional literal entry)
            ADD = 13, SUB = 14, MUL = 15, DIV = 16, IDIV = 17, MOD = 18, POW = 19, CONCAT = 20,
            EQ = 21, NE = 22, LT = 23, LE = 24, GT = 25, GE = 26,
            NEG = 27, NOT = 28,
            JMP = 29,       // target
            JMPF = 30,      // target: pop a boolean, jump if false
            JMPFK = 31,     // target: `and` -- if false, keep it and jump; else pop
            JMPTK = 32,     // target: `or`
            JMPNN = 33,     // target: `??` -- if not none, keep it and jump; else pop
            CALL = 34,      // nargs: function below its arguments
            CALLB = 35,     // builtin nargs
            CALLM = 36,     // k nargs: object below its arguments, method name consts[k]
            RET = 37,       // return the top value
            CLOSURE = 38,   // fn: make a closure, capturing by copy
            POP = 39,
            DUP = 40,
            FORTEST = 41,   // i limit step target: jump past the loop when done
            FORSTEP = 42,   // i step
            ITERPREP = 43,  // slot: pop a table, store an iterator in slot
            ITERNEXT = 44,  // iter key value target: next pair, or jump when done
            BUILTINV = 45,  // builtin: push a library function as a value
            HANDLE = 46,    // handle ordinal: self or events
            STR = 47,       // n: join n values as text (string interpolation)
            DUP2 = 48,      // duplicate the top two
            HALT = 49,      // end the running task's code
            GETFW = 50,     // k: object.name, the object made writable first (a path being assigned through)
            GETIW = 51;     // object[key], likewise

    /** Operand count of each opcode, for walking code. */
    static final int[] WIDTH = new int[52];

    static {
        for (int op : new int[] { CONST, LOADL, STOREL, LOADG, STOREG, GETF, SETF, JMP, JMPF, JMPFK, JMPTK, JMPNN, CALL, CLOSURE,
                ITERPREP, BUILTINV, HANDLE, STR, GETFW })
            WIDTH[op] = 1;
        for (int op : new int[] { CALLB, CALLM, FORSTEP })
            WIDTH[op] = 2;
        WIDTH[FORTEST] = 4;
        WIDTH[ITERNEXT] = 4;
    }

    /** Whether an opcode costs work (spec §12: one op is roughly a maths step, compare, read, call or loop turn). */
    static boolean costs(int op) {
        return !(op == CONST || op == LOADL || op == LOADG || op == LOADSELF || op == POP || op == DUP || op == BUILTINV || op == HANDLE
                || op == DUP2 || op == JMPFK || op == JMPTK || op == JMPNN);
    }

    /**
     * One function. Slots: parameters first, then captured values ({@code capTo}), then locals. {@code capFrom} names the
     * slots of the enclosing function a closure copies when it is made.
     */
    public record Fn(String name, int params, int slots, int[] code, int[] lines, int[] capFrom, int[] capTo) {
    }

    /** A top-level {@code when}: its condition and its body, each a function of no parameters. */
    public record When(int cond, int body, int line) {
    }

    public final Fn[] fns;
    public final Object[] consts;
    public final String[] globals;
    public final boolean[] constant;
    public final When[] whens;
    public final int main;
    /** Instructions in the whole program: what Card Racks hold (spec §12). */
    public final int size;
    public final String source;
    public final List<Diag> diags;

    Program(Fn[] fns, Object[] consts, String[] globals, boolean[] constant, When[] whens, int main, int size, String source, List<Diag> diags) {
        this.fns = fns;
        this.consts = consts;
        this.globals = globals;
        this.constant = constant;
        this.whens = whens;
        this.main = main;
        this.size = size;
        this.source = source;
        this.diags = diags;
    }

    /** Whether any finding refuses running. */
    public boolean runnable() {
        return diags.stream().noneMatch(Diag::error);
    }

    public Diag firstError() {
        return diags.stream().filter(Diag::error).findFirst().orElse(null);
    }

    public int global(String name) {
        for (int i = 0; i < globals.length; i++)
            if (globals[i].equals(name))
                return i;
        return -1;
    }
}

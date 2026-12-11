// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.Arrays;

/**
 * One running strand of a program: the main code, a {@code when} handler, or a condition being checked. Its call
 * frames and value stack are plain arrays (frames kept as data, not Java recursion), so it can stop at any
 * instruction and go on next tick, and saving it is writing the arrays out.
 */
final class Task {

    /** Which code this task runs: {@link #MAIN}, {@link #CONDITION} or a handler's index. */
    static final int MAIN = -1, CONDITION = -2;

    final int kind;

    double[] n = new double[32];
    Object[] r = new Object[32];
    double[] res = new double[32];
    int sp;

    int[] fn = new int[4], pc = new int[4], base = new int[4];
    /** 1 where a frame was entered through {@code pcall}: an error stops there. */
    byte[] guard = new byte[4];
    Object[] closure = new Object[4];
    int fp;

    /** The host clock tick before which this task does not run ({@code sleep}). */
    long wake;
    boolean done;

    Task(int kind) {
        this.kind = kind;
    }

    void ensure(int slots) {
        if (sp + slots >= n.length) {
            int size = Math.max(n.length * 2, sp + slots + 8);
            n = Arrays.copyOf(n, size);
            r = Arrays.copyOf(r, size);
            res = Arrays.copyOf(res, size);
        }
    }

    void pushFrame(int f, int b, Object c, boolean guarded) {
        if (fp == fn.length) {
            int size = fn.length * 2;
            fn = Arrays.copyOf(fn, size);
            pc = Arrays.copyOf(pc, size);
            base = Arrays.copyOf(base, size);
            guard = Arrays.copyOf(guard, size);
            closure = Arrays.copyOf(closure, size);
        }
        fn[fp] = f;
        pc[fp] = 0;
        base[fp] = b;
        guard[fp] = (byte) (guarded ? 1 : 0);
        closure[fp] = c;
        fp++;
    }

    void push(double v, Object tag, double resolution) {
        ensure(1);
        n[sp] = v;
        r[sp] = tag;
        res[sp] = resolution;
        sp++;
    }

    void pushTag(Object tag) {
        push(0, tag, 0);
    }
}

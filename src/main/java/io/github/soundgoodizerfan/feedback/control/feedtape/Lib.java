// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.HashMap;
import java.util.Map;

/**
 * Feedtape's standard library as the compiler sees it: each function's id, how many arguments it takes and what it
 * returns (for the compile-time checks). The interpreter ({@link Vm}) runs them. Every controller has all of them
 * (spec §1: hardware sets capacity, never features).
 */
public final class Lib {

    private Lib() {
    }

    /** What a library function returns, as far as the compiler can tell. */
    enum Ret { ANY, NUM, PLAIN, BOOL, TEXT, TABLE, NONE, SAME, DEVICE }

    record Fn(int id, String name, int min, int max, Ret ret) {
    }

    public static final int PRINT = 0, LEN = 1, SUB = 2, UPPER = 3, LOWER = 4, CONTAINS = 5, SPLIT = 6, PAD = 7, ADD = 8, REMOVE = 9,
            HAS = 10, SORT = 11, MIN = 12, MAX = 13, TYPE = 14, UNITOF = 15, ABS = 16, CLAMP = 17, ROUND = 18, FLOOR = 19, CEIL = 20,
            SQRT = 21, LERP = 22, MAP = 23, RANDOM = 24, NUM = 25, TEXT = 26, SLEEP = 27, ASSERT = 28, PCALL = 29, ERROR = 30,
            SHARE = 31, LINK = 32, FIND = 33, AVG = 34, DELTA = 35, PAGE = 36;

    static final Fn[] ALL = {
            new Fn(PRINT, "print", 0, 16, Ret.NONE),
            new Fn(LEN, "len", 1, 1, Ret.PLAIN),
            new Fn(SUB, "sub", 2, 3, Ret.TEXT),
            new Fn(UPPER, "upper", 1, 1, Ret.TEXT),
            new Fn(LOWER, "lower", 1, 1, Ret.TEXT),
            new Fn(CONTAINS, "contains", 2, 2, Ret.BOOL),
            new Fn(SPLIT, "split", 2, 2, Ret.TABLE),
            new Fn(PAD, "pad", 2, 3, Ret.TEXT),
            new Fn(ADD, "add", 2, 3, Ret.NONE),
            new Fn(REMOVE, "remove", 1, 2, Ret.ANY),
            new Fn(HAS, "has", 2, 2, Ret.BOOL),
            new Fn(SORT, "sort", 1, 2, Ret.NONE),
            new Fn(MIN, "min", 1, 16, Ret.SAME),
            new Fn(MAX, "max", 1, 16, Ret.SAME),
            new Fn(TYPE, "type", 1, 1, Ret.TEXT),
            new Fn(UNITOF, "unitof", 1, 1, Ret.TEXT),
            new Fn(ABS, "abs", 1, 1, Ret.SAME),
            new Fn(CLAMP, "clamp", 3, 3, Ret.SAME),
            new Fn(ROUND, "round", 1, 2, Ret.SAME),
            new Fn(FLOOR, "floor", 1, 1, Ret.SAME),
            new Fn(CEIL, "ceil", 1, 1, Ret.SAME),
            new Fn(SQRT, "sqrt", 1, 1, Ret.NUM),
            new Fn(LERP, "lerp", 3, 3, Ret.SAME),
            new Fn(MAP, "map", 5, 5, Ret.NUM),
            new Fn(RANDOM, "random", 0, 2, Ret.PLAIN),
            new Fn(NUM, "num", 1, 1, Ret.PLAIN),
            new Fn(TEXT, "text", 1, 1, Ret.TEXT),
            new Fn(SLEEP, "sleep", 1, 1, Ret.NONE),
            new Fn(ASSERT, "assert", 1, 2, Ret.NONE),
            new Fn(PCALL, "pcall", 1, 8, Ret.TABLE),
            new Fn(ERROR, "error", 1, 1, Ret.NONE),
            new Fn(SHARE, "share", 1, 1, Ret.TABLE),
            new Fn(LINK, "link", 1, 1, Ret.DEVICE),
            new Fn(FIND, "find", 0, 1, Ret.TABLE),
            new Fn(AVG, "avg", 2, 2, Ret.NUM),
            new Fn(DELTA, "delta", 2, 2, Ret.NUM),
            new Fn(PAGE, "page", 1, 1, Ret.BOOL),
    };

    private static final Map<String, Fn> BY_NAME = new HashMap<>();

    static {
        for (Fn f : ALL)
            BY_NAME.put(f.name, f);
    }

    static Fn named(String name) {
        return BY_NAME.get(name);
    }

    /** Functions whose first argument is a table they change in place: it is passed as a path being written through. */
    static boolean mutates(int id) {
        return id == ADD || id == REMOVE || id == SORT;
    }

    /** The fewest arguments library function {@code name} takes (0 for an unknown name). */
    public static int minArgs(String name) {
        Fn f = BY_NAME.get(name);
        return f == null ? 0 : f.min();
    }

    /** Whether library function {@code name} gives no value, so the editor offers it as a statement. */
    public static boolean statement(String name) {
        Fn f = BY_NAME.get(name);
        // page() answers whether it went, and is mostly written for the sending
        return f != null && (f.ret() == Ret.NONE || f.id() == PAGE);
    }

    /** Every library name, for the editor's completion. */
    public static java.util.List<String> names() {
        return java.util.Arrays.stream(ALL).map(Fn::name).toList();
    }
}

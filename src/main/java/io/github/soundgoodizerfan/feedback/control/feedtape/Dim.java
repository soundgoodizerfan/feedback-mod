// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.control.feedtape;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The physical dimension of a Feedtape number: an exponent per base unit. The base units are the mod's own
 * ({@code core/unit/} and philosophy §21: Tu, Pu, Su, RPM, Wu, ...), with the tick as the base of time; this class
 * adds only the algebra a language needs (multiply, divide, compare) and the symbol table for literals, which
 * {@code core/unit/} deliberately leaves out. Interned: two equal dimensions are the same object, so a dimension
 * check is a reference compare and a number on the stack carries its dimension with no allocation.
 */
public final class Dim {

    /** Base symbols, in exponent order. Time's base is the tick; every other base is the mod's unit. */
    static final String[] BASES = { "t", "Tu", "Pu", "Su", "RPM", "Wu", "Fu", "St", "Mu", "mB", "Qu", "XPu", "Eu", "Work", "Ru", "A", "mm" };
    static final int TIME = 0;

    private static final Map<String, Dim> INTERNED = new HashMap<>();
    /** A plain number. */
    public static final Dim NONE = intern(new byte[BASES.length]);

    private final byte[] exp;
    private final String symbol;

    private Dim(byte[] exp) {
        this.exp = exp;
        this.symbol = buildSymbol(exp);
    }

    private static synchronized Dim intern(byte[] exp) {
        String key = Arrays.toString(exp);
        return INTERNED.computeIfAbsent(key, k -> new Dim(exp.clone()));
    }

    static Dim base(int index) {
        byte[] e = new byte[BASES.length];
        e[index] = 1;
        return intern(e);
    }

    public boolean plain() {
        return this == NONE;
    }

    public boolean isTime() {
        return this == base(TIME);
    }

    public Dim times(Dim o) {
        if (o == NONE)
            return this;
        if (this == NONE)
            return o;
        byte[] e = new byte[BASES.length];
        for (int i = 0; i < e.length; i++)
            e[i] = (byte) (exp[i] + o.exp[i]);
        return intern(e);
    }

    public Dim over(Dim o) {
        if (o == NONE)
            return this;
        byte[] e = new byte[BASES.length];
        for (int i = 0; i < e.length; i++)
            e[i] = (byte) (exp[i] - o.exp[i]);
        return intern(e);
    }

    /** Raised to a whole power (for {@code ^} with a whole literal exponent). */
    public Dim pow(int n) {
        if (this == NONE)
            return this;
        byte[] e = new byte[BASES.length];
        for (int i = 0; i < e.length; i++)
            e[i] = (byte) (exp[i] * n);
        return intern(e);
    }

    /** The square root's dimension, or null if an exponent is odd. */
    public Dim root() {
        byte[] e = new byte[BASES.length];
        for (int i = 0; i < e.length; i++) {
            if (exp[i] % 2 != 0)
                return null;
            e[i] = (byte) (exp[i] / 2);
        }
        return intern(e);
    }

    /** How the unit prints: {@code Tu}, {@code mB/t}, {@code Su·RPM}; empty for a plain number. */
    public String symbol() {
        return symbol;
    }

    @Override
    public String toString() {
        return symbol.isEmpty() ? "number" : symbol;
    }

    private static String buildSymbol(byte[] exp) {
        StringBuilder num = new StringBuilder(), den = new StringBuilder();
        for (int i = 0; i < exp.length; i++) {
            int e = exp[i];
            if (e == 0)
                continue;
            StringBuilder b = e > 0 ? num : den;
            if (b.length() > 0)
                b.append('·');
            b.append(BASES[i]);
            if (Math.abs(e) > 1)
                b.append('^').append(Math.abs(e));
        }
        if (den.length() == 0)
            return num.toString();
        return (num.length() == 0 ? "1" : num.toString()) + "/" + den;
    }

    // --- literal units ------------------------------------------------------------------------

    /** A unit symbol a literal may carry: its dimension and how many base units one of it is. */
    public record Unit(Dim dim, double scale) {
    }

    private static final Map<String, Unit> UNITS = new HashMap<>();

    static {
        for (int i = 0; i < BASES.length; i++)
            UNITS.put(BASES[i], new Unit(base(i), 1));
        Dim time = base(TIME);
        UNITS.put("s", new Unit(time, 20));
        UNITS.put("m", new Unit(time, 1200));
        UNITS.put("h", new Unit(time, 72000));
    }

    /**
     * The unit a symbol names, or null. Metric prefixes {@code k} and {@code M} are canon on every unit but time
     * ({@code kWork}, {@code MEu}); an exact symbol wins first ({@code mB}, {@code Mu}).
     */
    public static Unit unit(String symbol) {
        Unit u = UNITS.get(symbol);
        if (u != null || symbol.length() < 2)
            return u;
        double scale = symbol.charAt(0) == 'k' ? 1e3 : symbol.charAt(0) == 'M' ? 1e6 : 0;
        Unit rest = scale == 0 ? null : UNITS.get(symbol.substring(1));
        return rest == null || rest.dim.isTime() ? null : new Unit(rest.dim, rest.scale * scale);
    }

    /**
     * A compound symbol such as {@code mB/t} or {@code Su·RPM}: products with {@code ·} or {@code *}, one
     * {@code /} at most. Null if any part is unknown.
     */
    public static Unit parse(String text) {
        int slash = text.indexOf('/');
        Unit top = slash < 0 ? product(text) : slash == 0 ? new Unit(NONE, 1) : product(text.substring(0, slash));
        if (top == null || slash < 0)
            return top;
        Unit bottom = product(text.substring(slash + 1));
        return bottom == null ? null : new Unit(top.dim.over(bottom.dim), top.scale / bottom.scale);
    }

    private static Unit product(String text) {
        Dim dim = NONE;
        double scale = 1;
        for (String part : text.split("[·*]")) {
            Unit u = unit(part);
            if (u == null)
                return null;
            dim = dim.times(u.dim);
            scale *= u.scale;
        }
        return new Unit(dim, scale);
    }

    // --- persistence --------------------------------------------------------------------------

    byte[] exponents() {
        return exp.clone();
    }

    static Dim of(byte[] exp) {
        if (exp.length != BASES.length)
            exp = Arrays.copyOf(exp, BASES.length);
        return intern(exp);
    }
}

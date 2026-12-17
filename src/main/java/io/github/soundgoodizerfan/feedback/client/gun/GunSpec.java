// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import io.github.soundgoodizerfan.feedback.client.gun.GunMesh.Tile;

/**
 * A part variant's drawing, read from the variant's {@code carry.draw}: a list of ops, each an array whose first element names it, run against a
 * {@link GunMesh}. {@link GunDraw} supplies the measures a part depends on (where the receiver's top is, how long the barrel is) as named variables,
 * and every number in an op is a number or an expression over them ({@code "y + r"}; {@code + - * /}, brackets, unary minus, {@code min}, {@code max}),
 * worked out in float in the order written, so a spec gives the pixels the hand-written call it replaced did.
 *
 * <p>Also {@code ["let", name, expr]}, {@code ["if", cond, [then ops], [else ops]]} (a nonzero cond) and {@code ["call", macro]} (a part's {@code carry.macros}).
 * Ops: {@code ["box", x0, y0, z0, x1, y1, z1, "TILE"]}, {@code ["glow", ...]} (same), {@code ["rod", x, y, r, z0, z1, "TILE"]},
 * {@code ["rings", x, y, r, z0, z1, count, width, "TILE"]}, {@code ["bar", x, y, halfWidth, halfHeight, z0, z1, "TILE"]},
 * {@code ["part", "R"]}, {@code ["push"]}, {@code ["pop"]}, {@code ["move", x, y, z]}, {@code ["turnX"|"turnY"|"turnZ", deg, a, b]}.
 * A variant with no spec of its own is drawn by the spec named as the part's default.
 */
final class GunSpec {

    private static Map<String, List<Op>> specs;
    private static Supplier<Map<String, JsonElement>> source;

    private GunSpec() {
    }

    /** Where the specs come from: variant name to its {@code carry.draw}. The client sets it from the loaded parts; the offline dump from the part files. */
    static synchronized void source(Supplier<Map<String, JsonElement>> from) {
        source = from;
        specs = null;
    }

    /** Draw the spec of {@code variant}, or of {@code fallback} when no part has a spec by that name. */
    static void draw(GunMesh m, GunView v, String variant, String fallback, Map<String, Float> env) {
        List<Op> ops = find(variant);
        if (ops == null)
            ops = find(fallback);
        if (ops == null)
            throw new IllegalStateException("no draw spec for " + variant + " or " + fallback);
        Map<String, Float> vars = new HashMap<>(env);
        for (Op op : ops)
            op.run(m, v, vars);
    }

    private static synchronized List<Op> find(String variant) {
        if (specs == null) {
            Map<String, List<Op>> loaded = new HashMap<>();
            (source == null ? fromData() : source).get().forEach((name, json) -> loaded.put(name, compile(json.getAsJsonArray())));
            specs = loaded;
        }
        return specs.get(variant);
    }

    /** The loaded parts' specs: every variant's {@code carry.draw}, by variant name; a name drawn twice is an error. */
    static Supplier<Map<String, JsonElement>> fromData() {
        return () -> {
            Map<String, JsonElement> out = new HashMap<>();
            for (var part : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().parts().values()) {
                part.carry().filter(c -> c.getAsJsonObject().has("macros")).ifPresent(c -> c.getAsJsonObject().getAsJsonObject("macros").entrySet()
                        .forEach(e -> out.put(e.getKey(), e.getValue())));
                for (var variant : part.variants())
                    variant.carry().filter(c -> c.getAsJsonObject().has("draw")).ifPresent(c -> {
                        if (out.put(variant.name(), c.getAsJsonObject().get("draw")) != null)
                            throw new IllegalStateException("two parts draw a variant named " + variant.name());
                    });
            }
            return out;
        };
    }

    /** The specs straight from the part files on the classpath, for the offline dev tools that load no game data. */
    static Supplier<Map<String, JsonElement>> fromFiles() {
        return () -> {
            Map<String, JsonElement> out = new HashMap<>();
            try {
                java.nio.file.Path dir = java.nio.file.Path.of(GunSpec.class.getResource("/data/feedback/modular/part").toURI());
                try (var files = java.nio.file.Files.list(dir)) {
                    for (java.nio.file.Path f : (Iterable<java.nio.file.Path>) files.sorted()::iterator) {
                        var root = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
                        if (root.has("carry") && root.getAsJsonObject("carry").has("macros"))
                            root.getAsJsonObject("carry").getAsJsonObject("macros").entrySet().forEach(e -> out.put(e.getKey(), e.getValue()));
                        if (!root.has("variants"))
                            continue;
                        for (JsonElement v : root.getAsJsonArray("variants")) {
                            var o = v.getAsJsonObject();
                            if (o.has("carry") && o.getAsJsonObject("carry").has("draw"))
                                out.put(o.get("name").getAsString(), o.getAsJsonObject("carry").get("draw"));
                        }
                    }
                }
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return out;
        };
    }

    // --- ops ---

    private interface Op {
        void run(GunMesh m, GunView v, Map<String, Float> env);
    }

    private interface Num {
        float at(Map<String, Float> env);
    }

    private static List<Op> compile(JsonArray ops) {
        List<Op> out = new ArrayList<>();
        for (JsonElement e : ops)
            out.add(op(e.getAsJsonArray()));
        return out;
    }

    private static Op op(JsonArray a) {
        String name = a.get(0).getAsString();
        return switch (name) {
            case "box", "glow" -> {
                Num[] n = nums(a, 1, 6);
                Tile t = Tile.valueOf(a.get(7).getAsString());
                boolean glow = name.equals("glow");
                yield (m, v, env) -> {
                    if (glow)
                        m.glow(n[0].at(env), n[1].at(env), n[2].at(env), n[3].at(env), n[4].at(env), n[5].at(env), t);
                    else
                        m.box(n[0].at(env), n[1].at(env), n[2].at(env), n[3].at(env), n[4].at(env), n[5].at(env), t);
                };
            }
            case "rod" -> {
                Num[] n = nums(a, 1, 5);
                Tile t = Tile.valueOf(a.get(6).getAsString());
                yield (m, v, env) -> m.rod(n[0].at(env), n[1].at(env), n[2].at(env), n[3].at(env), n[4].at(env), t);
            }
            case "rings" -> {
                Num[] n = nums(a, 1, 7);
                Tile t = Tile.valueOf(a.get(8).getAsString());
                yield (m, v, env) -> m.rings(n[0].at(env), n[1].at(env), n[2].at(env), n[3].at(env), n[4].at(env), (int) n[5].at(env), n[6].at(env), t);
            }
            case "bar" -> {
                Num[] n = nums(a, 1, 6);
                Tile t = Tile.valueOf(a.get(7).getAsString());
                yield (m, v, env) -> m.bar(n[0].at(env), n[1].at(env), n[2].at(env), n[3].at(env), n[4].at(env), n[5].at(env), t);
            }
            case "part" -> {
                String role = a.get(1).getAsString();
                yield (m, v, env) -> m.part(v, role);
            }
            case "let" -> {
                String var = a.get(1).getAsString();
                Num n = expr(a.get(2));
                yield (m, v, env) -> env.put(var, n.at(env));
            }
            case "if" -> {
                Num cond = expr(a.get(1));
                List<Op> then = compile(a.get(2).getAsJsonArray());
                List<Op> otherwise = a.size() > 3 ? compile(a.get(3).getAsJsonArray()) : List.of();
                yield (m, v, env) -> {
                    for (Op o : cond.at(env) != 0f ? then : otherwise)
                        o.run(m, v, env);
                };
            }
            case "call" -> {
                String macro = a.get(1).getAsString();
                yield (m, v, env) -> {
                    List<Op> ops = find(macro);
                    if (ops == null)
                        throw new IllegalStateException("no draw macro " + macro);
                    for (Op o : ops)
                        o.run(m, v, env);
                };
            }
            case "push" -> (m, v, env) -> m.push();
            case "pop" -> (m, v, env) -> m.pop();
            case "move" -> {
                Num[] n = nums(a, 1, 3);
                yield (m, v, env) -> m.move(n[0].at(env), n[1].at(env), n[2].at(env));
            }
            case "turnX", "turnY", "turnZ" -> {
                Num[] n = nums(a, 1, 3);
                yield (m, v, env) -> {
                    switch (name) {
                        case "turnX" -> m.turnX(n[0].at(env), n[1].at(env), n[2].at(env));
                        case "turnY" -> m.turnY(n[0].at(env), n[1].at(env), n[2].at(env));
                        default -> m.turnZ(n[0].at(env), n[1].at(env), n[2].at(env));
                    }
                };
            }
            default -> throw new IllegalArgumentException("unknown gun draw op " + name);
        };
    }

    private static Num[] nums(JsonArray a, int from, int count) {
        Num[] n = new Num[count];
        for (int i = 0; i < count; i++)
            n[i] = expr(a.get(from + i));
        return n;
    }

    // --- expressions ---

    private static Num expr(JsonElement e) {
        var p = e.getAsJsonPrimitive();
        if (p.isNumber()) {
            float f = Float.parseFloat(p.getAsString());
            return env -> f;
        }
        return new Parser(p.getAsString()).parse();
    }

    private static final class Parser {
        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        Num parse() {
            Num n = sum();
            skip();
            if (i != s.length())
                throw new IllegalArgumentException("bad draw expression: " + s);
            return n;
        }

        private void skip() {
            while (i < s.length() && s.charAt(i) == ' ')
                i++;
        }

        private boolean eat(char c) {
            skip();
            if (i < s.length() && s.charAt(i) == c) {
                i++;
                return true;
            }
            return false;
        }

        private Num sum() {
            Num l = product();
            while (true) {
                if (eat('+')) {
                    Num a = l, b = product();
                    l = env -> a.at(env) + b.at(env);
                } else if (eat('-')) {
                    Num a = l, b = product();
                    l = env -> a.at(env) - b.at(env);
                } else
                    return l;
            }
        }

        private Num product() {
            Num l = unary();
            while (true) {
                if (eat('*')) {
                    Num a = l, b = unary();
                    l = env -> a.at(env) * b.at(env);
                } else if (eat('/')) {
                    Num a = l, b = unary();
                    l = env -> a.at(env) / b.at(env);
                } else
                    return l;
            }
        }

        private Num unary() {
            if (eat('-')) {
                Num a = unary();
                return env -> -a.at(env);
            }
            return atom();
        }

        private Num atom() {
            skip();
            if (eat('(')) {
                Num n = sum();
                if (!eat(')'))
                    throw new IllegalArgumentException("bad draw expression: " + s);
                return n;
            }
            int start = i;
            if (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
                while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.'))
                    i++;
                float f = Float.parseFloat(s.substring(start, i));
                return env -> f;
            }
            while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_'))
                i++;
            String name = s.substring(start, i);
            if (name.isEmpty())
                throw new IllegalArgumentException("bad draw expression: " + s);
            if (name.equals("min") || name.equals("max")) {
                if (!eat('('))
                    throw new IllegalArgumentException("bad draw expression: " + s);
                Num a = sum();
                if (!eat(','))
                    throw new IllegalArgumentException("bad draw expression: " + s);
                Num b = sum();
                if (!eat(')'))
                    throw new IllegalArgumentException("bad draw expression: " + s);
                return name.equals("min") ? env -> Math.min(a.at(env), b.at(env)) : env -> Math.max(a.at(env), b.at(env));
            }
            return env -> {
                Float f = env.get(name);
                if (f == null)
                    throw new IllegalStateException("draw variable " + name + " is not set");
                return f;
            };
        }
    }
}

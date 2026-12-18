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
 * <p>Also {@code ["let", name, expr]}, {@code ["if", cond, [then ops], [else ops]]} (a nonzero cond) and {@code ["call", macro]} (a part's or a type's {@code carry.macros}), {@code ["variant", role, default]} (the spec of the variant fitted in a role).
 * Ops: {@code ["box", x0, y0, z0, x1, y1, z1, "TILE"]}, {@code ["glow", ...]} (same), {@code ["rod", x, y, r, z0, z1, "TILE"]},
 * {@code ["rings", x, y, r, z0, z1, count, width, "TILE"]}, {@code ["bar", x, y, halfWidth, halfHeight, z0, z1, "TILE"]},
 * {@code ["model", file, x, y, z, "TILE" or "-", [name, expr, ...]]} (a model file at that origin and measures), {@code ["part", "R"]}, {@code ["push"]}, {@code ["pop"]}, {@code ["move", x, y, z]}, {@code ["turnX"|"turnY"|"turnZ", deg, a, b]}, {@code ["for", var, count, [ops]]}, {@code ["colour", "AARRGGBB"]}, {@code ["pane", x0, y0, z0, x1, y1, z1, "AARRGGBB", lit]} (and {@code "lampPane"}, whose colour is the reticle lamp's under the string's alpha), {@code ["tube", y, r, wall, z0, z1, "TILE"]}, {@code ["scopeView", y]}, {@code ["chargeColour", "AARRGGBB"]}.
 * Comparisons give 1 or 0; functions are min, max, round, trunc, cosd and sind (degrees).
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

    /** Draw the spec of {@code variant}, or of {@code fallback} when no part has a spec by that name (none drawn when it is null); answers the variables as the spec left them. */
    static Map<String, Float> draw(GunMesh m, GunView v, String variant, String fallback, Map<String, Float> env) {
        List<Op> ops = find(variant);
        if (ops == null && fallback != null)
            ops = find(fallback);
        if (ops == null) {
            if (fallback == null)
                return new HashMap<>(env); // a variant with nothing to draw (no fallback named)
            throw new IllegalStateException("no draw spec for " + variant + " or " + fallback);
        }
        Map<String, Float> vars = new HashMap<>(env);
        for (Op op : ops)
            op.run(m, v, vars);
        return vars;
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
            for (var type : io.github.soundgoodizerfan.feedback.modular.schema.GearData.known().types().values())
                if (type.carried().has("macros"))
                    type.carried().getAsJsonObject("macros").entrySet().forEach(e -> out.put(e.getKey(), e.getValue()));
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
                java.nio.file.Path types = java.nio.file.Path.of(GunSpec.class.getResource("/data/feedback/modular/type").toURI());
                try (var files = java.nio.file.Files.list(types)) {
                    for (java.nio.file.Path f : (Iterable<java.nio.file.Path>) files.sorted()::iterator) {
                        var root = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
                        if (root.has("carry") && root.getAsJsonObject("carry").has("macros"))
                            root.getAsJsonObject("carry").getAsJsonObject("macros").entrySet().forEach(e -> out.put(e.getKey(), e.getValue()));
                    }
                }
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
            case "model" -> {
                // ["model", file, x, y, z, "TILE" or "-", [name, expr, ...]]: a model file ({@link GunModelFile}) drawn at that origin and those measures.
                String file = a.get(1).getAsString();
                Num[] o = nums(a, 2, 3);
                Tile t = a.get(5).getAsString().equals("-") ? null : Tile.valueOf(a.get(5).getAsString());
                JsonArray ms = a.get(6).getAsJsonArray();
                Num[] vals = new Num[ms.size() / 2];
                for (int i = 0; i < vals.length; i++)
                    vals[i] = expr(ms.get(i * 2 + 1));
                yield (m, v, env) -> {
                    Map<String, Float> measures = new HashMap<>();
                    for (int i = 0; i < vals.length; i++)
                        measures.put(ms.get(i * 2).getAsString(), vals[i].at(env));
                    GunModelFile.draw(m, file, measures, o[0].at(env), o[1].at(env), o[2].at(env), t);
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
            case "variant" -> {
                // Draw the spec of the variant fitted in a role ({@code "W"}), or the named default's when it has none.
                String role = a.get(1).getAsString(), fallback = a.get(2).getAsString();
                yield (m, v, env) -> {
                    List<Op> ops = find(v.variant(role));
                    if (ops == null)
                        ops = find(fallback);
                    if (ops == null)
                        throw new IllegalStateException("no draw spec for " + v.variant(role) + " or " + fallback);
                    for (Op o : ops)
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
            case "for" -> {
                String var = a.get(1).getAsString();
                Num count = expr(a.get(2));
                List<Op> body = compile(a.get(3).getAsJsonArray());
                yield (m, v, env) -> {
                    for (int i = 0, n = (int) count.at(env); i < n; i++) {
                        env.put(var, (float) i);
                        for (Op o : body)
                            o.run(m, v, env);
                    }
                };
            }
            case "colour" -> {
                int argb = (int) Long.parseLong(a.get(1).getAsString(), 16);
                yield (m, v, env) -> m.colour(argb);
            }
            case "chargeColour" -> {
                int plain = (int) Long.parseLong(a.get(1).getAsString(), 16);
                yield (m, v, env) -> m.colour(ChargeColour.of((v.pulse() == null ? GunView.Pulse.REST : v.pulse()).charge(), plain));
            }
            case "darkColour" -> {
                String role = a.get(1).getAsString();
                yield (m, v, env) -> m.colour(GunDraw.darken(v.colour(role)));
            }
            case "pane", "lampPane" -> {
                Num[] n = nums(a, 1, 6);
                int argb = (int) Long.parseLong(a.get(7).getAsString(), 16);
                boolean lit = a.get(8).getAsInt() != 0, lamp = name.equals("lampPane");
                yield (m, v, env) -> m.pane(n[0].at(env), n[1].at(env), n[2].at(env), n[3].at(env), n[4].at(env), n[5].at(env),
                        // A lampPane takes its colour from the reticle's lamp, the string's alpha over it.
                        lamp ? GunDraw.lamp(v) & 0xFFFFFF | argb : argb, lit);
            }
            case "tube" -> {
                // A hollow square tube of half-width r about the sight line at height y: four walls, so the view down it is clear.
                Num[] n = nums(a, 1, 5);
                Tile t = Tile.valueOf(a.get(6).getAsString());
                yield (m, v, env) -> {
                    float y = n[0].at(env), r = n[1].at(env), wall = n[2].at(env), z0 = n[3].at(env), z1 = n[4].at(env);
                    m.box(-r, y + r - wall, z0, r, y + r, z1, t);
                    m.box(-r, y - r, z0, r, y - r + wall, z1, t);
                    m.box(-r, y - r + wall, z0, -r + wall, y + r - wall, z1, t);
                    m.box(r - wall, y - r + wall, z0, r, y + r - wall, z1, t);
                };
            }
            case "scopeView" -> {
                Num y = expr(a.get(1));
                yield (m, v, env) -> GunDraw.scopeView(m, v, y.at(env), GunDraw.lamp(v));
            }
            case "toolGrip" -> {
                Num bottom = expr(a.get(1));
                yield (m, v, env) -> GunDraw.toolGrip(m, v, bottom.at(env));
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
            Num n = compare();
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

        private Num compare() {
            Num l = sum();
            skip();
            String op = s.startsWith("<=", i) ? "<=" : s.startsWith(">=", i) ? ">=" : s.startsWith("==", i) ? "==" : s.startsWith("<", i) ? "<" : s.startsWith(">", i) ? ">" : "";
            if (op.isEmpty())
                return l;
            i += op.length();
            Num a = l, b = sum();
            return switch (op) {
                case "<=" -> env -> a.at(env) <= b.at(env) ? 1f : 0f;
                case ">=" -> env -> a.at(env) >= b.at(env) ? 1f : 0f;
                case "==" -> env -> a.at(env) == b.at(env) ? 1f : 0f;
                case "<" -> env -> a.at(env) < b.at(env) ? 1f : 0f;
                default -> env -> a.at(env) > b.at(env) ? 1f : 0f;
            };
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
                Num n = compare();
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
            if (eat('(')) {
                Num a = compare();
                Num b = null;
                if (eat(','))
                    b = compare();
                if (!eat(')'))
                    throw new IllegalArgumentException("bad draw expression: " + s);
                Num y = b;
                return switch (name) {
                    case "min" -> env -> Math.min(a.at(env), y.at(env));
                    case "max" -> env -> Math.max(a.at(env), y.at(env));
                    case "round" -> env -> (float) Math.round(a.at(env));
                    case "trunc" -> env -> (float) (int) a.at(env);
                    // Degrees to a float angle, then the float's sine or cosine: the hand-written (float) Math.cos((float) Math.toRadians(d)).
                    case "cosd" -> env -> (float) Math.cos((float) Math.toRadians(a.at(env)));
                    case "sind" -> env -> (float) Math.sin((float) Math.toRadians(a.at(env)));
                    default -> throw new IllegalArgumentException("unknown draw function " + name);
                };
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

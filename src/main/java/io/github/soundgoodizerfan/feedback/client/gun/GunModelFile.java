// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.gun;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.github.soundgoodizerfan.feedback.client.gun.GunMesh.Tile;

/**
 * A gun part's shape from a model file, {@code assets/feedback/gun_models/<name>.json}: a Java block model as Blockbench exports it
 * (turn on "Allow modded size", the guns run past 48 units). Units are model pixels, the bore runs along -z, and the file is drawn at the
 * measures written in its group names, so what Blockbench shows is the part at its reference size. Read from the classpath rather than
 * the resource manager, so the offline dev tools ({@link GunSheetDump}, {@link GunModelCheck}) load the same files the game does.
 *
 * <p>Why a Java block model: it is the one format Blockbench writes with an outliner of named groups ({@code groups}, nested or by cube
 * index), and a group name is free text, so a group's job rides in its name and survives every save. A cube's name is {@code label|TILE}
 * ({@link Tile}; metal when absent). A cube with one extent zero is a plane ({@link GunMesh#plane}), how detail a quarter pixel thin or less is drawn; a plane in a
 * decal tile ({@code GUARD}, {@code GRILLE}) is a cutout silhouette. Every cube is snapped to the half-pixel grid as it is resolved ({@link #snap}), so a
 * measure moves a face a texel at a time.
 *
 * <p>A group name is jobs joined by {@code ;}, each {@code kind:args@reference}:
 * <ul>
 * <li>{@code fixed}: the cubes as written.
 * <li>{@code stretch:<-|+><axis>:<measure>@<ref>}: the cubes whose face on that side is the group's outermost grow by {@code measure - ref} on that side. The texture repeats
 * along the longer face ({@link GunMesh}), it is never stretched. {@code stretch:-z:length@14}: grows toward the muzzle.
 * <li>{@code follow:<-|+><axis>:<measure>@<ref>}: every cube moves by the change of the measure (a front sight follows the barrel's length).
 * <li>{@code repeat:<-|+><axis>:<measure>/<pitch>}: the group's cubes, written about the centre of one cell, are copied into {@code floor(measure / pitch)} cells (at least one)
 * that share the measure evenly, running toward that side from the origin: rings, fins and vents whose count follows a length.
 * <li>{@code radial:<measure>@<ref>[,<measure>@<ref>]}: about the bore axis (x, y of 0): each x and y coordinate moves outward by the change of the
 * measure whose reference is nearest its distance from the axis, so a barrel's hole faces ({@code bore}) and wall faces ({@code outer}) each follow their
 * own measure; a coordinate on the axis stays. A clamp-on attachment is a radial group of its own measure ({@code width}).
 * </ul>
 */
final class GunModelFile {

    /** A cube as resolved at some measures, in part space. */
    record Cube(String group, String label, Tile tile, List<String> tokens, float x0, float y0, float z0, float x1, float y1, float z1) {
        boolean flat() {
            return x0 == x1 || y0 == y1 || z0 == z1;
        }
    }

    private record Job(String kind, String dir, int axis, List<String> measures, List<Float> refs, List<Float> coefs) {
    }

    private record Group(String name, List<Job> jobs, List<float[]> boxes, List<String> labels, List<Tile> tiles, List<List<String>> tokens) {
    }

    private static final Map<String, GunModelFile> CACHE = new HashMap<>();

    private final String name;
    private final List<Group> groups = new ArrayList<>();

    private GunModelFile(String name) {
        this.name = name;
    }

    static synchronized GunModelFile of(String name) {
        return CACHE.computeIfAbsent(name, GunModelFile::load);
    }

    /** Every model file there is, for the check. */
    static List<String> all() {
        try {
            java.nio.file.Path dir = java.nio.file.Path.of(GunModelFile.class.getResource("/assets/feedback/gun_models").toURI());
            try (var files = java.nio.file.Files.list(dir)) {
                return files.map(f -> f.getFileName().toString()).filter(f -> f.endsWith(".json")).map(f -> f.substring(0, f.length() - 5)).sorted().toList();
            }
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static GunModelFile load(String name) {
        String path = "/assets/feedback/gun_models/" + name + ".json";
        try (var in = GunModelFile.class.getResourceAsStream(path)) {
            if (in == null)
                throw new IllegalStateException("no gun model file " + path);
            Reader r = new InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            GunModelFile f = new GunModelFile(name);
            JsonArray elements = root.getAsJsonArray("elements");
            boolean[] taken = new boolean[elements.size()];
            if (root.has("groups"))
                for (JsonElement g : root.getAsJsonArray("groups"))
                    f.group(g, "", elements, taken, f);
            List<Integer> loose = new ArrayList<>();
            for (int i = 0; i < taken.length; i++)
                if (!taken[i])
                    loose.add(i);
            if (!loose.isEmpty()) {
                Group g = new Group("fixed", jobs("fixed"), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
                for (int i : loose)
                    cube(g, elements.get(i).getAsJsonObject());
                f.groups.add(g);
            }
            return f;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    /** A group (or an index into the elements): nested groups add their cubes to the nearest named one, the outermost name giving the jobs. */
    private void group(JsonElement g, String inherited, JsonArray elements, boolean[] taken, GunModelFile into) {
        if (!g.isJsonObject())
            return;
        JsonObject o = g.getAsJsonObject();
        String name = inherited.isEmpty() ? o.get("name").getAsString() : inherited;
        Group group = new Group(name, jobs(name), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        collect(o, name, elements, taken, group);
        if (!group.boxes.isEmpty())
            into.groups.add(group);
    }

    private void collect(JsonObject o, String name, JsonArray elements, boolean[] taken, Group group) {
        for (JsonElement c : o.getAsJsonArray("children")) {
            if (c.isJsonPrimitive()) {
                taken[c.getAsInt()] = true;
                cube(group, elements.get(c.getAsInt()).getAsJsonObject());
            } else
                collect(c.getAsJsonObject(), name, elements, taken, group);
        }
    }

    private static void cube(Group g, JsonObject e) {
        JsonArray a = e.getAsJsonArray("from"), b = e.getAsJsonArray("to");
        float[] box = new float[6];
        for (int i = 0; i < 3; i++) {
            float lo = a.get(i).getAsFloat(), hi = b.get(i).getAsFloat();
            box[i] = lo; // as authored: a converted cube may run backwards on an axis, and its bindings name its faces
            box[i + 3] = hi;
        }
        String[] parts = (e.has("name") ? e.get("name").getAsString() : "cube").split("\\|");
        Tile tile = parts.length < 2 ? Tile.METAL : Tile.valueOf(parts[1].trim());
        g.boxes.add(box);
        g.labels.add(parts[0]);
        g.tiles.add(tile);
        g.tokens.add(parts.length < 3 ? List.of() : List.of(parts).subList(2, parts.length));
    }

    private static List<Job> jobs(String name) {
        List<Job> out = new ArrayList<>();
        for (String j : name.split(";")) {
            j = j.trim();
            if (j.equals("fixed"))
                continue;
            String[] k = j.split(":");
            switch (k[0]) {
                case "stretch", "follow", "repeat" -> {
                    if (k[0].equals("repeat")) { // repeat:<dir><axis>:<measure>/<pitch>
                        String[] m = k[2].split("/");
                        boolean counted = !Character.isDigit(m[1].charAt(0)); // repeat:<dir><axis>:<extent>/<count measure>: the count is a measure of its own
                        out.add(new Job(k[0], k[1].substring(0, 1), "xyz".indexOf(k[1].charAt(1)), counted ? List.of(m[0], m[1]) : List.of(m[0]),
                                List.of(counted ? 1f : Float.parseFloat(m[1])), null));
                        break;
                    }
                    String[] m = k[2].split("@");
                    out.add(new Job(k[0], k[1].substring(0, 1), "xyz".indexOf(k[1].charAt(1)), List.of(m[0]), List.of(Float.parseFloat(m[1])), null));
                }
                case "bind" -> { // bind:<face>:<measure>*<coef>@<ref>[,...]: the face x0 y0 z0 x1 y1 z1 moves by coef times each measure's change
                    List<String> ms = new ArrayList<>();
                    List<Float> refs = new ArrayList<>(), coefs = new ArrayList<>();
                    for (String t : k[2].split(",")) {
                        String[] a = t.split("[*@]");
                        ms.add(a[0]);
                        coefs.add(Float.parseFloat(a[1]));
                        refs.add(Float.parseFloat(a[2]));
                    }
                    out.add(new Job("bind", "", "x0 y0 z0 x1 y1 z1".indexOf(k[1]) / 3, ms, refs, coefs));
                }
                case "radial" -> {
                    List<String> ms = new ArrayList<>();
                    List<Float> refs = new ArrayList<>();
                    for (String p : k[1].split(",")) {
                        ms.add(p.split("@")[0]);
                        refs.add(Float.parseFloat(p.split("@")[1]));
                    }
                    out.add(new Job("radial", "", -1, ms, refs, null));
                }
                default -> throw new IllegalStateException("gun model group job '" + j + "'");
            }
        }
        return out;
    }

    /** The measures the file's groups name (the caller must supply each). */
    java.util.Set<String> measureNames() {
        java.util.Set<String> out = new java.util.TreeSet<>();
        for (Group g : groups)
            for (Job j : g.jobs)
                out.addAll(j.measures);
        return out;
    }

    /** The cubes at these measures, shifted by (ox, oy, oz). A cube a stretch has collapsed (no length left) is left out. */
    List<Cube> at(Map<String, Float> measures, float ox, float oy, float oz) {
        List<Cube> out = new ArrayList<>();
        for (Group g : groups) {
            float[] ext = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
            for (float[] b : g.boxes)
                for (int i = 0; i < 3; i++) {
                    ext[i] = Math.min(ext[i], Math.min(b[i], b[i + 3]));
                    ext[i + 3] = Math.max(ext[i + 3], Math.max(b[i], b[i + 3]));
                }
            for (int n = 0; n < g.boxes.size(); n++) {
                float[] b = g.boxes.get(n).clone();
                float[] orig = g.boxes.get(n);
                for (Job j : g.jobs)
                    apply(j, b, orig, ext, measures);
                boolean gone = false;
                for (int i = 0; i < 3; i++) {
                    // collapsed by a stretch or a thin wall, or a solid cube the measures flattened: not drawn, never a plane by accident
                    // A bound face may cross its opposite: a cube authored backwards on that axis is only turned the right way round, and one
                    // authored the right way round that has crossed (or closed up) is a box the spec would not have drawn.
                    final int axis = i;
                    boolean bound = g.jobs.stream().anyMatch(j -> j.kind.equals("bind") && j.axis % 3 == axis);
                    if (bound)
                        gone |= orig[i] < orig[i + 3] && b[i] >= b[i + 3];
                    else
                        gone |= b[i + 3] < b[i] || b[i + 3] == b[i] && orig[i] != orig[i + 3];
                    if (b[i] > b[i + 3]) {
                        float t = b[i];
                        b[i] = b[i + 3];
                        b[i + 3] = t;
                    }
                }
                if (gone)
                    continue;
                Job rep = g.jobs.stream().filter(j -> j.kind.equals("repeat")).findFirst().orElse(null);
                int count = 1;
                float step = 0;
                if (rep != null) { // cells along the axis, each centred in its share of the measure: the cube is written about the cell's centre
                    float span = measure(measures, rep.measures.get(0));
                    count = Math.max(1, rep.measures.size() > 1 ? (int) measure(measures, rep.measures.get(1)) : (int) Math.floor(span / rep.refs.get(0) + 1e-4f));
                    step = span / count * (rep.dir.equals("+") ? 1 : -1);
                }
                for (int i = 0; i < count; i++) {
                    float[] d = {0, 0, 0};
                    if (rep != null)
                        d[rep.axis] = step * (i + 0.5f);
                    float[] c = {b[0] + ox + d[0], b[1] + oy + d[1], b[2] + oz + d[2], b[3] + ox + d[0], b[4] + oy + d[1], b[5] + oz + d[2]};
                    if (!g.tokens.get(n).contains("fine") && !snap(c))
                        continue;
                    out.add(new Cube(g.name, g.labels.get(n), g.tiles.get(n), g.tokens.get(n), c[0], c[1], c[2], c[3], c[4], c[5]));
                }
            }
        }
        return out;
    }

    /** The grid every cube is snapped to, in model pixels: a texel ({@link GunMesh}, two texels a pixel). */
    static final float GRID = 0.5f;

    /**
     * Puts a resolved cube on the half-pixel grid ({@link #GRID}): each face to the nearest grid line, a half away from the axis. A side
     * that closes up is a plane when it was a quarter pixel or less, and otherwise keeps a texel by growing out to the lines round it.
     * False when two sides close up: a line, not drawn.
     */
    static boolean snap(float[] c) {
        int closed = 0;
        for (int i = 0; i < 3; i++) {
            float lo = c[i], hi = c[i + 3];
            c[i] = Math.signum(lo) * Math.round(Math.abs(lo) / GRID) * GRID;
            c[i + 3] = Math.signum(hi) * Math.round(Math.abs(hi) / GRID) * GRID;
            if (c[i] == c[i + 3]) {
                if (hi - lo > GRID / 2) {
                    c[i] = (float) Math.floor(lo / GRID) * GRID;
                    c[i + 3] = (float) Math.ceil(hi / GRID) * GRID;
                } else
                    closed++;
            }
        }
        return closed < 2;
    }

    private float measure(Map<String, Float> measures, String m) {
        Float v = measures.get(m);
        if (v == null)
            throw new IllegalStateException("gun model " + name + " wants measure '" + m + "'");
        return v;
    }

    private void apply(Job j, float[] b, float[] orig, float[] ext, Map<String, Float> measures) {
        switch (j.kind) {
            case "stretch" -> {
                float d = measure(measures, j.measures.get(0)) - j.refs.get(0);
                int a = j.axis;
                if (j.dir.equals("+")) {
                    if (orig[a + 3] == ext[a + 3])
                        b[a + 3] += d;
                } else if (orig[a] == ext[a])
                    b[a] -= d;
            }
            case "follow" -> {
                float d = (measure(measures, j.measures.get(0)) - j.refs.get(0)) * (j.dir.equals("+") ? 1 : -1);
                b[j.axis] += d;
                b[j.axis + 3] += d;
            }
            case "radial" -> {
                float[] d = new float[j.measures.size()];
                for (int i = 0; i < d.length; i++)
                    d[i] = measure(measures, j.measures.get(i)) - j.refs.get(i);
                for (int i : new int[]{0, 1, 3, 4}) {
                    float c = b[i];
                    if (c == 0)
                        continue;
                    int best = 0;
                    for (int k = 1; k < d.length; k++)
                        if (Math.abs(Math.abs(c) - j.refs.get(k)) < Math.abs(Math.abs(c) - j.refs.get(best)))
                            best = k;
                    b[i] += Math.signum(c) * d[best];
                }
            }
            case "repeat" -> {
            }
            case "bind" -> {
                for (int i = 0; i < j.measures.size(); i++)
                    b[j.axis] += j.coefs.get(i) * (measure(measures, j.measures.get(i)) - j.refs.get(i));
            }
            default -> throw new IllegalStateException(j.kind);
        }
    }

    /**
     * Draws the file at these measures, its origin at (ox, oy, oz), in the mesh's current role and colour; {@code tile} replaces every cube's tile when
     * not null. A cube's name tokens after its tile: {@code glow} (lit whatever the light), {@code pane:AARRGGBB:lit} (see-through, through the translucent
     * buffer) and {@code fine} (thin on purpose: a reticle seen through a scope's magnification; the dev check lets it be thin, and it is not snapped), {@code lamppane:AARRGGBB:lit} (the same, in the reticle lamp's colour under that alpha; {@code lamp} supplies it).
     */
    static void draw(GunMesh m, String name, Map<String, Float> measures, float ox, float oy, float oz, Tile tile, java.util.function.IntSupplier lamp) {
        m.fromModel = true;
        try {
            for (Cube c : of(name).at(measures, ox, oy, oz)) {
                Tile t = tile == null ? c.tile() : tile;
                m.fine = c.tokens().contains("fine");
                m.faceTiles = tile == null ? faces(c.tokens()) : null; // a caller's tile (a vented jacket) replaces the painted faces too
                String special = c.tokens().stream().filter(k -> k.startsWith("pane:") || k.startsWith("lamppane:")).findFirst().orElse(null);
                if (special != null) {
                    String[] k = special.split(":");
                    int argb = (int) Long.parseLong(k[1], 16);
                    m.pane(c.x0(), c.y0(), c.z0(), c.x1(), c.y1(), c.z1(), k[0].equals("lamppane") ? lamp.getAsInt() & 0xFFFFFF | argb : argb, !k[2].equals("0"));
                } else if (c.tokens().contains("glow"))
                    m.glow(c.x0(), c.y0(), c.z0(), c.x1(), c.y1(), c.z1(), t);
                else if (c.flat())
                    m.plane(c.x0(), c.y0(), c.z0(), c.x1(), c.y1(), c.z1(), t);
                else
                    m.box(c.x0(), c.y0(), c.z0(), c.x1(), c.y1(), c.z1(), t);
            }
        } finally {
            m.fromModel = false;
            m.fine = false;
            m.faceTiles = null;
        }
    }

    /**
     * A cube's painted faces from its {@code faces:<side>=<TILE>,...} token, in {@link GunMesh#faceTiles} order, or null. Sides: {@code side}
     * (both x faces), {@code top}, {@code bottom}, {@code front} (-z, toward the muzzle), {@code back}, {@code ends} (both z faces).
     */
    private static Tile[] faces(List<String> tokens) {
        String spec = tokens.stream().filter(k -> k.startsWith("faces:")).findFirst().orElse(null);
        if (spec == null)
            return null;
        Tile[] out = new Tile[6];
        for (String pair : spec.substring(6).split(",")) {
            String[] kv = pair.split("=");
            Tile t = Tile.valueOf(kv[1].trim());
            switch (kv[0].trim()) {
                case "side" -> out[0] = out[1] = t;
                case "top" -> out[2] = t;
                case "bottom" -> out[3] = t;
                case "back" -> out[4] = t;
                case "front" -> out[5] = t;
                case "ends" -> out[4] = out[5] = t;
                default -> throw new IllegalStateException("gun model face side '" + kv[0] + "'");
            }
        }
        return out;
    }

    static void draw(GunMesh m, String name, Map<String, Float> measures, float ox, float oy, float oz, Tile tile) {
        draw(m, name, measures, ox, oy, oz, tile, null);
    }

    /** True when a cube follows measures by face (bind), as the files converted from spec geometry do. */
    boolean bound() {
        return groups.stream().anyMatch(g -> g.jobs.stream().anyMatch(j -> j.kind.equals("bind")));
    }

    /** Where each measure the file names starts (its reference), for the check's sweep. */
    Map<String, Float> measureRefs() {
        Map<String, Float> out = new java.util.TreeMap<>();
        for (Group g : groups)
            for (Job j : g.jobs)
                for (int i = 0; i < j.measures.size(); i++)
                    out.putIfAbsent(j.measures.get(i), i < j.refs.size() ? j.refs.get(i) : 1f);
        return out;
    }
}

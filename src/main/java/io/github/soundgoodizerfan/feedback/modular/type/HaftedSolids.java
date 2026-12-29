// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * The 3D heads of a held hafted tool: {@code assets/feedback/hafted_head/<name>.json} files of boxes, and the geometry that places them on a
 * tool. Pure Java (Gson only, no Minecraft types) so the client bake and {@code scripts/HaftedDump.java} run the same numbers; the client
 * turns {@link Quad}s into baked quads and the offline preview paints them.
 *
 * <p>The frame of a box is the haft's own: the origin is the head's socket point on the haft's centre line, {@code +t} runs up the haft away
 * from the hand, {@code +s} is the side the front head's body lies on (up and left on screen in the sprite, the tool pointing up and right),
 * {@code z} is depth with 0 on the sprite's centre plane, positive toward the viewer of the sprite. One unit is one texel (1/16 block).
 * Turned about z, a positive angle swings {@code +s} toward {@code +t} (clockwise on screen in the sprite).
 *
 * <p>The box's faces come from a vanilla-style unwrap at {@code uv} (the top-left of the cross), one texel per unit: the front (toward the
 * viewer, {@code +z}) at {@code (u+dz, v+dz)}, the {@code +s} face at {@code (u, v+dz)}, the {@code -s} face at {@code (u+dz+dx, v+dz)}, the back
 * at {@code (u+2dz+dx, v+dz)}, the {@code +t} face at {@code (u+dz, v)} and the {@code -t} face at {@code (u+dz+dx, v)}; {@code dx dy dz} are the
 * sizes along s, t, z. Every panel is read as seen from outside with the box upright (t up), the front panel running toward {@code -s} to the
 * right as an entity model's front does.
 */
public final class HaftedSolids {

    private HaftedSolids() {
    }

    /** One box, as authored. */
    public record Box(float[] from, float[] to, float turn, float[] pivot, float[] uv, boolean tip, boolean edge, float stretch, float shift,
            float inflate, boolean glow, boolean tint) {
    }

    /** A head file: the texture (a path under {@code textures/}, no extension), its size in texels and its boxes. */
    public record Def(String texture, int width, int height, List<Box> boxes) {
    }

    /**
     * One face of one box, as the model's four corners (x y z, block units times 16, the item's model space: x right, y up, z toward the
     * viewer), counter-clockwise seen from outside, with the texture's texel coordinates per corner (u v), the tint role ({@code ""} for
     * none) and the face normal.
     */
    public record Quad(String texture, String role, boolean glow, float[] pos, float[] uv, float[] normal) {
    }

    /** Reads a head file. */
    public static Def parse(JsonObject json) {
        String texture = json.get("texture").getAsString();
        float[] size = floats(json.get("size"), 2, null, "size");
        List<Box> boxes = new ArrayList<>();
        JsonArray arr = json.getAsJsonArray("boxes");
        if (arr == null || arr.isEmpty())
            throw new IllegalArgumentException("no boxes");
        for (JsonElement e : arr) {
            JsonObject b = e.getAsJsonObject();
            float[] from = floats(b.get("from"), 3, null, "from"), to = floats(b.get("to"), 3, null, "to");
            for (int i = 0; i < 3; i++)
                if (to[i] <= from[i])
                    throw new IllegalArgumentException("box 'to' is not above 'from' on axis " + i);
            float[] pivot = floats(b.get("pivot"), 2, new float[] {0f, 0f}, "pivot");
            boxes.add(new Box(from, to, num(b, "turn", 0f), pivot, floats(b.get("uv"), 2, null, "uv"), bool(b, "tip", false), bool(b, "edge", false),
                    num(b, "stretch", 0f), num(b, "shift", 0f), num(b, "inflate", 0f), bool(b, "glow", false), bool(b, "tint", true)));
        }
        return new Def(texture, Math.round(size[0]), Math.round(size[1]), List.copyOf(boxes));
    }

    private static float num(JsonObject o, String key, float def) {
        return o.has(key) ? o.get(key).getAsFloat() : def;
    }

    private static boolean bool(JsonObject o, String key, boolean def) {
        return o.has(key) ? o.get(key).getAsBoolean() : def;
    }

    private static float[] floats(JsonElement e, int n, float[] def, String what) {
        if (e == null) {
            if (def == null)
                throw new IllegalArgumentException("missing '" + what + "'");
            return def;
        }
        JsonArray a = e.getAsJsonArray();
        if (a.size() != n)
            throw new IllegalArgumentException("'" + what + "' needs " + n + " numbers");
        float[] out = new float[n];
        for (int i = 0; i < n; i++)
            out[i] = a.get(i).getAsFloat();
        return out;
    }

    private static final float ROOT_HALF = (float) Math.sqrt(0.5);
    /** Where the sprite's centre plane is in model space. */
    private static final float PLANE_Z = 8f;

    /** A box with its stretch, shift and inflate applied, in the head's frame before the turn. */
    private record Placed(float s0, float s1, float t0, float t1, float z0, float z1, float turn, float ps, float pt, float inflate) {
    }

    /**
     * What a head's height steps do to one box: the texels it moves up the haft, the texels its top and its bottom move out by, and how far
     * down from its top the one texel lies that repeats (or goes) for it.
     */
    private record Rise(float up, int top, int bottom, float slice) {
        static final Rise NONE = new Rise(0f, 0, 0, 0f);

        int added() {
            return top + bottom;
        }
    }

    /**
     * The {@link Rise} of {@code b}. A head of upright boxes grows at the texel half way up its first box (its body): a box that holds that
     * texel grows by it and one above moves up. A head with turned boxes (a scythe) is a blade hung under a rib, so its blade boxes, which
     * turn about their top edge, deepen downward and the rest stays.
     */
    private static Rise rise(Def def, Box b, int tall) {
        if (tall == 0)
            return Rise.NONE;
        // A step is a texel's diagonal, in whole texels here so the texture repeats whole ones.
        int n = Math.round(tall / ROOT_HALF);
        float t0 = b.from()[1], t1 = b.to()[1];
        if (def.boxes().stream().anyMatch(o -> o.turn() != 0f)) {
            boolean hung = b.pivot()[0] != 0f && Math.abs(b.pivot()[1] - t1) < 1e-3f;
            int fit = Math.max(n, 1 - (int) Math.floor(t1 - t0 + 1e-3f));
            return hung && fit != 0 ? new Rise(0f, 0, fit, (float) Math.floor((t1 - t0 - 1f) / 2f)) : Rise.NONE;
        }
        Box body = def.boxes().get(0);
        float waist = (float) Math.floor((body.from()[1] + body.to()[1]) / 2f);
        if (t0 >= waist + 1f - 1e-3f)
            return new Rise(n, 0, 0, 0f);
        return t0 <= waist && t1 >= waist + 1f ? new Rise(0f, n, 0, t1 - waist - 1f) : Rise.NONE;
    }

    private static Placed placed(Def def, Box b, HaftedLayers.SolidHead head) {
        int steps = head.edge();
        Rise r = rise(def, b, head.tall());
        float add = stretch(b) * steps, move = b.shift() * steps;
        return new Placed(b.from()[0] + move, b.to()[0] + move + add, b.from()[1] + r.up() - r.bottom(), b.to()[1] + r.up() + r.top(), b.from()[2], b.to()[2],
                b.turn(), b.pivot()[0] + move, b.pivot()[1], b.inflate());
    }

    /** A box's repeated slice, in texels: never wider than the box. */
    private static float stretch(Box b) {
        return Math.min(Math.max(0f, b.stretch()), b.to()[0] - b.from()[0]);
    }

    /** The faces of every box of {@code def} for {@code head}, in the model space of the item. */
    public static List<Quad> quads(Def def, HaftedLayers.SolidHead head) {
        List<Quad> out = new ArrayList<>();
        // The socket point on the haft's centre line: the middle of the socket texel, canvas (x, y) to model (x, 16 - y).
        float cx = HaftedLayers.SOCKET_X + head.dx() + 0.5f, cy = 16f - (HaftedLayers.SOCKET_Y + head.dy() + 0.5f);
        for (Box b : def.boxes()) {
            String role = !b.tint() ? "" : b.tip() && head.tip() ? "T" : b.edge() && head.guard() ? "Z" : head.role();
            box(out, def, b, placed(def, b, head), head.edge(), head, role, cx, cy);
        }
        return out;
    }

    private static void box(List<Quad> out, Def def, Box b, Placed p, int steps, HaftedLayers.SolidHead head, String role, float cx, float cy) {
        float move = b.shift() * steps, f0 = b.from()[0] + move, f1 = b.to()[0] + move, dy = b.to()[1] - b.from()[1], dz = b.to()[2] - b.from()[2];
        float dx0 = f1 - f0, stretch = stretch(b);
        float u = b.uv()[0], v = b.uv()[1];
        // The s-spans of the faces that run along s: the low part, the middle slice (stretch texels, repeated) and the high part.
        float mid = f0 + (float) Math.floor((dx0 - stretch) / 2f), add = stretch * steps;
        List<float[]> segs = new ArrayList<>();
        if (steps == 0 || stretch <= 0f)
            segs.add(new float[] {f0, f1, f0, f1});
        else {
            if (mid > f0)
                segs.add(new float[] {f0, mid, f0, mid});
            for (int k = 0; k <= steps; k++)
                segs.add(new float[] {mid + k * stretch, mid + (k + 1) * stretch, mid, mid + stretch});
            if (mid + stretch < f1)
                segs.add(new float[] {mid + (steps + 1) * stretch, f1 + add, mid + stretch, f1});
        }
        float e0 = f0, e1 = f1 + add;
        // The spans down the faces that run along t, from the top: the high part, the repeated texel and the low part.
        Rise rise = rise(def, b, head.tall());
        int more = rise.added();
        float cut = rise.slice();
        List<float[]> downs = new ArrayList<>();
        if (more == 0)
            downs.add(new float[] {0, dy, 0, dy});
        else {
            if (cut > 0f)
                downs.add(new float[] {0, cut, 0, cut});
            for (int k = 0; k <= more; k++)
                downs.add(new float[] {cut + k, cut + k + 1, cut, cut + 1});
            // Shrunk by more than the one texel, the low part gives up its top rows too.
            float low = cut + Math.max(1, -more);
            if (low < dy)
                downs.add(new float[] {low + more, dy + more, low, dy});
        }
        // Each face: origin corner (s t z), A (right in the panel), B (down), panel size, panel origin in the texture, and whether A runs along s.
        // Axes are given as unit steps in (s, t, z).
        float[][] faces = {
                // front (+z): panel (u+dz, v+dz), right is -s, down is -t.
                {e1, p.t1, p.z1, -1, 0, 0, 0, -1, 0, dx0, dy, u + dz, v + dz, 1},
                // back (-z): right is +s.
                {e0, p.t1, p.z0, 1, 0, 0, 0, -1, 0, dx0, dy, u + 2 * dz + dx0, v + dz, 1},
                // +s face: right is +z.
                {e1, p.t1, p.z0, 0, 0, 1, 0, -1, 0, dz, dy, u, v + dz, 0},
                // -s face: right is -z.
                {e0, p.t1, p.z1, 0, 0, -1, 0, -1, 0, dz, dy, u + dz + dx0, v + dz, 0},
                // +t face: right is -s, down is +z (its lower edge meets the front's top edge).
                {e1, p.t1, p.z0, -1, 0, 0, 0, 0, 1, dx0, dz, u + dz, v, 1},
                // -t face: right is -s, down is -z.
                {e1, p.t0, p.z1, -1, 0, 0, 0, 0, -1, dx0, dz, u + dz + dx0, v, 1},
        };
        for (float[] f : faces) {
            boolean alongS = f[13] == 1;
            float w = f[9], h = f[10], pu = f[11], pv = f[12];
            List<float[]> parts = new ArrayList<>();
            if (alongS) {
                // Convert each s-segment (extended low/high, base low/high) to the panel's a coordinate, which runs along A.
                for (float[] sg : segs) {
                    boolean neg = f[3] < 0;
                    float aLo, aHi, bLo, bHi;
                    if (neg) {
                        aLo = e1 - sg[1];
                        aHi = e1 - sg[0];
                        bLo = f1 - sg[3];
                        bHi = f1 - sg[2];
                    } else {
                        aLo = sg[0] - e0;
                        aHi = sg[1] - e0;
                        bLo = sg[2] - f0;
                        bHi = sg[3] - f0;
                    }
                    parts.add(new float[] {aLo, aHi, bLo, bHi});
                }
            } else
                parts.add(new float[] {0, w, 0, w});
            // Only the +t and -t faces run down along z, and those never repeat that way.
            for (float[] down : f[7] != 0 ? downs : List.of(new float[] {0, h, 0, h}))
                for (float[] part : parts) {
                    float[][] c = new float[4][];
                    float[][] t = new float[4][];
                    // Corners: top-left, bottom-left, bottom-right, top-right of the panel as seen from outside (counter-clockwise).
                    float[][] ab = {{part[0], down[0], part[2], down[2]}, {part[0], down[1], part[2], down[3]}, {part[1], down[1], part[3], down[3]},
                            {part[1], down[0], part[3], down[2]}};
                    for (int i = 0; i < 4; i++) {
                        c[i] = new float[] {f[0] + f[3] * ab[i][0] + f[6] * ab[i][1], f[1] + f[4] * ab[i][0] + f[7] * ab[i][1], f[2] + f[5] * ab[i][0] + f[8] * ab[i][1]};
                        t[i] = new float[] {pu + ab[i][2], pv + ab[i][3]};
                    }
                    emit(out, def, role, b.glow(), p, head, c, t, cx, cy);
                }
        }
    }

    /**
     * Inflates, turns, clips, mirrors and moves one face's corners from the head's frame to the model, and adds it. A head with a twin keeps
     * only its own side of the haft's plane ({@code s >= 0} in its own frame, before it is mirrored), as the flat twin keeps its side of the
     * haft's line, so the two never overlap; a face cut by the plane is a polygon of up to five corners, split into quads.
     */
    private static void emit(List<Quad> out, Def def, String role, boolean glow, Placed p, HaftedLayers.SolidHead head, float[][] c, float[][] t, float cx, float cy) {
        double rad = Math.toRadians(p.turn()), cos = Math.cos(rad), sin = Math.sin(rad);
        List<float[]> poly = new ArrayList<>(5);
        for (int i = 0; i < 4; i++) {
            float s = c[i][0], tt = c[i][1], z = c[i][2], g = p.inflate();
            s += eq(s, p.s0) ? -g : eq(s, p.s1) ? g : 0f;
            tt += eq(tt, p.t0) ? -g : eq(tt, p.t1) ? g : 0f;
            z += eq(z, p.z0) ? -g : eq(z, p.z1) ? g : 0f;
            if (p.turn() != 0f) {
                float ds = s - p.ps, dt = tt - p.pt;
                s = p.ps + (float) (ds * cos - dt * sin);
                tt = p.pt + (float) (ds * sin + dt * cos);
            }
            poly.add(new float[] {s, tt, z, t[i][0], t[i][1]});
        }
        if (head.twin())
            poly = clipSide(poly);
        for (int k = 1; k + 1 < poly.size(); k += 2) {
            float[][] q = {poly.get(0), poly.get(k), poly.get(k + 1), poly.get(Math.min(k + 2, poly.size() - 1))};
            float[] pos = new float[12], uv = new float[8];
            for (int i = 0; i < 4; i++) {
                float s = head.mirrored() ? -q[i][0] : q[i][0];
                // Out of the frame: s runs up and left on screen, t up and right; the head's z is about the sprite's centre plane.
                // Mirroring turns the quad inside out, so its corners run the other way round to stay counter-clockwise.
                int j = head.mirrored() ? 3 - i : i;
                pos[j * 3] = cx + (-s + q[i][1]) * ROOT_HALF;
                pos[j * 3 + 1] = cy + (s + q[i][1]) * ROOT_HALF;
                pos[j * 3 + 2] = PLANE_Z + q[i][2];
                uv[j * 2] = q[i][3];
                uv[j * 2 + 1] = q[i][4];
            }
            out.add(new Quad(def.texture(), role, glow, pos, uv, normal(pos)));
        }
    }

    /** Sutherland-Hodgman against {@code s >= 0} on corners {@code (s, t, z, u, v)}; the texture coordinate follows linearly. */
    private static List<float[]> clipSide(List<float[]> in) {
        List<float[]> out = new ArrayList<>(5);
        for (int i = 0; i < in.size(); i++) {
            float[] a = in.get(i), b = in.get((i + 1) % in.size());
            boolean ain = a[0] >= -1e-5f, bin = b[0] >= -1e-5f;
            if (ain)
                out.add(a);
            if (ain != bin) {
                float f = a[0] / (a[0] - b[0]);
                float[] m = new float[5];
                for (int k = 0; k < 5; k++)
                    m[k] = a[k] + (b[k] - a[k]) * f;
                m[0] = 0f;
                out.add(m);
            }
        }
        return out;
    }

    private static boolean eq(float a, float b) {
        return Math.abs(a - b) < 1e-4f;
    }

    /** The unit normal of a counter-clockwise quad, as the baked normals are. */
    private static float[] normal(float[] pos) {
        float ax = pos[6] - pos[0], ay = pos[7] - pos[1], az = pos[8] - pos[2];
        float bx = pos[9] - pos[3], by = pos[10] - pos[4], bz = pos[11] - pos[5];
        float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx;
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        return len == 0f ? new float[] {0, 0, 1} : new float[] {x / len, y / len, z / len};
    }

    /**
     * The flat texels with those a 3D head covers entirely taken out: a texel whose four corners lie inside a box (that is thicker than the
     * texel's slab on both faces) is hidden anyway and would only z-fight with the box where their planes met.
     */
    public static List<HaftedLayers.Texel> uncovered(List<HaftedLayers.Texel> texels, List<HaftedLayers.SolidHead> heads, java.util.function.Function<String, Def> defs) {
        List<Placed> boxes = new ArrayList<>();
        List<float[]> origin = new ArrayList<>();
        List<HaftedLayers.SolidHead> flip = new ArrayList<>();
        for (HaftedLayers.SolidHead h : heads) {
            Def d = defs.apply(h.name());
            if (d == null)
                continue;
            for (Box b : d.boxes()) {
                boxes.add(placed(d, b, h));
                origin.add(new float[] {HaftedLayers.SOCKET_X + h.dx() + 0.5f, 16f - (HaftedLayers.SOCKET_Y + h.dy() + 0.5f)});
                flip.add(h);
            }
        }
        if (boxes.isEmpty())
            return texels;
        List<HaftedLayers.Texel> out = new ArrayList<>(texels.size());
        for (HaftedLayers.Texel t : texels) {
            boolean hidden = false;
            for (int i = 0; i < boxes.size() && !hidden; i++)
                hidden = covers(boxes.get(i), origin.get(i), flip.get(i), t);
            if (!hidden)
                out.add(t);
        }
        return out;
    }

    private static boolean covers(Placed p, float[] o, HaftedLayers.SolidHead head, HaftedLayers.Texel texel) {
        int x = texel.x(), y = texel.y();
        if (p.z0 > -texel.depth() / 2 - 0.01f || p.z1 < texel.depth() / 2 + 0.01f)
            return false;
        double rad = Math.toRadians(p.turn()), cos = Math.cos(rad), sin = Math.sin(rad);
        float g = p.inflate();
        for (int k = 0; k < 4; k++) {
            float mx = x + (k & 1), my = 16f - (y + (k >> 1));
            float dx = mx - o[0], dy = my - o[1];
            // Model offset back to the frame: s = (-dx + dy) / sqrt 2, t = (dx + dy) / sqrt 2.
            float s = (-dx + dy) * ROOT_HALF, t = (dx + dy) * ROOT_HALF;
            if (head.mirrored())
                s = -s;
            if (head.twin() && s < -1e-4f)
                return false;
            float ds = s - p.ps, dt = t - p.pt;
            float rs = p.ps + (float) (ds * cos + dt * sin), rt = p.pt + (float) (-ds * sin + dt * cos);
            if (rs < p.s0 - g || rs > p.s1 + g || rt < p.t0 - g || rt > p.t1 + g)
                return false;
        }
        return true;
    }
}

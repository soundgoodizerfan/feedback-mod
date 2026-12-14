// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.item;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Where each part of a modular item really is on screen, read from the geometry the renderer draws. A renderer says which socket it is about
 * to draw with {@link #part(String)} (a static call that does nothing unless a trace is active); while a {@link Trace} is active every vertex
 * written through the traced buffers is recorded under the current socket and still passed on to the real buffer. The vertices of a draw
 * through {@code GuiGraphics} are already in GUI space, so recording during the draw the player sees puts a mark on its part by construction.
 *
 * <p>Use: {@code g2 = PartTrace.begin(g, trace)}, draw with {@code g2}, {@code PartTrace.end()} (see {@code GunPreview.drawStack}, which does it
 * for the Blueprint board). Render thread only; nothing is allocated when no trace is active.
 */
public final class PartTrace {

    private PartTrace() {
    }

    /** The trace being recorded, or null. Render thread only. */
    private static Trace active;

    /** Whether a trace is recording (a renderer that draws through a buffer of its own asks, to wrap it with {@link #source}). */
    public static boolean active() {
        return active != null;
    }

    /** What follows is drawn for {@code socket}; null for no part. No effect when no trace is active. */
    public static void part(String socket) {
        Trace t = active;
        if (t != null)
            t.current = socket;
    }

    /** As {@link #part} for a gun's role letter, through {@link #letters}; a letter no socket owns draws for no part. */
    public static void letter(String letter) {
        Trace t = active;
        if (t != null)
            t.current = t.letters.get(letter);
    }

    /** The sockets a gun's role letters stand for in the item being traced. */
    public static void letters(Map<String, String> letters) {
        Trace t = active;
        if (t != null) {
            t.letters.clear();
            t.letters.putAll(letters);
        }
    }

    /**
     * The sockets in order, for a model baked from JSON whose quads are tinted by the socket's place (tint layer n is the type's nth socket):
     * a quad with a tint index draws for that socket.
     */
    public static void tints(List<String> order) {
        Trace t = active;
        if (t != null)
            t.tints = order;
    }

    /** The model's own frame: the pose at which the renderer starts drawing the item (its axes are what a dimension line follows). */
    public static void frame(PoseStack pose) {
        Trace t = active;
        if (t != null)
            t.frame.set(pose.last().pose());
    }

    /** As {@link #frame(PoseStack)} for a frame given as a matrix from the model to GUI space. */
    public static void frame(Matrix4f modelToGui) {
        Trace t = active;
        if (t != null)
            t.frame.set(modelToGui);
    }

    /**
     * {@code real} as a source whose buffers are traced while a trace is active, else {@code real} itself: for a renderer that draws through
     * {@code Minecraft.renderBuffers().bufferSource()} and not the source it was given. End its batches on {@code real}.
     */
    public static MultiBufferSource source(MultiBufferSource.BufferSource real) {
        Trace t = active;
        return t == null ? real : rt -> t.wrap(rt, t.silent ? NOTHING : real.getBuffer(rt));
    }

    private static ByteBufferBuilder unused;

    /** A consumer that draws nothing, behind the recorders of a silent trace. */
    private static final VertexConsumer NOTHING = new VertexConsumer() {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    };

    /**
     * Starts recording {@code trace} (null: nothing is recorded and {@code g} comes back) and returns the graphics to draw with: a copy of
     * {@code g} at its current pose whose buffer source is traced. Pending drawing is flushed first so the order on screen is kept.
     */
    public static GuiGraphics begin(GuiGraphics g, Trace trace) {
        return begin(g, trace, false);
    }

    /**
     * As {@link #begin(GuiGraphics, Trace)}; {@code silent} records without drawing anything (a probe of a design nobody sees: how a part's
     * geometry moves when an axis does).
     */
    public static GuiGraphics begin(GuiGraphics g, Trace trace, boolean silent) {
        if (trace == null)
            return g;
        trace.silent = silent;
        g.flush();
        trace.reset();
        active = trace;
        trace.frame.set(g.pose().last().pose());
        if (unused == null)
            unused = new ByteBufferBuilder(16);
        GuiGraphics proxy = new GuiGraphics(Minecraft.getInstance(), new Source(g.bufferSource(), trace));
        proxy.pose().last().pose().set(g.pose().last().pose());
        proxy.pose().last().normal().set(g.pose().last().normal());
        return proxy;
    }

    /** Stops recording and works out the marks and bounds. */
    public static void end() {
        Trace t = active;
        active = null;
        if (t != null)
            t.finish();
    }

    /** The traced stand-in for a buffer source: hands out recording consumers over the real source's, ends batches on it. */
    private static final class Source extends MultiBufferSource.BufferSource {
        private final MultiBufferSource.BufferSource real;
        private final Trace trace;

        Source(MultiBufferSource.BufferSource real, Trace trace) {
            super(unused, new LinkedHashMap<>());
            this.real = real;
            this.trace = trace;
        }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            return trace.wrap(type, trace.silent ? NOTHING : real.getBuffer(type));
        }

        @Override
        public void endLastBatch() {
            if (!trace.silent)
                real.endLastBatch();
        }

        @Override
        public void endBatch() {
            if (!trace.silent)
                real.endBatch();
        }

        @Override
        public void endBatch(RenderType type) {
            if (!trace.silent)
                real.endBatch(type);
        }
    }

    /**
     * The recording of one draw and what it says about it: which sockets drew geometry, where each part's mark is on screen, and each part's
     * bounds in the model's own frame. Owned by whoever draws (the Blueprint board keeps one per plan and reuses it every frame).
     */
    public static final class Trace {
        private static final float MIN_AREA = 0.05f, EPSILON = 2e-3f, MIN_GAP = 9f;
        private static final int CANDIDATES = 6, SAMPLES = 9;

        final Map<String, String> letters = new HashMap<>();
        List<String> tints;
        String current;
        boolean silent;
        final Matrix4f frame = new Matrix4f();

        /** Four corners (x, y, z in GUI space) of every recorded polygon, and the socket index owning each. */
        private float[] verts = new float[4096 * 12];
        private int[] owner = new int[4096];
        /** Four texture coordinates per polygon and the texture's place in {@link #alphas}. */
        private float[] uvs = new float[4096 * 8];
        private int[] tex = new int[4096];
        private final List<Alpha> alphas = new ArrayList<>();
        private final List<Recorder> recorders = new ArrayList<>();
        private float[] weight = new float[4096];
        private int quads;
        private final List<String> names = new ArrayList<>();
        private final Map<String, Integer> index = new HashMap<>();
        // per polygon, worked out by finish()
        private float[] box = new float[4096 * 4], area = new float[4096];
        private int[] ordinal = new int[4096];
        private int[] seen = new int[0];

        private final Map<String, float[]> marks = new LinkedHashMap<>(), bounds = new LinkedHashMap<>();
        /** The polygon (its place among its socket's) and the sample on it each socket's mark took last frame, kept so a mark does not wander. */
        private final Map<String, int[]> picked = new HashMap<>();

        void reset() {
            quads = 0;
            alphas.clear();
            recorders.clear();
            names.clear();
            index.clear();
            letters.clear();
            tints = null;
            current = null;
            marks.clear();
            bounds.clear();
        }

        /** The sockets that drew geometry in the last trace, in the order they first drew. */
        public Set<String> drawn() {
            return new java.util.LinkedHashSet<>(names);
        }

        /** The screen point (GUI pixels) a socket's mark sits at, or null when it drew nothing. */
        public float[] mark(String socket) {
            return marks.get(socket);
        }

        /** The socket's bounds in the model's own frame as {minX, minY, minZ, maxX, maxY, maxZ}, or null when it drew nothing. */
        public float[] bounds(String socket) {
            return bounds.get(socket);
        }

        /** The matrix from the model's own frame to GUI space at the last trace. */
        public Matrix4f frame() {
            return new Matrix4f(frame);
        }

        /** The socket whose geometry is frontmost under the screen point, or null. */
        public String partAt(double x, double y) {
            int best = -1;
            float bestZ = -Float.MAX_VALUE;
            for (int q = 0; q < quads; q++) {
                if (area[q] < MIN_AREA || x < box[q * 4] || x > box[q * 4 + 1] || y < box[q * 4 + 2] || y > box[q * 4 + 3])
                    continue;
                float z = zAt(q, (float) x, (float) y);
                // frontmost wins; level, the one drawn later (an overlay on the same cubes) wins where its texel is painted
                if (!Float.isNaN(z) && (z > bestZ + EPSILON || z >= bestZ - EPSILON) && solidAt(q, (float) x, (float) y)) {
                    bestZ = z;
                    best = q;
                }
            }
            return best < 0 || owner[best] < 0 ? null : names.get(owner[best]);
        }

        Alpha alphaOf(RenderType type) {
            return Alpha.of(type);
        }

        VertexConsumer wrap(RenderType type, VertexConsumer out) {
            VertexFormat.Mode mode = type.mode();
            int per = mode == VertexFormat.Mode.QUADS ? 4 : mode == VertexFormat.Mode.TRIANGLES ? 3 : 0;
            // text (a name tag) is never a part
            if (per == 0 || type.toString().startsWith("RenderType[text"))
                return out;
            Recorder r = new Recorder(this, out, per, alphaOf(type));
            recorders.add(r);
            return r;
        }

        void add(float[] poly, float[] uv, int per, Alpha alpha) {
            // A polygon drawn for no part (the mannequin's own body) is kept as something that can hide a part.
            String socket = current;
            if (quads == owner.length) {
                owner = Arrays.copyOf(owner, quads * 2);
                verts = Arrays.copyOf(verts, quads * 24);
                uvs = Arrays.copyOf(uvs, quads * 16);
                tex = Arrays.copyOf(tex, quads * 2);
            }
            int at = quads * 12;
            for (int i = 0; i < 4; i++) {
                int from = Math.min(i, per - 1) * 3;
                verts[at++] = poly[from];
                verts[at++] = poly[from + 1];
                verts[at++] = poly[from + 2];
            }
            int ua = quads * 8;
            for (int i = 0; i < 4; i++) {
                int from = Math.min(i, per - 1) * 2;
                uvs[ua++] = uv[from];
                uvs[ua++] = uv[from + 1];
            }
            int slot = alphas.indexOf(alpha);
            if (slot < 0) {
                slot = alphas.size();
                alphas.add(alpha);
            }
            tex[quads] = slot;
            Integer idx = socket == null ? Integer.valueOf(-1) : index.get(socket);
            if (idx == null) {
                idx = names.size();
                index.put(socket, idx);
                names.add(socket);
            }
            owner[quads++] = idx;
        }

        private void finish() {
            for (Recorder r : recorders)
                r.commit();
            if (box.length < quads * 4 || weight.length < quads) {
                weight = new float[quads];
                box = new float[quads * 4];
                area = new float[quads];
                ordinal = new int[quads];
            }
            seen = new int[names.size()];
            for (int q = 0; q < quads; q++) {
                int v = q * 12;
                float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
                for (int i = 0; i < 4; i++) {
                    float x = verts[v + i * 3], y = verts[v + i * 3 + 1];
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
                box[q * 4] = minX;
                box[q * 4 + 1] = maxX;
                box[q * 4 + 2] = minY;
                box[q * 4 + 3] = maxY;
                float a = 0;
                for (int i = 0; i < 4; i++) {
                    int j = (i + 1) % 4;
                    a += verts[v + i * 3] * verts[v + j * 3 + 1] - verts[v + j * 3] * verts[v + i * 3 + 1];
                }
                area[q] = Math.abs(a) / 2f;
                ordinal[q] = owner[q] < 0 ? 0 : seen[owner[q]]++;
                weight[q] = area[q] * clearShare(q);
            }
            bound();
            pick();
        }

        /** Each socket's bounds in the model's own frame. */
        private void bound() {
            Matrix4f inverse = new Matrix4f(frame).invert();
            Vector3f p = new Vector3f();
            float[][] b = new float[names.size()][];
            for (int q = 0; q < quads; q++) {
                if (owner[q] < 0)
                    continue;
                float[] bb = b[owner[q]];
                if (bb == null) {
                    bb = b[owner[q]] = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
                }
                for (int i = 0; i < 4; i++) {
                    inverse.transformPosition(verts[q * 12 + i * 3], verts[q * 12 + i * 3 + 1], verts[q * 12 + i * 3 + 2], p);
                    bb[0] = Math.min(bb[0], p.x);
                    bb[1] = Math.min(bb[1], p.y);
                    bb[2] = Math.min(bb[2], p.z);
                    bb[3] = Math.max(bb[3], p.x);
                    bb[4] = Math.max(bb[4], p.y);
                    bb[5] = Math.max(bb[5], p.z);
                }
            }
            for (int s = 0; s < b.length; s++)
                if (b[s] != null)
                    bounds.put(names.get(s), b[s]);
        }

        /**
         * A mark for every socket: a point on one of its polygons that nothing in front covers and whose texel is not clear, the polygon kept
         * from frame to frame while it stays about as good as the best, and away from the marks already placed. Polygons count by their
         * painted area, so a part painted on the same cubes as another (studs, accent bands) takes its own texels. A socket with nothing
         * visible takes its largest painted polygon.
         */
        private void pick() {
            candidates.clear();
            List<float[]> placed = new ArrayList<>();
            for (int s = 0; s < names.size(); s++) {
                int[] top = new int[CANDIDATES];
                int count = 0;
                int previousQuad = -1;
                int[] before = picked.get(names.get(s));
                for (int q = 0; q < quads; q++) {
                    if (owner[q] != s || weight[q] < MIN_AREA)
                        continue;
                    if (before != null && ordinal[q] == before[0])
                        previousQuad = q;
                    // keep the largest few, largest first
                    int at = count;
                    while (at > 0 && weight[top[at - 1]] < weight[q])
                        at--;
                    if (at < CANDIDATES) {
                        System.arraycopy(top, at, top, at + 1, Math.min(count, CANDIDATES - 1) - at);
                        top[at] = q;
                        count = Math.min(count + 1, CANDIDATES);
                    }
                }
                if (count == 0)
                    continue;
                float[] found = null;
                int[] kept = null;
                for (int gap = 0; gap < 2 && found == null; gap++) {
                    float gapPx = gap == 0 ? MIN_GAP : 0f;
                    // the polygon used last frame goes first while it is not much smaller than the best
                    if (previousQuad >= 0 && weight[previousQuad] >= weight[top[0]] * 0.55f) {
                        for (int k = 0; k < SAMPLES && found == null; k++) {
                            int sample = (before[1] + k) % SAMPLES;
                            float[] p = sample(previousQuad, sample, placed, gapPx);
                            if (p != null) {
                                found = p;
                                kept = new int[]{ordinal[previousQuad], sample};
                            }
                        }
                    }
                    for (int c = 0; c < count && found == null; c++)
                        for (int sample = 0; sample < SAMPLES && found == null; sample++) {
                            float[] p = sample(top[c], sample, placed, gapPx);
                            if (p != null) {
                                found = p;
                                kept = new int[]{ordinal[top[c]], sample};
                            }
                        }
                }
                if (found == null) {
                    // everything of it is under something else: its largest polygon's middle, even if hidden
                    int v = top[0] * 12;
                    found = new float[]{(verts[v] + verts[v + 3] + verts[v + 6] + verts[v + 9]) / 4f, (verts[v + 1] + verts[v + 4] + verts[v + 7] + verts[v + 10]) / 4f};
                    kept = new int[]{ordinal[top[0]], 0};
                }
                picked.put(names.get(s), kept);
                marks.put(names.get(s), found);
                placed.add(found);
            }
        }

        /** The share of polygon {@code q}'s texels (a 4 by 4 grid) that are not clear; 1 when its texture cannot be read. */
        private float clearShare(int q) {
            Alpha a = alphas.get(tex[q]);
            if (a == Alpha.UNKNOWN)
                return 1f;
            int u = q * 8;
            int hit = 0;
            for (int i = 0; i < 4; i++)
                for (int j = 0; j < 4; j++) {
                    float s = (i + 0.5f) / 4f, t = (j + 0.5f) / 4f;
                    float tu = lerp(lerp(uvs[u], uvs[u + 2], s), lerp(uvs[u + 6], uvs[u + 4], s), t);
                    float tv = lerp(lerp(uvs[u + 1], uvs[u + 3], s), lerp(uvs[u + 7], uvs[u + 5], s), t);
                    if (a.solid(tu, tv))
                        hit++;
                }
            return hit / 16f;
        }

        private static float lerp(float a, float b, float t) {
            return a + (b - a) * t;
        }

        /** The candidate mark points of each polygon, worked out once per frame: {x, y, u, v} rows, best first. */
        private final Map<Integer, float[][]> candidates = new HashMap<>();

        /**
         * Where a mark may sit on polygon {@code q}: the middle of the texels of its texture that are drawn, nearest the polygon's middle first
         * (so a mark is on paint, never on a texel edge); for a texture that cannot be read, the polygon's middle and points pulled toward its
         * corners.
         */
        private float[][] points(int q) {
            return candidates.computeIfAbsent(q, k -> {
                int v = q * 12, u = q * 8;
                Alpha a = alphas.get(tex[q]);
                List<float[]> out = new ArrayList<>();
                if (a.image == null) {
                    float cx = (verts[v] + verts[v + 3] + verts[v + 6] + verts[v + 9]) / 4f, cy = (verts[v + 1] + verts[v + 4] + verts[v + 7] + verts[v + 10]) / 4f;
                    float cu = (uvs[u] + uvs[u + 2] + uvs[u + 4] + uvs[u + 6]) / 4f, cv = (uvs[u + 1] + uvs[u + 3] + uvs[u + 5] + uvs[u + 7]) / 4f;
                    out.add(new float[]{cx, cy, cu, cv});
                    for (int n = 1; n < SAMPLES; n++) {
                        int i = ((n - 1) % 4) * 3, j = ((n - 1) % 4) * 2;
                        float f = n <= 4 ? 0.5f : 0.85f;
                        out.add(new float[]{cx + (verts[v + i] - cx) * f, cy + (verts[v + i + 1] - cy) * f, cu + (uvs[u + j] - cu) * f, cv + (uvs[u + j + 1] - cv) * f});
                    }
                    return out.toArray(new float[0][]);
                }
                int w = a.image.getWidth(), h = a.image.getHeight();
                float u0 = uvs[u], v0 = uvs[u + 1];
                float au = uvs[u + 2] - u0, av = uvs[u + 3] - v0, bu = uvs[u + 6] - u0, bv = uvs[u + 7] - v0;
                float det = au * bv - bu * av;
                if (Math.abs(det) < 1e-9f)
                    return new float[0][];
                float umin = Math.min(Math.min(uvs[u], uvs[u + 2]), Math.min(uvs[u + 4], uvs[u + 6])), umax = Math.max(Math.max(uvs[u], uvs[u + 2]), Math.max(uvs[u + 4], uvs[u + 6]));
                float vmin = Math.min(Math.min(uvs[u + 1], uvs[u + 3]), Math.min(uvs[u + 5], uvs[u + 7])), vmax = Math.max(Math.max(uvs[u + 1], uvs[u + 3]), Math.max(uvs[u + 5], uvs[u + 7]));
                List<float[]> found = new ArrayList<>();
                for (int py = (int) Math.floor(vmin * h + 1e-3f); py < Math.ceil(vmax * h - 1e-3f); py++)
                    for (int px = (int) Math.floor(umin * w + 1e-3f); px < Math.ceil(umax * w - 1e-3f); px++) {
                        float uc = (px + 0.5f) / w, vc = (py + 0.5f) / h;
                        if (!a.solid(uc, vc))
                            continue;
                        float s = ((uc - u0) * bv - bu * (vc - v0)) / det, t = (au * (vc - v0) - av * (uc - u0)) / det;
                        float x = verts[v] + s * (verts[v + 3] - verts[v]) + t * (verts[v + 9] - verts[v]);
                        float y = verts[v + 1] + s * (verts[v + 4] - verts[v + 1]) + t * (verts[v + 10] - verts[v + 1]);
                        found.add(new float[]{x, y, uc, vc, (s - 0.5f) * (s - 0.5f) + (t - 0.5f) * (t - 0.5f)});
                    }
                found.sort((p1, p2) -> Float.compare(p1[4], p2[4]));
                for (int i = 0; i < Math.min(found.size(), SAMPLES); i++)
                    out.add(found.get(i));
                return out.toArray(new float[0][]);
            });
        }

        /** Point {@code n} of a polygon's candidates if nothing in front covers it and no placed mark is within {@code gap}; else null. */
        private float[] sample(int q, int n, List<float[]> placed, float gap) {
            float[][] pts = points(q);
            if (n >= pts.length)
                return null;
            float x = pts[n][0], y = pts[n][1];
            int v = q * 12;
            for (float[] other : placed)
                if ((other[0] - x) * (other[0] - x) + (other[1] - y) * (other[1] - y) < gap * gap)
                    return null;
            float z = zAt(q, x, y);
            if (Float.isNaN(z))
                z = (verts[v + 2] + verts[v + 5] + verts[v + 8] + verts[v + 11]) / 4f;
            for (int o = 0; o < quads; o++) {
                if (o == q || area[o] < MIN_AREA || x < box[o * 4] || x > box[o * 4 + 1] || y < box[o * 4 + 2] || y > box[o * 4 + 3])
                    continue;
                float oz = zAt(o, x, y);
                if (Float.isNaN(oz))
                    continue;
                // in front; or level and drawn later by another part (an overlay layer on the same cubes covers where it is painted)
                boolean covers = oz > z + EPSILON || (oz >= z - EPSILON && o > q && owner[o] != owner[q]);
                if (covers && solidAt(o, x, y))
                    return null;
            }
            return new float[]{x, y};
        }

        /** Whether polygon {@code q}'s texel under the screen point is not clear (true when it cannot be read). */
        private boolean solidAt(int q, float x, float y) {
            Alpha a = alphas.get(tex[q]);
            if (a == Alpha.UNKNOWN)
                return true;
            int v = q * 12, u = q * 8;
            float[] uv = new float[2];
            if (!uvAt(v, v + 3, v + 6, u, u + 2, u + 4, x, y, uv) && !uvAt(v, v + 6, v + 9, u, u + 4, u + 6, x, y, uv))
                return true;
            return a.solid(uv[0], uv[1]);
        }

        private boolean uvAt(int a, int b, int c, int ua, int ub, int uc, float x, float y, float[] out) {
            float ax = verts[a], ay = verts[a + 1], bx = verts[b], by = verts[b + 1], cx = verts[c], cy = verts[c + 1];
            float d = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy);
            if (Math.abs(d) < 1e-6f)
                return false;
            float p = ((by - cy) * (x - cx) + (cx - bx) * (y - cy)) / d, w = ((cy - ay) * (x - cx) + (ax - cx) * (y - cy)) / d, t = 1f - p - w;
            if (p < -1e-4f || w < -1e-4f || t < -1e-4f)
                return false;
            out[0] = p * uvs[ua] + w * uvs[ub] + t * uvs[uc];
            out[1] = p * uvs[ua + 1] + w * uvs[ub + 1] + t * uvs[uc + 1];
            return true;
        }

        /** The depth of polygon {@code q} under the screen point, or NaN when the point is outside it (larger is nearer the viewer). */
        private float zAt(int q, float x, float y) {
            int v = q * 12;
            float z = triangle(v, v + 3, v + 6, x, y);
            return Float.isNaN(z) ? triangle(v, v + 6, v + 9, x, y) : z;
        }

        private float triangle(int a, int b, int c, float x, float y) {
            float ax = verts[a], ay = verts[a + 1], bx = verts[b], by = verts[b + 1], cx = verts[c], cy = verts[c + 1];
            float d = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy);
            if (Math.abs(d) < 1e-6f)
                return Float.NaN;
            float u = ((by - cy) * (x - cx) + (cx - bx) * (y - cy)) / d, w = ((cy - ay) * (x - cx) + (ax - cx) * (y - cy)) / d, t = 1f - u - w;
            float slack = -1e-4f;
            if (u < slack || w < slack || t < slack)
                return Float.NaN;
            return u * verts[a + 2] + w * verts[b + 2] + t * verts[c + 2];
        }
    }

    /** Which texels of a texture are drawn (not clear), for the render type being recorded. */
    private static final class Alpha {
        /** A texture that cannot be read: every texel counts as drawn. */
        static final Alpha UNKNOWN = new Alpha(null);
        private static final Map<ResourceLocation, Alpha> CACHE = new HashMap<>();
        private final NativeImage image;
        private AbstractTexture owner;

        private Alpha(NativeImage image) {
            this.image = image;
        }

        boolean solid(float u, float v) {
            if (image == null)
                return true;
            int x = Math.min(image.getWidth() - 1, Math.max(0, (int) (u * image.getWidth())));
            int y = Math.min(image.getHeight() - 1, Math.max(0, (int) (v * image.getHeight())));
            return (image.getPixelRGBA(x, y) >>> 24) >= 26;
        }

        static Alpha of(RenderType type) {
            try {
                if (!(type instanceof RenderType.CompositeRenderType c))
                    return UNKNOWN;
                var texture = c.state.textureState.cutoutTexture();
                if (texture.isEmpty())
                    return UNKNOWN;
                ResourceLocation id = texture.get();
                Minecraft mc = Minecraft.getInstance();
                AbstractTexture live = mc.getTextureManager().getTexture(id);
                if (live instanceof DynamicTexture dyn)
                    return dyn.getPixels() == null ? UNKNOWN : new Alpha(dyn.getPixels());
                Alpha cached = CACHE.get(id);
                if (cached != null && cached.owner == live)
                    return cached;
                Alpha made = UNKNOWN;
                var resource = mc.getResourceManager().getResource(id);
                if (resource.isPresent())
                    try (var in = resource.get().open()) {
                        made = new Alpha(NativeImage.read(in));
                    }
                if (made != UNKNOWN)
                    made.owner = live;
                CACHE.put(id, made);
                return made;
            } catch (Exception e) {
                return UNKNOWN;
            }
        }
    }

    /** A vertex consumer that notes each polygon's corners (and texture coordinates) under the trace's current socket and passes everything on. */
    private static final class Recorder implements VertexConsumer {
        private final Trace trace;
        private final VertexConsumer out;
        private final int per;
        private final Alpha alpha;
        private final float[] poly = new float[12], uv = new float[8];
        private int count;
        /** The socket the polygon being written belongs to (a polygon is complete only once its last vertex has its coordinates). */
        private String socket;

        Recorder(Trace trace, VertexConsumer out, int per, Alpha alpha) {
            this.trace = trace;
            this.out = out;
            this.per = per;
            this.alpha = alpha;
        }

        /** Hands a finished polygon to the trace. */
        void commit() {
            if (count == per) {
                String was = trace.current;
                trace.current = socket;
                trace.add(poly, uv, per, alpha);
                trace.current = was;
                count = 0;
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            commit();
            poly[count * 3] = x;
            poly[count * 3 + 1] = y;
            poly[count * 3 + 2] = z;
            if (count == 0)
                socket = trace.current;
            count++;
            out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            out.setColor(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (count > 0 && count <= per) {
                uv[(count - 1) * 2] = u;
                uv[(count - 1) * 2 + 1] = v;
            }
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }

        /** A baked quad tinted by a socket's place draws for that socket. */
        private String tinted(BakedQuad quad) {
            List<String> order = trace.tints;
            int tint = quad.getTintIndex();
            return order != null && tint >= 0 && tint < order.size() ? order.get(tint) : trace.current;
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue, float alpha, int light, int overlay) {
            String was = trace.current;
            trace.current = tinted(quad);
            VertexConsumer.super.putBulkData(pose, quad, red, green, blue, alpha, light, overlay);
            trace.current = was;
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] brightness, float red, float green, float blue, float alpha, int[] lightmap,
                int overlay, boolean readAlpha) {
            String was = trace.current;
            trace.current = tinted(quad);
            VertexConsumer.super.putBulkData(pose, quad, brightness, red, green, blue, alpha, lightmap, overlay, readAlpha);
            trace.current = was;
        }
    }
}

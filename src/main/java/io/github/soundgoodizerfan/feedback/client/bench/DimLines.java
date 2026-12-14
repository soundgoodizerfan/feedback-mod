// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import io.github.soundgoodizerfan.feedback.Feedback;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.modular.schema.GearAxis;
import io.github.soundgoodizerfan.feedback.modular.schema.GearBuild;
import io.github.soundgoodizerfan.feedback.modular.schema.GearType;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Dimension lines against the Blueprint board's picture, like a drafting drawing: for each axis of the picked part a thin line with end
 * ticks beside the part, running the way that axis really stretches the part, a short label and a handle at the end that moves.
 *
 * <p>The direction is read from the drawn geometry and never from a table: the design is drawn (silently, see
 * {@code PartTrace.begin}) with the axis at its least and at its most, the part's bounds in the model's own frame are compared, and the frame
 * direction that changes most says which way the axis runs and which end of the part moves (what the rest of the model shifted by, as a
 * gun recentres itself on its barrel, is taken off first). The result is kept per design-without-that-axis, so it is worked out once and
 * not again until something else about the part changes, and one probe is drawn per frame at most. The line is projected through the live
 * frame every frame, so it turns with the model. A flat picture does the same with the texels the part owns, along and across the haft.
 *
 * <p>An axis that moves no visible geometry has no line (its panel slider remains); a line turned nearly end-on to the viewer is hidden.
 */
final class DimLines {

    /** How an axis moves the picked part: the frame direction (0 x, 1 y, 2 z), the moving end's change over the axis's whole range, and which end moves. */
    private record Move(int dir, float change, boolean upper) {
    }

    private record Key(GearBuild least, String role, String axis) {
    }

    /** The axes' designs of one role: the board knows how to draw a design with one axis set. */
    interface Designs {
        Optional<GearBuild> with(String role, String axis, float value);
    }

    private static final class Probe {
        final GearBuild least, most;
        ExplodedPlan planLeast;
        float[] boundsLeast, restLeast;
        Move move;
        boolean failed;
        final String axisName;

        Probe(GearBuild least, GearBuild most, String axisName) {
            this.least = least;
            this.most = most;
            this.axisName = axisName;
        }

        boolean done() {
            return failed || move != null;
        }
    }

    /** One dimension line as last laid out, in screen pixels. */
    static final class Line {
        final String role, axis;
        final GearAxis dim;
        /** The axis's range as probed, and its value now. */
        float least, most, value;
        /** The line's two ends (the fixed end, and the moving end where the handle is) and the part's own ends they stand off from. */
        float ax, ay, bx, by, pax, pay, pbx, pby;
        /** The screen change per unit of the axis along the line. */
        float ux, uy;
        /** The line's normal (the side it stands off to). */
        float nx, ny;
        String label = "", shortLabel = "";
        /** Where the label's box is (x, y, w, h), or null when it found no room and shows only while the line is hot. */
        int[] labelBox;

        Line(String role, String axis, GearAxis dim) {
            this.role = role;
            this.axis = axis;
            this.dim = dim;
        }
    }

    private static final int HANDLE = 3, TICK = 4, LABEL_H = 10, MIN_SHOWN = 4;

    private final Map<Key, Probe> probes = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Probe> eldest) {
            return size() > 48;
        }
    };
    /** The keys of the picked role's axes for the design now (rebuilt when the design changes), and the last good move of each axis for the frames in between. */
    private final Map<String, Key> keys = new HashMap<>();
    private final Map<String, Move> latest = new HashMap<>();
    private List<Line> lines = List.of();

    /** The design changed: the keys are worked out again (the probes themselves are kept, they are keyed by what they measured). */
    void reset() {
        keys.clear();
        lines = List.of();
    }

    List<Line> lines() {
        return lines;
    }

    /**
     * Works out the lines of {@code role} for this frame: draws at most one probe, then lays out a line for every axis that has a known move.
     * {@code g} is only used to run the silent probe draws; nothing is drawn by this.
     */
    void update(GuiGraphics g, GearType type, ExplodedPlan plan, String role, List<Map.Entry<String, GearAxis>> axes, Designs designs,
            ResourceLocation material, java.util.function.BiFunction<String, GearAxis, Float> valueOf, float cx, float cy, float side, float yaw,
            float pitch, boolean hidden) {
        lines = List.of();
        if (plan == null || role == null || hidden || axes.isEmpty())
            return;
        List<Line> out = new ArrayList<>();
        boolean drew = false;
        Map<Integer, Integer> stacked = new HashMap<>();
        for (Map.Entry<String, GearAxis> e : axes) {
            String name = e.getKey();
            GearAxis lim = e.getValue().limit(material);
            if (lim.max() <= lim.min())
                continue;
            Key key = keys.get(role + ":" + name);
            if (key == null) {
                Optional<GearBuild> least = designs.with(role, name, lim.min());
                if (least.isEmpty())
                    continue;
                key = new Key(least.get(), role, name);
                keys.put(role + ":" + name, key);
            }
            Probe probe = probes.get(key);
            if (probe == null) {
                Optional<GearBuild> most = designs.with(role, name, lim.max());
                if (most.isEmpty())
                    continue;
                probe = new Probe(key.least(), most.get(), name);
                probes.put(key, probe);
            }
            if (!probe.done() && (!drew || plan.kind == ExplodedPlan.Kind.FLAT)) {
                drew = true;
                step(g, type, plan, role, probe, cx, cy, side, yaw, pitch);
            }
            Move move = probe.move != null ? probe.move : latest.get(role + ":" + name);
            if (probe.move != null)
                latest.put(role + ":" + name, probe.move);
            if (move == null)
                continue;
            Line line = lay(plan, role, name, e.getValue(), lim, move, valueOf.apply(name, e.getValue()), cx, cy, side);
            if (line == null)
                continue;
            int k = stacked.merge(move.dir(), 1, Integer::sum) - 1;
            stand(plan, role, line, k, cx, cy, side);
            out.add(line);
        }
        lines = out;
    }

    // --- probing -------------------------------------------------------------------------------------

    private void step(GuiGraphics g, GearType type, ExplodedPlan live, String role, Probe p, float cx, float cy, float side, float yaw, float pitch) {
        try {
            if (p.planLeast == null) {
                p.planLeast = ExplodedPlan.fresh(type, p.least);
                if (p.planLeast == null) {
                    p.failed = true;
                    return;
                }
                if (p.planLeast.kind == ExplodedPlan.Kind.MODEL)
                    p.planLeast.probe(g, cx, cy, side, yaw, pitch);
                p.boundsLeast = p.planLeast.bounds(role);
                p.restLeast = rest(p.planLeast, role);
                if (p.boundsLeast == null) {
                    p.failed = true;
                    return;
                }
                if (p.planLeast.kind == ExplodedPlan.Kind.MODEL)
                    return;
            }
            ExplodedPlan most = ExplodedPlan.fresh(type, p.most);
            if (most == null) {
                p.failed = true;
                return;
            }
            if (most.kind == ExplodedPlan.Kind.MODEL)
                most.probe(g, cx, cy, side, yaw, pitch);
            float[] boundsMost = most.bounds(role);
            if (boundsMost == null) {
                p.failed = true;
                return;
            }
            p.move = moveOf(p.boundsLeast, p.restLeast, boundsMost, rest(most, role));
            if (p.move == null) {
                p.failed = true;
                Feedback.LOGGER.debug("dimension lines: {} of {} moves no visible geometry (bounds {} to {})", p.axisName, role,
                        java.util.Arrays.toString(p.boundsLeast), java.util.Arrays.toString(boundsMost));
            }
            p.planLeast = null;
        } catch (RuntimeException ex) {
            Feedback.LOGGER.warn("dimension probe failed for {}: {}", role, ex.toString());
            p.failed = true;
        }
    }

    /** The bounds of everything the picture shows but {@code role}, or null when it shows nothing else. */
    private static float[] rest(ExplodedPlan plan, String role) {
        float[] union = null;
        for (String other : plan.roles()) {
            if (other.equals(role))
                continue;
            float[] b = plan.bounds(other);
            if (b == null)
                continue;
            if (union == null)
                union = b.clone();
            else
                for (int i = 0; i < 3; i++) {
                    union[i] = Math.min(union[i], b[i]);
                    union[i + 3] = Math.max(union[i + 3], b[i + 3]);
                }
        }
        return union;
    }

    /** The direction and end the part's bounds say the axis moves, from the part at the axis's least and at its most; null when it moves nothing visible. */
    private static Move moveOf(float[] least, float[] restLeast, float[] most, float[] restMost) {
        float span = 0f;
        for (int c = 0; c < 3; c++)
            span = Math.max(span, Math.max(most[c + 3] - most[c], restMost == null ? 0f : restMost[c + 3] - restMost[c]));
        float eps = 0.015f * span;
        float best = 0f, bestMin = 0f, bestMax = 0f;
        int dir = -1;
        for (int c = 0; c < 3; c++) {
            // what the rest of the model shifted by (a gun recentres itself on its own length) is not the part's doing
            float shift = restLeast == null || restMost == null ? 0f : ((restMost[c] + restMost[c + 3]) - (restLeast[c] + restLeast[c + 3])) / 2f;
            float dMin = most[c] - least[c] - shift, dMax = most[c + 3] - least[c + 3] - shift;
            float score = Math.max(Math.abs(dMin), Math.abs(dMax));
            if (score > best) {
                best = score;
                bestMin = dMin;
                bestMax = dMax;
                dir = c;
            }
        }
        if (dir < 0 || best < eps)
            return null;
        boolean upper = Math.abs(bestMax) >= Math.abs(bestMin);
        return new Move(dir, upper ? bestMax : bestMin, upper);
    }

    // --- laying out ----------------------------------------------------------------------------------

    private static float[] toScreen(ExplodedPlan plan, Matrix4f frame, float x, float y, float z, float cx, float cy, float side) {
        if (plan.kind == ExplodedPlan.Kind.FLAT)
            return new float[]{cx - side / 2 + x * side / 16f, cy - side / 2 + y * side / 16f};
        Vector3f p = frame.transformPosition(x, y, z, new Vector3f());
        return new float[]{p.x, p.y};
    }

    private Line lay(ExplodedPlan plan, String role, String axis, GearAxis dim, GearAxis lim, Move move, float value, float cx, float cy, float side) {
        float[] b = plan.bounds(role);
        if (b == null)
            return null;
        Matrix4f frame = plan.kind == ExplodedPlan.Kind.MODEL ? plan.trace.frame() : null;
        int c = move.dir();
        float[] fixed = {(b[0] + b[3]) / 2, (b[1] + b[4]) / 2, (b[2] + b[5]) / 2}, moving = fixed.clone();
        fixed[c] = move.upper() ? b[c] : b[c + 3];
        moving[c] = move.upper() ? b[c + 3] : b[c];
        float[] f = toScreen(plan, frame, fixed[0], fixed[1], fixed[2], cx, cy, side);
        float[] m = toScreen(plan, frame, moving[0], moving[1], moving[2], cx, cy, side);
        float[] far = moving.clone();
        far[c] += move.change();
        float[] w = toScreen(plan, frame, far[0], far[1], far[2], cx, cy, side);
        float range = lim.max() - lim.min();
        float sx = w[0] - m[0], sy = w[1] - m[1];
        // turned nearly end-on: the whole range is a few pixels long, so there is nothing to grab or read
        if (sx * sx + sy * sy < MIN_SHOWN * MIN_SHOWN)
            return null;
        Line l = new Line(role, axis, dim);
        l.least = lim.min();
        l.most = lim.max();
        l.value = value;
        l.pax = f[0];
        l.pay = f[1];
        l.pbx = m[0];
        l.pby = m[1];
        l.ux = sx / range;
        l.uy = sy / range;
        return l;
    }

    /** Stands the line off the part, outward from the picture's middle, {@code k} lines further out when others run the same way. */
    private void stand(ExplodedPlan plan, String role, Line l, int k, float cx, float cy, float side) {
        float dx = l.pbx - l.pax, dy = l.pby - l.pay;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 1e-3f) {
            dx = l.ux;
            dy = l.uy;
            len = Mth.sqrt(dx * dx + dy * dy);
        }
        float tx = dx / len, ty = dy / len;
        float nx = -ty, ny = tx;
        float mx = (l.pax + l.pbx) / 2, my = (l.pay + l.pby) / 2;
        if ((mx - cx) * nx + (my - cy) * ny < 0f || Math.abs((mx - cx) * nx + (my - cy) * ny) < 1e-3f && ny > 0f) {
            nx = -nx;
            ny = -ny;
        }
        // clear of the part: its projected thickness across the line, then a gap, then a step for each line already there
        float half = thickness(plan, role, nx, ny, mx, my, cx, cy, side);
        float off = half + 6f + 11f * k;
        l.nx = nx;
        l.ny = ny;
        l.ax = l.pax + nx * off;
        l.ay = l.pay + ny * off;
        l.bx = l.pbx + nx * off;
        l.by = l.pby + ny * off;
    }

    /** How far the part's bounds reach from the line's middle along the normal, in pixels: the line stands just clear of the part. */
    private static float thickness(ExplodedPlan plan, String role, float nx, float ny, float mx, float my, float cx, float cy, float side) {
        float[] b = plan.bounds(role);
        Matrix4f frame = plan.kind == ExplodedPlan.Kind.MODEL ? plan.trace.frame() : null;
        float most = 0f;
        for (int i = 0; i < 8; i++) {
            float[] p = toScreen(plan, frame, (i & 1) == 0 ? b[0] : b[3], (i & 2) == 0 ? b[1] : b[4], (i & 4) == 0 ? b[2] : b[5], cx, cy, side);
            most = Math.max(most, (p[0] - mx) * nx + (p[1] - my) * ny);
        }
        return most;
    }

    /**
     * Seats each label beside its line where it overlaps nothing in {@code avoid} (x, y, w, h boxes: the callout boxes) nor another label;
     * a label with no room is left out and shows only while its line is hot.
     */
    void placeLabels(Font font, List<int[]> avoid, int[] bounds) {
        List<int[]> taken = new ArrayList<>(avoid);
        for (Line l : lines) {
            int w = font.width(l.label) + 4;
            for (int attempt = 0; attempt < 2 && l.labelBox == null; attempt++) {
                if (attempt == 1) {
                    // no room for the whole label: the figure alone
                    if (l.shortLabel.isEmpty())
                        break;
                    l.label = l.shortLabel;
                    w = font.width(l.label) + 4;
                }
                seat(l, w, taken, bounds);
            }
            if (l.labelBox != null)
                taken.add(l.labelBox);
        }
    }

    /** Seats a label {@code w} wide beside the line on the first side and place along it, or past an end, that clears {@code taken} and stays in {@code bounds}. */
    private static void seat(Line l, int w, List<int[]> taken, int[] bounds) {
        float mx = (l.ax + l.bx) / 2, my = (l.ay + l.by) / 2;
        float tx = l.bx - l.ax, ty = l.by - l.ay;
        float len = Math.max(1e-3f, Mth.sqrt(tx * tx + ty * ty));
        tx /= len;
        ty /= len;
        for (float side : new float[]{1f, -1f}) {
            // Before the side the part is on, past either end of the line: still clear of the model.
            if (side < 0f)
                for (float end : new float[]{1f, -1f}) {
                    float out = len / 2f + TICK + 4f + Math.abs(tx) * w / 2f + Math.abs(ty) * LABEL_H / 2f;
                    if (take(l, mx + tx * end * out, my + ty * end * out, w, taken, bounds))
                        return;
                }
            for (float along : new float[]{0f, -0.25f, 0.25f, -0.4f, 0.4f}) {
                float px = mx + tx * len * along + l.nx * side * (LABEL_H / 2f + 5f + Math.abs(l.nx) * w / 2f);
                float py = my + ty * len * along + l.ny * side * (LABEL_H / 2f + 5f);
                if (take(l, px, py, w, taken, bounds))
                    return;
            }
        }
    }

    /** Seats the label centred on (px, py) if it stays in {@code bounds} and clears {@code taken}. */
    private static boolean take(Line l, float px, float py, int w, List<int[]> taken, int[] bounds) {
        int[] box = {Math.round(px - w / 2f), Math.round(py - LABEL_H / 2f), w, LABEL_H};
        if (box[0] < bounds[0] || box[1] < bounds[1] || box[0] + w > bounds[0] + bounds[2] || box[1] + LABEL_H > bounds[1] + bounds[3])
            return false;
        for (int[] t : taken)
            if (box[0] < t[0] + t[2] && box[0] + w > t[0] && box[1] < t[1] + t[3] && box[1] + LABEL_H > t[1])
                return false;
        l.labelBox = box;
        return true;
    }

    // --- drawing and grabbing ------------------------------------------------------------------------

    private static int alpha(int colour, int a) {
        return (a << 24) | (colour & 0xFFFFFF);
    }

    /** Draws the lines; {@code hot} (hovered or being dragged) is drawn in the accent. */
    void draw(GuiGraphics g, Font font, GuiSkin skin, Line hot) {
        for (Line l : lines) {
            boolean on = l == hot;
            int colour = on ? skin.accent() : alpha(skin.ink(), 0xC0);
            int a = Math.round(l.ax), b = Math.round(l.ay), c = Math.round(l.bx), d = Math.round(l.by);
            // the part's own ends stand off to the line, like a drawing's extension lines
            GuiStyle.line(g, Math.round(l.pax), Math.round(l.pay), a, b, alpha(skin.dim(), 0x70));
            GuiStyle.line(g, Math.round(l.pbx), Math.round(l.pby), c, d, alpha(skin.dim(), 0x70));
            GuiStyle.line(g, a, b, c, d, colour);
            for (int end = 0; end < 2; end++) {
                int x = end == 0 ? a : c, y = end == 0 ? b : d;
                GuiStyle.line(g, Math.round(x - l.ny * TICK), Math.round(y + l.nx * TICK), Math.round(x + l.ny * TICK), Math.round(y - l.nx * TICK), colour);
            }
            g.fill(c - HANDLE, d - HANDLE, c + HANDLE + 1, d + HANDLE + 1, alpha(skin.well(), 0xE0));
            g.fill(c - HANDLE + 1, d - HANDLE + 1, c + HANDLE, d + HANDLE, on ? skin.ink() : skin.accent());
            if (l.labelBox != null || on) {
                int w = font.width(l.label) + 4;
                int[] box = l.labelBox != null ? l.labelBox : new int[]{Math.round(l.bx + l.nx * 8 - w / 2f), Math.round(l.by + l.ny * 8 - LABEL_H / 2f), w, LABEL_H};
                g.fill(box[0], box[1], box[0] + box[2], box[1] + box[3], alpha(skin.well(), 0xC8));
                g.drawString(font, l.label, box[0] + 2, box[1] + 1, on ? skin.accent() : skin.ink(), false);
            }
        }
    }

    /** The line whose handle or body is under the pointer, or null. */
    Line at(double mx, double my) {
        for (int i = lines.size() - 1; i >= 0; i--) {
            Line l = lines.get(i);
            if (Math.abs(mx - l.bx) <= HANDLE + 2 && Math.abs(my - l.by) <= HANDLE + 2)
                return l;
            if (distance(l, mx, my) <= 3.0)
                return l;
        }
        return null;
    }

    private static double distance(Line l, double px, double py) {
        double dx = l.bx - l.ax, dy = l.by - l.ay, len2 = dx * dx + dy * dy;
        double t = len2 < 1e-6 ? 0 : Mth.clamp(((px - l.ax) * dx + (py - l.ay) * dy) / len2, 0, 1);
        double x = l.ax + t * dx - px, y = l.ay + t * dy - py;
        return Math.sqrt(x * x + y * y);
    }

    /**
     * The axis value that puts the line's handle under the pointer, {@code grabX}/{@code grabY} being where on the handle it was taken: the
     * pointer's travel along the line over the pixels one unit of the axis moves it by, from the value the line has now. The line is laid out
     * again every frame, so a model that rescales as it grows is followed.
     */
    static float valueAt(Line l, double px, double py, double grabX, double grabY) {
        float per = l.ux * l.ux + l.uy * l.uy;
        if (per < 1e-6f)
            return l.value;
        float along = (float) ((px - grabX - l.bx) * l.ux + (py - grabY - l.by) * l.uy);
        return l.value + along / per;
    }
}

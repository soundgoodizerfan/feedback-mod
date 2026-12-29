// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.type;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A blade reshaped as a whole. Its cuts are laid out at its length, then its metal is drawn again wider or narrower, tapering or bent, and
 * outlined afresh, so a point stays a point at any width and an outline never tears. Every texel is still one of the sprite's own.
 *
 * <p>Along the blade is {@code v = x - y} and across it {@code s = x + y}, both in texels of the cuts' own frame; a texel exists only where the
 * two are both even or both odd.
 */
final class HaftedBlade {

    /** The share of a blade's length its point takes up for each row the blade is wider by: a broad blade is cut to a long point, never square. */
    private static final float POINT_SHARE = 0.12f;
    /** The texels a widened head's point takes up, on a blade that is slimmer behind it. */
    private static final float HEAD_POINT = 8;
    /** The share of a tapered blade's length that is one row wide. */
    private static final float TAPER_NEEDLE = 0.15f;
    /** The longest dip in a widened blade's edge that is filled, in texels. */
    private static final int NOTCH = 2;
    /** Rows a curved blade has bent up-left by, over the square of the texels from its base. */
    private static final float BEND = 0.007f;
    /** Texels along a blade shorter than its art for each row it may be wide. */
    private static final float KNIFE_SLIM = 3.5f;
    /** The haft's line across the blade, which a tapered or leaf one is even about. */
    private static final int AXIS = 15;
    /** Texels of a leaf blade's tip that are one row wide. */
    private static final int NEEDLE = 2;
    /** Where along it, from 0 at the guard to 1 at the tip, a leaf blade is broadest. */
    private static final float LEAF_BROADEST = 0.55f;
    /** How many times longer than its half width a leaf blade is at least, in texels along and rows across: a short one is slim, not round. */
    private static final int LEAF_SLIM = 5;

    /** What a blade's outline does over its whole length: a tapered or leaf one is drawn from its own profile, as its art holds good at one length only. */
    enum Shape {
        AS_DRAWN, CURVED, TAPERED, LEAF;

        static Shape of(String stem) {
            return switch (stem) {
                case "head_blade_curved" -> CURVED;
                case "head_blade_tapered" -> TAPERED;
                case "head_blade_leaf" -> LEAF;
                default -> AS_DRAWN;
            };
        }
    }

    /** A cut in place: its file and how many steps up the haft it sits. */
    record Cut(String file, int step) {
    }

    private record Source(int cut, int ux, int uy, int lum) {
    }

    private record At(int x, int y) {
    }

    private final Map<At, Source> drawn = new HashMap<>();
    /** The rows of metal at each {@code v}: {@code {first, last}}. */
    private final TreeMap<Integer, int[]> metal = new TreeMap<>();
    private final Map<At, Source> out = new HashMap<>();
    /** Where the metal starts, where it ends as laid out, and where it ends once shortened. */
    private int base, last, tip;

    private HaftedBlade(HaftedLayers.Sprites sprites, List<Cut> cuts, int shorter) {
        for (int i = 0; i < cuts.size(); i++) {
            Cut cut = cuts.get(i);
            for (int y = 0; y < HaftedLayers.SIZE; y++)
                for (int x = 0; x < HaftedLayers.SIZE; x++) {
                    int lum = sprites.lum(cut.file(), x, y);
                    if (lum >= 0)
                        drawn.put(new At(x + cut.step(), y - cut.step()), new Source(i, x, y, lum));
                }
        }
        drawn.forEach((at, source) -> {
            if (inside(at))
                metal.merge(at.x() - at.y(), new int[] {at.x() + at.y(), at.x() + at.y()},
                        (a, b) -> new int[] {Math.min(a[0], b[0]), Math.max(a[1], b[1])});
        });
        if (!metal.isEmpty()) {
            base = metal.firstKey();
            last = metal.lastKey();
            tip = Math.max(base + 1, last - 2 * shorter);
        }
    }

    /** The place along the blade as laid out that is drawn at {@code v} of the shortened one. */
    private int laid(int v) {
        return tip == last ? v : base + Math.round((v - base) * (last - base) / (float) (tip - base));
    }

    /**
     * What each cut draws of the reshaped blade: {@code (x, y)} of the cuts' frame to the sprite's texel, packed by {@link HaftedLayers.Form}.
     * Null when the cuts hold no metal to reshape.
     *
     * @param shorter steps up the haft it is shorter by than its cuts laid end to end
     * @param more    rows its metal is wider by, or narrower
     */
    static List<Map<Integer, Integer>> cells(HaftedLayers.Sprites sprites, List<Cut> cuts, int shorter, int more, Shape shape) {
        HaftedBlade blade = new HaftedBlade(sprites, cuts, shorter);
        if (blade.metal.isEmpty())
            return null;
        blade.forge(more, shape);
        blade.outline();
        List<Map<Integer, Integer>> cells = new java.util.ArrayList<>();
        for (int i = 0; i < cuts.size(); i++)
            cells.add(new HashMap<>());
        blade.out.forEach((at, from) -> cells.get(from.cut()).put(HaftedLayers.Form.pack(at.x(), at.y()), HaftedLayers.Form.pack(from.ux(), from.uy())));
        return cells;
    }

    /** Whether a texel is metal and not outline: drawn on all four sides. */
    private boolean inside(At at) {
        return drawn.containsKey(new At(at.x() + 1, at.y())) && drawn.containsKey(new At(at.x() - 1, at.y()))
                && drawn.containsKey(new At(at.x(), at.y() + 1)) && drawn.containsKey(new At(at.x(), at.y() - 1));
    }

    /** The metal's edges at {@code v}, evened out between the even rows and the odd ones. */
    private int[] span(int v) {
        int[] here = metal.get(v), down = metal.get(v - 1), up = metal.get(v + 1);
        if (here == null)
            return down == null ? up : down;
        int lo = here[0], hi = here[1];
        for (int[] by : new int[][] {down, up})
            if (by != null) {
                lo = Math.max(here[0] - 1, Math.min(lo, by[0]));
                hi = Math.min(here[1] + 1, Math.max(hi, by[1]));
            }
        return new int[] {lo, hi};
    }

    /** The rows of metal a leaf blade has either side of the haft's line, {@code left} texels before its tip, so its two edges always match. */
    private static int leaf(int broad, int left, int length) {
        if (left < NEEDLE)
            return 0;
        broad = Math.max(1, Math.min(broad, length / LEAF_SLIM));
        float along = 1 - left / (float) length;
        int waist = Math.max(1, broad - 2);
        if (along < LEAF_BROADEST) {
            float up = along / LEAF_BROADEST;
            return waist + Math.round((broad - waist) * up * up * (3 - 2 * up));
        }
        float on = (along - LEAF_BROADEST) / (1 - LEAF_BROADEST);
        return Math.max(1, Math.round(broad * (1 - on * (float) Math.sqrt(on))));
    }

    private void forge(int more, Shape shape) {
        boolean curved = shape == Shape.CURVED, profiled = shape == Shape.TAPERED || shape == Shape.LEAF;
        int widest = 0, broadest = base;
        for (int v = base; v <= last; v++)
            if (span(v) != null && span(v)[1] - span(v)[0] + 1 > widest) {
                widest = span(v)[1] - span(v)[0] + 1;
                broadest = v;
            }
        int broad = Math.max(1, Math.round((widest + more - 1) / 2f)), length = Math.max(1, tip - base);
        // A knife is slim for its length too, or it is all width.
        int slim = tip == last ? Integer.MAX_VALUE : Math.max(1, Math.round(length / KNIFE_SLIM + more / 3f));
        broad = Math.min(broad, Math.max(1, slim / 2));
        int[] end = span(last), middle = span((base + last) / 2);
        int blunt = Math.max(1, end[1] - end[0] + 2 - more), body = middle == null ? widest : middle[1] - middle[0] + 1;
        // A head on a slimmer blade (a spear's) keeps its point to itself, or the point would run on down the blade and swallow it.
        boolean headed = false;
        for (int v = (base + last) / 2; v <= last && end[1] - end[0] <= 2; v++)
            headed |= span(v) != null && span(v)[1] - span(v)[0] > body;
        float point = headed ? HEAD_POINT : Math.max(1, POINT_SHARE * more * length);
        for (int v = base; v <= tip; v++) {
            int shade = laid(v);
            int[] from = span(shade);
            if (from == null)
                continue;
            int rows = from[1] - from[0] + 1, low, want;
            if (profiled) {
                // A tapered blade loses a row from both edges at once, at even spaces, down to a needle one row wide.
                int half = shape == Shape.LEAF ? leaf(broad, tip - v, length)
                        : Math.clamp((int) Math.floor(1 + broad * ((tip - v) / (float) length - TAPER_NEEDLE) / (1 - TAPER_NEEDLE)), 0, broad);
                want = 2 * half + 1;
                low = AXIS - half;
                // The shades of the broadest part all the way, so its groove or ridge runs unbroken to the point.
                shade = broadest;
                from = span(shade);
                rows = from[1] - from[0] + 1;
            } else {
                int grown = Math.max(Math.min(more, slim - rows), 1 - rows);
                want = rows + grown;
                int right = Integer.signum(grown) * ((Math.abs(grown) + 1) / 2);
                // Shortened, it leans off the haft's line by as much less, or a swept tip would stand straight up.
                float lean = ((from[0] + from[1]) / 2f - AXIS) * (1 - (tip - base) / (float) (last - base));
                low = from[0] - (grown - right) - Math.round(lean);
                if (more > 0) {
                    // The point is cut from both edges alike.
                    float most = blunt + (tip - v) * Math.max(0, (headed ? widest : body) + more - blunt) / point;
                    int cut = Math.min((want - 1) / 2, Math.max(0, Math.round((want - most) / 2)));
                    if (tip - v < point) {
                        want -= 2 * cut;
                        low += cut;
                    }
                }
            }
            int bend = curved ? Math.round(BEND * (v - base) * (v - base)) : 0;
            for (int i = 0; i < want; i++) {
                int s = low + i - bend;
                if (((s ^ v) & 1) != 0)
                    continue;
                Source source = want == 1 ? brightest(shade, from) : nearest(shade, from[0] + (2 * i + 1) * rows / (2 * want));
                if (source != null)
                    out.put(new At((s + v) / 2, (s - v) / 2), source);
            }
        }
        // Where the widening steps in as the blade itself steps out, the edge dips for a texel or two: filled, so it runs straight.
        if (more > 0 && !profiled)
            for (At at : List.copyOf(out.keySet()))
                for (int gap = NOTCH; gap >= 1; gap--) {
                    if (!out.containsKey(new At(at.x() + gap + 1, at.y() - gap - 1)))
                        continue;
                    for (int i = 1; i <= gap; i++)
                        out.putIfAbsent(new At(at.x() + i, at.y() - i), out.get(at));
                }
        // What stands off the blade (a flame, a barb) is all outline: it moves out with the side it is on.
        drawn.forEach((at, source) -> {
            int v = at.x() - at.y(), s = at.x() + at.y();
            int[] from = v < base || v > tip ? null : span(v);
            if (from == null || profiled || tip != last ||s >= from[0] - 1 && s <= from[1] + 1)
                return;
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    if (inside(new At(at.x() + dx, at.y() + dy)))
                        return;
            int grown = Math.max(0, more), right = (grown + 1) / 2;
            int move = (s < from[0] ? -(grown - right) : right) - (curved ? Math.round(BEND * (v - base) * (v - base)) : 0);
            // Whole texels only: an odd row goes half a step back down the blade.
            int half = Math.floorDiv(move, 2);
            out.putIfAbsent(new At(at.x() + half, at.y() + move - half), source);
        });
    }

    /** The metal at a row, from {@code v} or the texel beside it, else the closest there is. */
    private Source nearest(int v, int s) {
        Source best = null;
        int least = Integer.MAX_VALUE;
        for (int dv = -3; dv <= 3; dv++)
            for (int ds = -3; ds <= 3; ds++) {
                int av = v + dv, as = s + ds;
                if (((av ^ as) & 1) != 0)
                    continue;
                At at = new At((as + av) / 2, (as - av) / 2);
                int off = 8 * Math.abs(ds) + 2 * Math.abs(dv) + (dv > 0 ? 1 : 0);
                if (off < least && drawn.containsKey(at) && inside(at)) {
                    least = off;
                    best = drawn.get(at);
                }
            }
        return best;
    }

    /** The brightest metal across the blade about {@code v}: what a blade one row wide shows. */
    private Source brightest(int v, int[] rows) {
        Source best = null;
        for (int s = rows[0]; s <= rows[1]; s++) {
            Source at = nearest(v, s);
            if (at != null && (best == null || at.lum() > best.lum()))
                best = at;
        }
        return best;
    }

    /** Draws the outline about the metal: the light one on the up-left, the dark one on the down-right, each from the nearest there is in the sprite. */
    private void outline() {
        Map<At, Boolean> edge = new HashMap<>();
        for (At at : List.copyOf(out.keySet())) {
            edge.merge(new At(at.x() - 1, at.y()), true, Boolean::logicalAnd);
            edge.merge(new At(at.x(), at.y() - 1), true, Boolean::logicalAnd);
            edge.merge(new At(at.x() + 1, at.y()), false, Boolean::logicalAnd);
            edge.merge(new At(at.x(), at.y() + 1), false, Boolean::logicalAnd);
        }
        edge.forEach((at, light) -> {
            if (out.containsKey(at))
                return;
            Source best = null;
            int least = Integer.MAX_VALUE;
            for (Map.Entry<At, Source> e : drawn.entrySet()) {
                At from = e.getKey();
                At in = light ? new At(from.x() + 1, from.y()) : new At(from.x() - 1, from.y());
                At by = light ? new At(from.x(), from.y() + 1) : new At(from.x(), from.y() - 1);
                boolean lit = drawn.containsKey(in) && inside(in) || drawn.containsKey(by) && inside(by);
                if (inside(from) || !lit)
                    continue;
                // Ties go by place, as the map has no order of its own.
                int off = 1000 * Math.abs(from.x() - from.y() - laid(at.x() - at.y())) + 10 * Math.abs(from.x() + from.y() - at.x() - at.y()) + from.x() - from.y() + 50;
                if (off < least) {
                    least = off;
                    best = e.getValue();
                }
            }
            if (best != null)
                out.put(at, best);
        });
    }
}

// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

/**
 * The "fix the design" game a proven prototype is written up with: a falling-pair puzzle on its drawing. Bodges (tape, wire, crooked plates) sit on
 * the sheet and proper fixes fall in pairs; {@link #GROUP} or more of one kind that touch clear, in any shape, bodges among them. One object is one
 * play, shared by the screen and the server ({@code EngineeringGames}): everything random comes from the session seed, and a play is replayed from
 * its samples.
 *
 * <p>Each fix behaves as what it is once it lands. A bolt drops onto whatever is under it. Solder runs sideways into the nearest gap and sets there. A
 * weld holds onto anything held that it touches, so it can hang over a gap; a slimeball does too, counts as every kind it touches, and pulls the bodges beside it
 * off when it clears.
 *
 * <p>The prototype sets the sheet ({@link Params}): each of its parts is an area of the drawing with bodges of its own, the strongest parts have theirs
 * riveted down (a riveted bodge is loosened by its first clear and goes with its second); heavy stock falls quicker; tough stock leaves longer to slide
 * a landed pair. Its test notes ({@link Prototype#notes()}) add slimeballs, a second {@link #rattle test run} and a longer look ahead. Pace and look
 * ahead are the screen's: the server replays places, not times.
 *
 * <p>A sample is one pair's resting place, {@code (turn * H + y) * W + x}, or {@link #RATTLE} for a test run. The server takes only places a falling
 * pair can reach.
 */
public final class DesignFix {

    /** The sheet. A pair comes in on row {@link #SPAWN_Y}, so there is room above it to turn. */
    public static final int W = 8, H = 14, SPAWN_X = 3, SPAWN_Y = 1;
    /** How many alike must touch to clear, and the kinds: tape and bolts, wire and solder, plates and welds; and the slimeball, which is any of them. */
    public static final int GROUP = 4, KINDS = 3, SOLDER = 1, WELD = 2, SLIME = 3;
    /** What a cell holds beside its kind: a bodge, one riveted down, a fix, half a falling pair whose other half lies that way, or a fix still running. */
    public static final int BODGE = 1, RIVETED = 2, LOOSE = 3, TO_RIGHT = 4, TO_LEFT = 5, TO_BELOW = 6, TO_ABOVE = 7, RUNNING = 8;
    /** The sample of a test run. */
    public static final int RATTLE = W * H * 4;
    /** Cells a landed pair's solder may run, and everything loose in a test run, before it sets where it is. */
    private static final int FLOW = 24, RATTLE_FLOW = 400;
    public static final int PLAYING = 0, FIXED = 1, PILED_UP = 2, RAN_OUT = 3;

    /** What the prototype makes of the sheet: the strength of each distinct part, its stock's mean toughness and weight (hundredths), and its test notes. */
    public record Params(java.util.List<Integer> strong, int tough, int heavy, int notes) {

        public String encode() {
            StringBuilder out = new StringBuilder().append(tough).append(',').append(heavy).append(',').append(notes);
            strong.forEach(s -> out.append(',').append(s));
            return out.toString();
        }

        /** The figures of a data string, or null when it is not one. */
        public static Params decode(String data) {
            String[] row = data.split(",");
            if (row.length < 4 || row.length > 3 + ModularTuning.DESIGN_MAX_PARTS)
                return null;
            try {
                java.util.List<Integer> strong = new java.util.ArrayList<>();
                for (int i = 3; i < row.length; i++)
                    strong.add(clamp(Integer.parseInt(row[i]), 0, 100));
                return new Params(java.util.List.copyOf(strong), clamp(Integer.parseInt(row[0]), 0, 100), clamp(Integer.parseInt(row[1]), 0, 100),
                        clamp(Integer.parseInt(row[2]), 0, Prototype.MAX_NOTES));
            } catch (NumberFormatException e) {
                return null;
            }
        }

        public int parts() {
            return strong.size();
        }

        /** Slimeballs among the fixes: the first and third notes. */
        public int slimeballs() {
            return notes >= 3 ? 2 : notes >= 1 ? 1 : 0;
        }

        /** Test runs to use: one, and one more for the second note. */
        public int rattles() {
            return notes >= 2 ? 2 : 1;
        }

        /** Pairs shown ahead: one, or three with the fourth note. */
        public int ahead() {
            return notes >= Prototype.MAX_NOTES ? 3 : 1;
        }

        public int bodges() {
            return ModularTuning.DESIGN_BASE_BODGES + parts();
        }

        /** How many of the bodges are riveted down. */
        public int riveted() {
            return Math.round(bodges() * ModularTuning.DESIGN_RIVETED_SHARE * strong.stream().mapToInt(Integer::intValue).sum() / (100f * parts()));
        }

        /** How many pairs of fixes there are to use. */
        public int pairs() {
            return Math.min(ModularTuning.DESIGN_MAX_PAIRS, ModularTuning.DESIGN_BASE_PAIRS + ModularTuning.DESIGN_PAIRS_PER_BODGE * bodges());
        }

        /** Ticks a pair takes to fall one row, after {@code used} pairs. */
        public int fallTicks(int used) {
            int slow = Math.round(lerp(ModularTuning.DESIGN_FALL_LIGHT, ModularTuning.DESIGN_FALL_HEAVY, heavy / 100f));
            return Math.max(ModularTuning.DESIGN_FALL_LEAST, slow - used / ModularTuning.DESIGN_QUICKEN_PAIRS);
        }

        /** Ticks a landed pair can still be slid before it sets. */
        public int slideTicks() {
            return Math.round(lerp(ModularTuning.DESIGN_SLIDE_BRITTLE, ModularTuning.DESIGN_SLIDE_TOUGH, tough / 100f));
        }
    }

    public final Params params;
    private final long seed;
    /** Each cell row by row: 0, or {@code 1 + kind + what * 8}. */
    private final byte[] cells = new byte[W * H];
    private final boolean[] hit = new boolean[W * H];
    /** The bodges that were riveted down and have come loose. */
    private final boolean[] loose = new boolean[W * H];
    /** Which part's area each cell is in, or -1 for the blank sheet above them; and the bodges left in each. */
    private final byte[] area = new byte[W * H];
    private final int[] partLeft;
    /** Bodges left of each kind. */
    public final int[] left = new int[KINDS];
    /** Where the halves of the last pair set are now. */
    private final int[] pair = new int[2];
    private int used, runs, chains, rattles, flow, state = PLAYING;
    // working arrays, so a step allocates nothing
    private final byte[] keep = new byte[W * H];
    private final boolean[] held = new boolean[W * H], seen = new boolean[W * H];
    private final int[] queue = new int[W * H];

    public DesignFix(Params params, long seed) {
        this.params = params;
        this.seed = seed;
        int bodges = params.bodges(), parts = params.parts(), top = H - Math.min(H - SPAWN_Y - 4, ModularTuning.DESIGN_BASE_ROWS + bodges / 3);
        partLeft = new int[parts];
        java.util.Arrays.fill(area, (byte) -1);
        split(0, top, W, H - top, 0, parts);
        int[] spots = new int[(H - top) * W];
        for (int i = 0; i < spots.length; i++)
            spots[i] = top * W + i;
        for (int i = spots.length - 1; i > 0; i--) {
            int j = roll(100 + i, i + 1), t = spots[i];
            spots[i] = spots[j];
            spots[j] = t;
        }
        for (int i = 0; i < bodges; i++)
            for (int k = 0; k < KINDS && !bodge(spots, i % parts, (i + k) % KINDS); k++) {
                // the next kind, where this one would touch its own
            }
        // the strongest parts have theirs riveted down
        java.util.List<Integer> order = new java.util.ArrayList<>();
        for (int i = 0; i < parts; i++)
            order.add(i);
        order.sort(java.util.Comparator.comparingInt(i -> -params.strong().get(i)));
        int rivets = params.riveted();
        for (int part : order)
            for (int spot : spots)
                if (rivets > 0 && area[spot] == part && cells[spot] != 0) {
                    cells[spot] = cell((cells[spot] & 7) - 1, RIVETED);
                    rivets--;
                }
    }

    /** Cuts a stretch of the sheet into areas for {@code count} parts from {@code first}. */
    private void split(int x, int y, int w, int h, int first, int count) {
        if (count == 1) {
            for (int cy = y; cy < y + h; cy++)
                for (int cx = x; cx < x + w; cx++)
                    area[cy * W + cx] = (byte) first;
            return;
        }
        int a = (count + 1) / 2;
        if (w >= h) {
            int to = Math.round((float) w * a / count);
            split(x, y, to, h, first, a);
            split(x + to, y, w - to, h, first + a, count - a);
        } else {
            int to = Math.round((float) h * a / count);
            split(x, y, w, to, first, a);
            split(x, y + to, w, h - to, first + a, count - a);
        }
    }

    /** Puts a bodge in a part's area, where none of its kind touches it. */
    private boolean bodge(int[] spots, int part, int kind) {
        for (int spot : spots) {
            int x = spot % W, y = spot / W;
            if (area[spot] != part || cells[spot] != 0 || x > 0 && kind(x - 1, y) == kind || x < W - 1 && kind(x + 1, y) == kind
                    || y > 0 && kind(x, y - 1) == kind || y < H - 1 && kind(x, y + 1) == kind)
                continue;
            cells[spot] = cell(kind, BODGE);
            left[kind]++;
            partLeft[part]++;
            return true;
        }
        return false;
    }

    /** The part whose area a cell is in, or -1. */
    public int part(int x, int y) {
        return area[y * W + x];
    }

    /** Whether every bodge of a part is fixed, so its drawing is inked in. */
    public boolean inked(int part) {
        return partLeft[part] == 0;
    }

    public int inkedParts() {
        int n = 0;
        for (int l : partLeft)
            n += l == 0 ? 1 : 0;
        return n;
    }

    /** The row the pile reaches up to. */
    public int top() {
        int i = 0;
        while (i < cells.length && cells[i] == 0)
            i++;
        return i / W;
    }

    public int rattlesLeft() {
        return params.rattles() - rattles;
    }

    private static byte cell(int kind, int what) {
        return (byte) (1 + kind + what * 8);
    }

    /** The kind in a cell, or -1 for an empty one. */
    public int kind(int x, int y) {
        int c = cells[y * W + x];
        return c == 0 ? -1 : (c & 7) - 1;
    }

    /** What a cell holds ({@link #BODGE} and the rest), or 0 for an empty one. */
    public int what(int x, int y) {
        int what = cells[y * W + x] >> 3;
        return what == RUNNING ? LOOSE : what;
    }

    public int state() {
        return state;
    }

    public int bodgesLeft() {
        return left[0] + left[1] + left[2];
    }

    /** Pairs already set. */
    public int used() {
        return used;
    }

    public int pairsLeft() {
        return params.pairs() - used;
    }

    /** The kind of half {@code half} (0 or 1) of the {@code index}th pair. */
    public int half(int index, int half) {
        for (int ball = 0; ball < params.slimeballs(); ball++)
            if (index == 3 + ball * 9 + roll(50 + ball, 5) && half == roll(60 + ball, 2))
                return SLIME;
        return roll(1000 + index * 2 + half, KINDS);
    }

    /** Where half {@code half} of a pair at {@code x}, {@code y} lies: turn 0 is side by side, and each turn is a quarter clockwise. */
    public static int halfX(int x, int turn, int half) {
        return turn == 0 && half == 1 || turn == 2 && half == 0 ? x + 1 : x;
    }

    public static int halfY(int y, int turn, int half) {
        return turn == 1 && half == 0 || turn == 3 && half == 1 ? y - 1 : y;
    }

    /** Whether a pair fits at a place. */
    public boolean fits(int x, int y, int turn) {
        return free(halfX(x, turn, 0), halfY(y, turn, 0)) && free(halfX(x, turn, 1), halfY(y, turn, 1));
    }

    private boolean free(int x, int y) {
        return x >= 0 && x < W && y >= 0 && y < H && cells[y * W + x] == 0;
    }

    /** The place a pair at {@code x}, {@code y} is in after a quarter turn ({@code by} 1 clockwise, 3 back), as a sample, or -1 when there is no room. */
    public int turned(int x, int y, int turn, int by) {
        int to = turn + by & 3;
        if (fits(x, y, to))
            return place(x, y, to);
        // against a wall on its right, a pair lying down moves over
        return (to & 1) == 0 && fits(x - 1, y, to) ? place(x - 1, y, to) : -1;
    }

    public static int place(int x, int y, int turn) {
        return (turn * H + y) * W + x;
    }

    public static int placeX(int place) {
        return place % W;
    }

    public static int placeY(int place) {
        return place / W % H;
    }

    public static int placeTurn(int place) {
        return place / (W * H);
    }

    /** Whether the falling pair can come to {@code place} and rest there. */
    private boolean reachable(int place) {
        int x0 = placeX(place), y0 = placeY(place), t0 = placeTurn(place);
        if (!fits(x0, y0, t0) || fits(x0, y0 + 1, t0))
            return false;
        boolean[] seen = new boolean[W * H * 4];
        int[] queue = new int[seen.length];
        int head = 0, tail = 0;
        queue[tail++] = place(SPAWN_X, SPAWN_Y, 0);
        seen[queue[0]] = true;
        while (head < tail) {
            int at = queue[head++];
            if (at == place)
                return true;
            int x = placeX(at), y = placeY(at), t = placeTurn(at);
            for (int move = 0; move < 5; move++) {
                int to = switch (move) {
                    case 0 -> fits(x - 1, y, t) ? place(x - 1, y, t) : -1;
                    case 1 -> fits(x + 1, y, t) ? place(x + 1, y, t) : -1;
                    case 2 -> fits(x, y + 1, t) ? place(x, y + 1, t) : -1;
                    case 3 -> turned(x, y, t, 1);
                    default -> turned(x, y, t, 3);
                };
                if (to >= 0 && !seen[to]) {
                    seen[to] = true;
                    queue[tail++] = to;
                }
            }
        }
        return false;
    }

    /** Sets the pair in play at a place it fits. The caller then runs {@link #fall}, {@link #mark} and {@link #clear} until nothing moves, and {@link #settle}. */
    public void set(int place) {
        lay(place);
        used++;
        runs = 0;
    }

    /** A landed pair comes apart: each half is a fix of its own, and solder starts to run. */
    private void lay(int place) {
        int x = placeX(place), y = placeY(place), t = placeTurn(place);
        for (int h = 0; h < 2; h++) {
            int kind = half(used, h);
            pair[h] = halfY(y, t, h) * W + halfX(x, t, h);
            cells[pair[h]] = cell(kind, kind == SOLDER ? RUNNING : LOOSE);
        }
        flow = FLOW;
    }

    /** Where the last pair's half {@code half} is, as {@code y * W + x}. */
    public int pairAt(int half) {
        return pair[half];
    }

    /** Where the halves of the pair in play would end up if set at {@code place}, into {@code out} as {@code y * W + x}. Changes nothing. */
    public void preview(int place, int[] out) {
        System.arraycopy(cells, 0, keep, 0, cells.length);
        int a = pair[0], b = pair[1], f = flow;
        lay(place);
        while (fall()) {
            // to rest
        }
        out[0] = pair[0];
        out[1] = pair[1];
        System.arraycopy(keep, 0, cells, 0, cells.length);
        pair[0] = a;
        pair[1] = b;
        flow = f;
    }

    /** The test run: the sheet shakes, welds let go and every fix runs into the gaps. Run {@link #fall} and the rest after it, as after a pair. */
    public boolean rattle() {
        if (state != PLAYING || rattlesLeft() <= 0)
            return false;
        rattles++;
        runs = 0;
        flow = RATTLE_FLOW;
        for (int i = 0; i < cells.length; i++)
            if (cells[i] >> 3 == LOOSE)
                cells[i] = cell((cells[i] & 7) - 1, RUNNING);
        return true;
    }

    /** Finds every touching group of {@link #GROUP} or more alike ({@link #marked}) and returns how many there are. */
    public int mark() {
        java.util.Arrays.fill(hit, false);
        int groups = 0;
        for (int kind = 0; kind < KINDS; kind++) {
            java.util.Arrays.fill(seen, false);
            for (int i = 0; i < cells.length; i++) {
                if (seen[i] || (cells[i] & 7) != kind + 1)
                    continue;
                int size = group(i, kind);
                if (size < GROUP)
                    continue;
                groups++;
                for (int k = 0; k < size; k++)
                    hit[queue[k]] = true;
            }
        }
        return groups;
    }

    /** Gathers the group a cell is in into {@link #queue} and returns its size. */
    private int group(int from, int kind) {
        int size = 0;
        queue[size++] = from;
        seen[from] = true;
        for (int head = 0; head < size; head++) {
            int i = queue[head];
            for (int side = 0; side < 4; side++) {
                int j = beside(i, side);
                if (j >= 0 && !seen[j] && cells[j] != 0 && ((cells[j] & 7) == kind + 1 || (cells[j] & 7) == SLIME + 1)) {
                    seen[j] = true;
                    queue[size++] = j;
                }
            }
        }
        return size;
    }

    /** The cell left, right, above or below, or -1 off the sheet. */
    private static int beside(int i, int side) {
        return switch (side) {
            case 0 -> i % W > 0 ? i - 1 : -1;
            case 1 -> i % W < W - 1 ? i + 1 : -1;
            case 2 -> i - W;
            default -> i + W < W * H ? i + W : -1;
        };
    }

    public boolean marked(int x, int y) {
        return hit[y * W + x];
    }

    /** Clears the marked cells: fixes and bodges go, a riveted bodge comes loose and stays. A slimeball pulls
     * off every bodge it touches as it goes, rivets and all. {@code groups} is what {@link #mark} returned. */
    public void clear(int groups) {
        chains += runs == 0 ? groups - 1 : groups;
        runs += groups;
        java.util.Arrays.fill(seen, false);
        for (int i = 0; i < cells.length; i++)
            if (hit[i] && (cells[i] & 7) == SLIME + 1)
                for (int side = 0; side < 4; side++) {
                    int j = beside(i, side), what = j < 0 ? 0 : cells[j] >> 3;
                    if (what == BODGE || what == RIVETED) {
                        cells[j] = cell((cells[j] & 7) - 1, BODGE);
                        seen[j] = true;
                    }
                }
        for (int i = 0; i < cells.length; i++) {
            if (!hit[i] && !seen[i])
                continue;
            int kind = (cells[i] & 7) - 1, what = cells[i] >> 3;
            if (what == RIVETED) {
                cells[i] = cell(kind, BODGE);
                loose[i] = true;
                continue;
            }
            if (what == BODGE) {
                left[kind]--;
                partLeft[area[i]]--;
                loose[i] = false;
            }
            cells[i] = 0;
        }
    }

    /** Moves every fix that is not held one cell: down, or along for one still running to a gap. Whether anything moved. */
    public boolean fall() {
        hold();
        java.util.Arrays.fill(seen, false);
        boolean moved = false;
        for (int i = cells.length - 1; i >= 0; i--) {
            if (cells[i] >> 3 < LOOSE || seen[i])
                continue;
            if (!held[i]) {
                if (cells[i + W] == 0) {
                    move(i, i + W);
                    moved = true;
                }
            } else if (cells[i] >> 3 == RUNNING) {
                int way = flow > 0 ? gap(i) : 0;
                if (way == 0)
                    cells[i] = cell((cells[i] & 7) - 1, LOOSE);
                else {
                    flow--;
                    move(i, i + way);
                    moved = true;
                }
            }
        }
        return moved;
    }

    /** Works out what is held up: bodges, anything on the floor or on something held, and a set weld or slimeball touching something held. */
    private void hold() {
        for (int i = 0; i < cells.length; i++)
            held[i] = cells[i] != 0 && cells[i] >> 3 < LOOSE;
        for (boolean more = true; more;) {
            more = false;
            for (int i = cells.length - 1; i >= 0; i--)
                if (cells[i] != 0 && !held[i] && (i + W >= cells.length || held[i + W] || grips(i))) {
                    held[i] = true;
                    more = true;
                }
        }
    }

    private boolean grips(int i) {
        if (cells[i] >> 3 != LOOSE || (cells[i] & 7) - 1 < WELD)
            return false;
        for (int side = 0; side < 4; side++) {
            int j = beside(i, side);
            if (j >= 0 && held[j])
                return true;
        }
        return false;
    }

    /** Whether a fix hangs by its grip, with nothing under it. */
    public boolean hangs(int x, int y) {
        int i = y * W + x;
        return y < H - 1 && cells[i + W] == 0 && cells[i] >> 3 == LOOSE && (cells[i] & 7) - 1 >= WELD;
    }

    /** Which way along its row the nearest gap in the row below is that a running fix can get to: -1, 1, or 0 for none. */
    private int gap(int i) {
        int x = i % W;
        if (i + W >= cells.length)
            return 0;
        boolean left = true, right = true;
        for (int d = 1; d < W; d++) {
            left &= x - d >= 0 && cells[i - d] == 0;
            right &= x + d < W && cells[i + d] == 0;
            if (left && cells[i - d + W] == 0)
                return -1;
            if (right && cells[i + d + W] == 0)
                return 1;
        }
        return 0;
    }

    private void move(int from, int to) {
        cells[to] = cells[from];
        cells[from] = 0;
        seen[to] = true;
        for (int h = 0; h < 2; h++)
            if (pair[h] == from) {
                pair[h] = to;
                break;
            }
    }

    /** Nothing moves any more: whether the play goes on, and with what. */
    public int settle() {
        if (bodgesLeft() == 0)
            state = FIXED;
        else if (pairsLeft() <= 0)
            state = RAN_OUT;
        else if (!fits(SPAWN_X, SPAWN_Y, 0))
            state = PILED_UP;
        return state;
    }

    /** The whole of one sample at once, as the server plays it. False when it cannot be played. */
    public boolean play(int sample) {
        if (sample == RATTLE) {
            if (!rattle())
                return false;
        } else {
            if (state != PLAYING || sample < 0 || sample > RATTLE || !reachable(sample))
                return false;
            set(sample);
        }
        while (true) {
            while (fall()) {
                // one cell at a time, as the screen shows it
            }
            int groups = mark();
            if (groups == 0)
                break;
            clear(groups);
        }
        settle();
        return true;
    }

    /** 0 to 1: the share of the bodges cleared (a riveted one that only came loose is half), and a little for each group beyond a pair's first. */
    public float score() {
        float done = params.bodges() - bodgesLeft();
        for (boolean half : loose)
            done += half ? 0.5f : 0f;
        float extra = Math.min(ModularTuning.DESIGN_CHAIN_SHARE, chains * ModularTuning.DESIGN_CHAIN_SCORE);
        return done / params.bodges() * (1f - ModularTuning.DESIGN_CHAIN_SHARE + extra);
    }

    /** The score of the samples of a play, or -1 when they cannot belong to it. A play may stop early; it may not go on past its end. */
    public static float grade(long seed, String data, float[] samples) {
        DesignFix game = replay(seed, data, samples);
        return game == null ? -1f : game.score();
    }

    /** Whether the samples of a play cleared every bodge off the drawing. */
    public static boolean cleared(long seed, String data, float[] samples) {
        DesignFix game = replay(seed, data, samples);
        return game != null && game.bodgesLeft() == 0;
    }

    /** The samples played again from the start, or null when they cannot belong to the play. */
    private static DesignFix replay(long seed, String data, float[] samples) {
        Params params = Params.decode(data);
        if (params == null)
            return null;
        DesignFix game = new DesignFix(params, seed);
        for (float sample : samples)
            if (sample != Math.round(sample) || !game.play(Math.round(sample)))
                return null;
        return game;
    }

    private static int clamp(int v, int least, int most) {
        return Math.max(least, Math.min(most, v));
    }

    private static float lerp(float a, float b, float u) {
        return a + (b - a) * u;
    }

    private int roll(int salt, int bound) {
        return (int) Math.floorMod(mix(seed, salt), (long) bound);
    }

    /** SplitMix64 of the seed and a salt, so each question of one seed gets its own answer. */
    private static long mix(long seed, int salt) {
        long z = seed + salt * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}

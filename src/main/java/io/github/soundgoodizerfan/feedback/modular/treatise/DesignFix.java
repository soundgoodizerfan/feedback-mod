// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.modular.treatise;

import io.github.soundgoodizerfan.feedback.modular.bake.ModularTuning;

/**
 * The "fix the design" game a proven prototype is written up with: a falling-pair puzzle on a drawing sheet. Bodges (tape, wire, crooked plates)
 * sit on the sheet and proper fixes (bolts, solder, welds) fall in pairs; {@link #RUN} or more of one kind in a row or column clear, bodges among
 * them. One object is one play, shared by the screen and the server ({@code EngineeringGames}): everything random comes from the session seed, and a
 * play is replayed from where each pair came to rest.
 *
 * <p>The prototype sets the sheet through the session's data ({@link Params}): more parts, more bodges; strong stock, more of them riveted down (a
 * riveted bodge is loosened by its first clear and goes with its second); heavy stock, a quicker fall; tough stock, longer to slide a pair that has
 * landed. The last two are only the screen's pace: the server replays places, not times.
 *
 * <p>A sample is one pair's resting place: {@code (turn * H + y) * W + x}. The server takes only places a falling pair can reach.
 */
public final class DesignFix {

    /** The sheet. A pair comes in on row {@link #SPAWN_Y}, so there is room above it to turn. */
    public static final int W = 8, H = 14, SPAWN_X = 3, SPAWN_Y = 1;
    /** How many alike in a line clear, and the kinds: tape and bolts, wire and solder, plates and welds. */
    public static final int RUN = 4, KINDS = 3;
    /** What a cell holds beside its kind: a bodge, one riveted down, a fix on its own, or half a pair whose other half lies that way. */
    public static final int BODGE = 1, RIVETED = 2, LOOSE = 3, TO_RIGHT = 4, TO_LEFT = 5, TO_BELOW = 6, TO_ABOVE = 7;
    public static final int PLAYING = 0, FIXED = 1, PILED_UP = 2, RAN_OUT = 3;

    /** What the prototype makes of the sheet: how many distinct parts it has, and its stock's mean strength, toughness and weight in hundredths. */
    public record Params(int parts, int strong, int tough, int heavy) {

        public String encode() {
            return parts + "," + strong + "," + tough + "," + heavy;
        }

        /** The figures of a data string, or null when it is not one. */
        public static Params decode(String data) {
            String[] row = data.split(",");
            if (row.length != 4)
                return null;
            try {
                return new Params(clamp(Integer.parseInt(row[0]), 1, ModularTuning.DESIGN_MAX_PARTS), clamp(Integer.parseInt(row[1]), 0, 100),
                        clamp(Integer.parseInt(row[2]), 0, 100), clamp(Integer.parseInt(row[3]), 0, 100));
            } catch (NumberFormatException e) {
                return null;
            }
        }

        public int bodges() {
            return ModularTuning.DESIGN_BASE_BODGES + parts;
        }

        /** How many of the bodges are riveted down. */
        public int riveted() {
            return Math.round(bodges() * ModularTuning.DESIGN_RIVETED_SHARE * strong / 100f);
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
    /** Each cell row by row: 0, or {@code 1 + kind + state * 8}. */
    private final byte[] cells = new byte[W * H];
    private final boolean[] hit = new boolean[W * H];
    /** The bodges that were riveted down and have come loose. */
    private final boolean[] loose = new boolean[W * H];
    /** Bodges left of each kind. */
    public final int[] left = new int[KINDS];
    private int used, runs, chains, state = PLAYING;

    public DesignFix(Params params, long seed) {
        this.params = params;
        this.seed = seed;
        int bodges = params.bodges(), top = H - Math.min(H - SPAWN_Y - 4, ModularTuning.DESIGN_BASE_ROWS + bodges / 3);
        int[] spots = new int[(H - top) * W];
        for (int i = 0; i < spots.length; i++)
            spots[i] = top * W + i;
        for (int i = spots.length - 1; i > 0; i--) {
            int j = roll(100 + i, i + 1), t = spots[i];
            spots[i] = spots[j];
            spots[j] = t;
        }
        for (int i = 0; i < bodges; i++) {
            int kind = i % KINDS;
            for (int spot : spots)
                if (cells[spot] == 0 && !crowds(spot, kind)) {
                    cells[spot] = cell(kind, i < params.riveted() ? RIVETED : BODGE);
                    left[kind]++;
                    break;
                }
        }
    }

    /** Whether a bodge of the same kind lies within two cells in line: a sheet starts with nothing half done. */
    private boolean crowds(int spot, int kind) {
        int x = spot % W, y = spot / W;
        for (int d = -2; d <= 2; d++)
            if (d != 0 && (x + d >= 0 && x + d < W && kind(x + d, y) == kind || y + d >= 0 && y + d < H && kind(x, y + d) == kind))
                return true;
        return false;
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
        return cells[y * W + x] >> 3;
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

    /** Sets the pair in play at a place it fits. The caller then runs {@link #mark}, {@link #clear} and {@link #fall} until nothing moves, and {@link #settle}. */
    public void set(int place) {
        int x = placeX(place), y = placeY(place), t = placeTurn(place);
        int first = (t & 1) == 0 ? t == 0 ? TO_RIGHT : TO_LEFT : t == 1 ? TO_BELOW : TO_ABOVE;
        cells[halfY(y, t, 0) * W + halfX(x, t, 0)] = cell(half(used, 0), first);
        cells[halfY(y, t, 1) * W + halfX(x, t, 1)] = cell(half(used, 1), first ^ 1);
        used++;
        runs = 0;
    }

    /** Finds every line of {@link #RUN} or more alike ({@link #marked}) and returns how many lines there are. */
    public int mark() {
        java.util.Arrays.fill(hit, false);
        int lines = 0;
        for (int y = 0; y < H; y++)
            lines += line(y * W, 1, W);
        for (int x = 0; x < W; x++)
            lines += line(x, W, H);
        return lines;
    }

    private int line(int from, int step, int length) {
        int lines = 0;
        for (int i = 0; i < length;) {
            int kind = cells[from + i * step] & 7, end = i + 1;
            while (end < length && (cells[from + end * step] & 7) == kind)
                end++;
            if (kind != 0 && end - i >= RUN) {
                lines++;
                for (int k = i; k < end; k++)
                    hit[from + k * step] = true;
            }
            i = end;
        }
        return lines;
    }

    public boolean marked(int x, int y) {
        return hit[y * W + x];
    }

    /** Clears the marked cells: fixes and bodges go, a riveted bodge comes loose and stays. {@code lines} is what {@link #mark} returned. */
    public void clear(int lines) {
        chains += runs == 0 ? lines - 1 : lines;
        runs += lines;
        for (int i = 0; i < cells.length; i++) {
            if (!hit[i])
                continue;
            int kind = (cells[i] & 7) - 1, what = cells[i] >> 3;
            if (what == RIVETED) {
                cells[i] = cell(kind, BODGE);
                loose[i] = true;
                continue;
            }
            if (what == BODGE) {
                left[kind]--;
                loose[i] = false;
            }
            int other = what == TO_RIGHT ? i + 1 : what == TO_LEFT ? i - 1 : what == TO_BELOW ? i + W : what == TO_ABOVE ? i - W : -1;
            if (other >= 0 && cells[other] != 0)
                cells[other] = cell((cells[other] & 7) - 1, LOOSE);
            cells[i] = 0;
        }
    }

    /** Lets every fix with nothing under it fall one row (a pair side by side only when both halves can); whether anything did. */
    public boolean fall() {
        boolean moved = false;
        for (int y = H - 2; y >= 0; y--)
            for (int x = 0; x < W; x++) {
                int i = y * W + x, what = cells[i] >> 3;
                if (what < LOOSE || what == TO_LEFT || cells[i + W] != 0 || what == TO_RIGHT && cells[i + 1 + W] != 0)
                    continue;
                drop(i);
                if (what == TO_RIGHT)
                    drop(i + 1);
                moved = true;
            }
        return moved;
    }

    private void drop(int i) {
        cells[i + W] = cells[i];
        cells[i] = 0;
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

    /** The whole of one pair at once, as the server plays it. False when the pair cannot rest there. */
    public boolean play(int place) {
        if (state != PLAYING || place < 0 || place >= W * H * 4 || !reachable(place))
            return false;
        set(place);
        for (int lines = mark(); lines > 0; lines = mark()) {
            clear(lines);
            while (fall()) {
                // one row at a time, as the screen shows it
            }
        }
        settle();
        return true;
    }

    /** 0 to 1: the share of the bodges cleared (a riveted one that only came loose is half), and a little for each line beyond a pair's first. */
    public float score() {
        float done = params.bodges() - bodgesLeft();
        for (boolean half : loose)
            done += half ? 0.5f : 0f;
        float extra = Math.min(ModularTuning.DESIGN_CHAIN_SHARE, chains * ModularTuning.DESIGN_CHAIN_SCORE);
        return done / params.bodges() * (1f - ModularTuning.DESIGN_CHAIN_SHARE + extra);
    }

    /** The score of the samples of a play, or -1 when they cannot belong to it. A play may stop early; it may not go on past its end. */
    public static float grade(long seed, String data, float[] samples) {
        Params params = Params.decode(data);
        if (params == null)
            return -1f;
        DesignFix game = new DesignFix(params, seed);
        for (float sample : samples)
            if (sample != Math.round(sample) || !game.play(Math.round(sample)))
                return -1f;
        return game.score();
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

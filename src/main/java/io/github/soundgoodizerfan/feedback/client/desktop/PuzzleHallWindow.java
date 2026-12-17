// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.computer.ArcadeGame;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Random;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerDataPayload;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Puzzle Hall app, the third Arcade variant: 2048 and a crate-pushing game (Sokoban-like, five hand-set rooms). Played on the client; arrows or
 * W/A/S/D move, and 2048 also takes a mouse swipe. Only a finished game's score goes to the block, which keeps the best (highest 2048 total, most
 * rooms cleared in one run). A game left unfinished is sent when the window closes.
 */
final class PuzzleHallWindow extends DesktopWindow {

    private static final int TOP = 20, FW = 180, FH = 96;
    private static final int N = 4, CELL = FH / N, SWIPE = 14;

    /** The crate rooms: # wall, . goal, $ crate, @ player, * crate on goal, + player on goal. Each is solvable (checked by a breadth-first search when written). */
    private static final String[][] ROOMS = {
            {"#####", "#@$.#", "#####"},
            {"######", "#    #", "# $. #", "# $. #", "#  @ #", "######"},
            {"#######", "#  .  #", "# $$@ #", "#.    #", "#######"},
            {"  ####", "###  ###", "#  $  #", "# #.# #", "# $.$@#", "#  .  #", "#######"},
            {"########", "#  #   #", "# $  $ #", "#@ . . #", "########"}};

    private final ComputerContext ctx;
    private final Random random = new Random();
    private int game;

    // 2048
    private final int[] tile = new int[N * N];
    private int score;
    private boolean twentyOver, twentyWon, swiped;
    private double sx, sy;
    /** Motion: the last slide's tiles (from cell, to cell, value), when it began, and when each cell's tile last merged or appeared. */
    private static final float SLIDE = 4f;
    private final java.util.List<int[]> slides = new java.util.ArrayList<>();
    private float slideAt = -99, spawnDelay;
    private final float[] bornAt = new float[N * N], mergedAt = new float[N * N];

    // crates
    private int room, w, h, cell, px, py;
    private boolean[] wall, goal, floor, crate;
    private boolean roomDone;
    private final Deque<int[]> undo = new ArrayDeque<>();
    /** Motion: the player's and the pushed crate's last move, and the last blocked push (shake). */
    private int ppx, ppy, crateFrom = -1, crateTo = -1, shakeDx, shakeDy;
    private float moveAt = -99, shakeAt = -99, doneAt = -99;

    PuzzleHallWindow(ComputerContext ctx) {
        super(50, 8, 200, 158, 200, 158, false);
        this.ctx = ctx;
        newTwenty();
        loadRoom(0);
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.puzzlehall");
    }

    @Override
    public Glyph glyph() {
        return Glyph.GAME;
    }

    @Override
    protected void build(GuiSkin skin) {
        add(GuiStyle.tabs(skin, 0, 0, 110, 14, List.of(Component.translatable("gui.feedback.computer.twenty48"), Component.translatable("gui.feedback.computer.crates")),
                () -> game, i -> game = i), 0, 0);
        add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.new_game"), b -> {
            if (game == 0) {
                sendTwenty();
                newTwenty();
            } else
                loadRoom(room);
        }, 0, 0, 44, 14), 116, 0);
    }

    @Override
    protected void closed() {
        sendTwenty();
    }

    // --- 2048 -------------------------------------------------------------------------------

    private void newTwenty() {
        java.util.Arrays.fill(tile, 0);
        score = 0;
        twentyOver = twentyWon = false;
        slides.clear();
        slideAt = -99;
        java.util.Arrays.fill(bornAt, -99f);
        java.util.Arrays.fill(mergedAt, -99f);
        spawn();
        spawn();
    }

    private void spawn() {
        int empty = 0;
        for (int t : tile)
            if (t == 0)
                empty++;
        if (empty == 0)
            return;
        int pick = random.nextInt(empty);
        for (int i = 0; i < tile.length; i++)
            if (tile[i] == 0 && pick-- == 0) {
                tile[i] = random.nextInt(10) == 0 ? 4 : 2;
                bornAt[i] = age + spawnDelay;
                return;
            }
    }

    /** Slides every line towards {@code (dx, dy)}, merging equal neighbours once; spawns a tile when anything moved. */
    private void slide(int dx, int dy) {
        boolean moved = false;
        slides.clear();
        for (int line = 0; line < N; line++) {
            int[] cells = new int[N], from = new int[N];
            int count = 0;
            for (int k = 0; k < N; k++) {
                int i = index(line, k, dx, dy);
                if (tile[i] != 0) {
                    from[count] = i;
                    cells[count++] = tile[i];
                }
            }
            int[] out = new int[N];
            int o = 0;
            for (int k = 0; k < count; k++) {
                int to = index(line, o, dx, dy);
                slides.add(new int[] { from[k], to, cells[k] });
                if (k + 1 < count && cells[k] == cells[k + 1]) {
                    out[o++] = cells[k] * 2;
                    score += cells[k] * 2;
                    if (cells[k] * 2 == 2048)
                        twentyWon = true;
                    slides.add(new int[] { from[k + 1], to, cells[k + 1] });
                    mergedAt[to] = age + SLIDE;
                    k++;
                } else
                    out[o++] = cells[k];
            }
            for (int k = 0; k < N; k++) {
                int i = index(line, k, dx, dy);
                if (tile[i] != out[k]) {
                    tile[i] = out[k];
                    moved = true;
                }
            }
        }
        if (moved) {
            slideAt = age;
            spawnDelay = SLIDE + 1;
            spawn();
            spawnDelay = 0;
            if (!anyMove()) {
                twentyOver = true;
                sendTwenty();
            }
        }
    }

    /** Cell {@code k} of line {@code line}, counted from the wall the tiles slide towards. */
    private static int index(int line, int k, int dx, int dy) {
        if (dx != 0)
            return line * N + (dx < 0 ? k : N - 1 - k);
        return (dy < 0 ? k : N - 1 - k) * N + line;
    }

    private boolean anyMove() {
        for (int y = 0; y < N; y++)
            for (int x = 0; x < N; x++) {
                int t = tile[y * N + x];
                if (t == 0 || x + 1 < N && tile[y * N + x + 1] == t || y + 1 < N && tile[(y + 1) * N + x] == t)
                    return true;
            }
        return false;
    }

    private void sendTwenty() {
        send(ComputerDataPayload.TWENTY48, score, ctx.computer() == null ? 0 : ctx.computer().best(ArcadeGame.TWENTY48));
    }

    // --- crates -----------------------------------------------------------------------------

    private void loadRoom(int n) {
        room = n;
        String[] rows = ROOMS[n];
        h = rows.length;
        w = 0;
        for (String r : rows)
            w = Math.max(w, r.length());
        wall = new boolean[w * h];
        goal = new boolean[w * h];
        crate = new boolean[w * h];
        floor = new boolean[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < rows[y].length(); x++) {
                char c = rows[y].charAt(x);
                int i = y * w + x;
                wall[i] = c == '#';
                goal[i] = c == '.' || c == '*' || c == '+';
                crate[i] = c == '$' || c == '*';
                if (c == '@' || c == '+') {
                    px = x;
                    py = y;
                }
            }
        // the floor is what the player can reach ignoring crates; the blank outside a room stays blank
        Deque<Integer> queue = new ArrayDeque<>();
        floor[py * w + px] = true;
        queue.add(py * w + px);
        while (!queue.isEmpty()) {
            int i = queue.poll(), x = i % w, y = i / w;
            for (int[] d : new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } }) {
                int nx = x + d[0], ny = y + d[1];
                if (nx < 0 || ny < 0 || nx >= w || ny >= h || wall[ny * w + nx] || floor[ny * w + nx])
                    continue;
                floor[ny * w + nx] = true;
                queue.add(ny * w + nx);
            }
        }
        cell = Math.max(6, Math.min(16, Math.min(FW / w, FH / h)));
        undo.clear();
        roomDone = false;
        ppx = px;
        ppy = py;
        crateFrom = crateTo = -1;
        moveAt = shakeAt = doneAt = -99;
    }

    private void step(int dx, int dy) {
        if (roomDone)
            return;
        int nx = px + dx, ny = py + dy;
        if (nx < 0 || ny < 0 || nx >= w || ny >= h || wall[ny * w + nx]) {
            bump(dx, dy);
            return;
        }
        int n = ny * w + nx;
        crateFrom = crateTo = -1;
        if (crate[n]) {
            int bx = nx + dx, by = ny + dy;
            if (bx < 0 || by < 0 || bx >= w || by >= h || wall[by * w + bx] || crate[by * w + bx]) {
                bump(dx, dy);
                return;
            }
            crateFrom = n;
            crateTo = by * w + bx;
            undo.push(snapshot());
            crate[n] = false;
            crate[by * w + bx] = true;
        } else
            undo.push(snapshot());
        ppx = px;
        ppy = py;
        moveAt = age;
        px = nx;
        py = ny;
        for (int i = 0; i < crate.length; i++)
            if (crate[i] && !goal[i])
                return;
        roomDone = true;
        doneAt = age;
        send(ComputerDataPayload.CRATES, room + 1, ctx.computer() == null ? 0 : ctx.computer().best(ArcadeGame.CRATES));
    }

    /** A blocked step nudges the player towards the obstacle and back. */
    private void bump(int dx, int dy) {
        shakeAt = age;
        shakeDx = dx;
        shakeDy = dy;
    }

    private int[] snapshot() {
        int[] s = new int[2 + w * h];
        s[0] = px;
        s[1] = py;
        for (int i = 0; i < crate.length; i++)
            s[2 + i] = crate[i] ? 1 : 0;
        return s;
    }

    private void back() {
        if (undo.isEmpty() || roomDone)
            return;
        int[] s = undo.pop();
        px = ppx = s[0];
        py = ppy = s[1];
        crateFrom = crateTo = -1;
        moveAt = -99;
        for (int i = 0; i < crate.length; i++)
            crate[i] = s[2 + i] == 1;
    }

    private void nextRoom() {
        if (room + 1 < ROOMS.length)
            loadRoom(room + 1);
        else
            loadRoom(0);
    }

    // --- shared -----------------------------------------------------------------------------

    private void send(int kind, int value, int best) {
        if (value > 0 && ctx.computer() != null && value > best)
            PacketDistributor.sendToServer(new ComputerDataPayload(ctx.menu().getPos(), kind, value, ""));
    }

    @Override
    protected boolean mouseClicked(double lx, double ly, int button) {
        if (ly < TOP)
            return false;
        if (game == 0) {
            sx = lx;
            sy = ly;
            swiped = false;
        } else if (roomDone)
            nextRoom();
        return true;
    }

    @Override
    protected boolean mouseDragged(double lx, double ly, int button, double dx, double dy) {
        if (game != 0 || swiped || twentyOver || ly < TOP - 6)
            return false;
        double mx = lx - sx, my = ly - sy;
        if (Math.max(Math.abs(mx), Math.abs(my)) < SWIPE)
            return true;
        swiped = true;
        if (Math.abs(mx) > Math.abs(my))
            slide(mx > 0 ? 1 : -1, 0);
        else
            slide(0, my > 0 ? 1 : -1);
        return true;
    }

    @Override
    protected boolean keyPressed(int key, int scan, int modifiers) {
        int dx = 0, dy = 0;
        switch (key) {
            case 262, 68 -> dx = 1;
            case 263, 65 -> dx = -1;
            case 264, 83 -> dy = 1;
            case 265, 87 -> dy = -1;
            default -> { }
        }
        if (key == 32) {
            if (game == 0 && twentyOver) {
                newTwenty();
            } else if (game == 1 && roomDone)
                nextRoom();
            else if (game == 1)
                loadRoom(room);
            return true;
        }
        if (game == 1 && (key == 85 || key == 90)) {
            back();
            return true;
        }
        if (dx == 0 && dy == 0)
            return false;
        if (game == 0) {
            if (!twentyOver)
                slide(dx, dy);
        } else
            step(dx, dy);
        return true;
    }

    /** One 2048 tile with its top-left corner at a fractional window position, scaled about its centre. */
    private void drawTile(Ui ui, GuiSkin skin, float fx, float fy, int value, float scale) {
        if (scale <= 0.01f)
            return;
        Motion.begin(ui, fx, fy, CELL / 2f, CELL / 2f, scale, scale);
        ui.fill(1, 1, CELL - 2, CELL - 2, skin.dim());
        ui.inset(2, 2, CELL - 4, CELL - 4);
        String s = Integer.toString(value);
        ui.text((CELL - ui.font().width(s)) / 2, (CELL - 8) / 2, s, shade(skin, value));
        Motion.end(ui);
    }

    private static int shade(GuiSkin skin, int value) {
        return value <= 8 ? skin.dim() : value <= 128 ? skin.ink() : value <= 1024 ? skin.accent() : skin.warn();
    }

    private void drawCrate(Ui ui, GuiSkin skin, float cx, float cy, boolean onGoal) {
        Motion.fill(ui, cx + 2, cy + 2, cell - 4, cell - 4, onGoal ? skin.accent() : skin.ink());
        Motion.begin(ui, cx, cy, 0, 0, 1f, 1f);
        ui.inset(4, 4, cell - 8, cell - 8);
        Motion.end(ui);
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        ComputerBlockEntity computer = ctx.computer();
        int width = ui.w(), ox = (width - FW) / 2;
        if (game == 0) {
            int bx = ox + (FW - CELL * N) / 2;
            ui.inset(bx - 1, TOP - 1, CELL * N + 2, CELL * N + 2);
            float now = ui.now(), slide = Motion.prog(now, slideAt, SLIDE);
            if (slide < 1f) {
                // every tile of the last move slides from where it was to where it lands; a merging pair meets in one cell
                float e = Motion.out(slide);
                for (int[] m : slides)
                    drawTile(ui, skin, bx + Motion.lerp(m[0] % N, m[1] % N, e) * CELL, TOP + Motion.lerp(m[0] / N, m[1] / N, e) * CELL, m[2], 1f);
            } else
                for (int i = 0; i < tile.length; i++) {
                    if (tile[i] == 0)
                        continue;
                    float scale = 1f;
                    if (now - mergedAt[i] >= 0f && now - mergedAt[i] < 7f)
                        scale = 1f + 0.18f * Motion.bump(Motion.prog(now, mergedAt[i], 7));
                    else if (now - bornAt[i] < 6f)
                        scale = now < bornAt[i] ? 0f : Motion.back(Motion.prog(now, bornAt[i], 6));
                    drawTile(ui, skin, bx + i % N * CELL, TOP + i / N * CELL, tile[i], scale);
                }
            ui.text(0, TOP + FH + 2, Component.translatable("gui.feedback.computer.score", score), skin.ink());
            ui.right(width, TOP + FH + 2, Component.translatable("gui.feedback.computer.best", computer == null ? 0 : computer.best(ArcadeGame.TWENTY48)).getString(), skin.dim());
            Component hint = twentyOver ? Component.translatable("gui.feedback.computer.game_over") : twentyWon ? Component.translatable("gui.feedback.computer.twenty_won") : null;
            if (hint != null)
                ui.text(bx + (CELL * N - ui.font().width(hint)) / 2, TOP + FH / 2 - 4, hint, twentyOver ? skin.warn() : skin.accent());
            else if (score == 0)
                ui.text(0, TOP + FH + 12, Component.translatable("gui.feedback.computer.twenty_hint"), skin.dim());
            return;
        }
        int bx = ox + (FW - cell * w) / 2, by = TOP + (FH - cell * h) / 2;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int i = y * w + x, cx = bx + x * cell, cy = by + y * cell;
                if (wall[i])
                    ui.fill(cx, cy, cell, cell, skin.dim());
                else if (floor[i])
                    ui.inset(cx, cy, cell, cell);
                else
                    continue;
                if (goal[i])
                    ui.fill(cx + cell / 2 - 1, cy + cell / 2 - 1, 3, 3, skin.accent());
                if (crate[i] && !(i == crateTo && Motion.prog(ui.now(), moveAt, 3) < 1f))
                    drawCrate(ui, skin, cx, cy, goal[i]);
            }
        float now = ui.now(), e = Motion.out(Motion.prog(now, moveAt, 3));
        if (crateTo >= 0 && e < 1f)
            drawCrate(ui, skin, bx + Motion.lerp(crateFrom % w, crateTo % w, e) * cell, by + Motion.lerp(crateFrom / w, crateTo / w, e) * cell, goal[crateTo]);
        // a blocked step nudges the player at the wall and back
        float nudge = 2f * Motion.bump(Motion.prog(now, shakeAt, 5));
        float pdx = Motion.lerp(ppx, px, e) * cell + shakeDx * nudge, pdy = Motion.lerp(ppy, py, e) * cell + shakeDy * nudge;
        // finishing a room swells the player once
        float swell = 2f * Motion.bump(Motion.prog(now, doneAt, 10));
        Motion.fill(ui, bx + pdx + 3 - swell, by + pdy + 3 - swell, cell - 6 + 2 * swell, cell - 6 + 2 * swell, skin.warn());
        ui.text(0, TOP + FH + 2, Component.translatable("gui.feedback.computer.room", room + 1, ROOMS.length), skin.ink());
        ui.right(width, TOP + FH + 2, Component.translatable("gui.feedback.computer.best", computer == null ? 0 : computer.best(ArcadeGame.CRATES)).getString(), skin.dim());
        Component hint = roomDone ? Component.translatable(room + 1 == ROOMS.length ? "gui.feedback.computer.cleared" : "gui.feedback.computer.room_done") : null;
        if (hint != null)
            ui.text(ox + (FW - ui.font().width(hint)) / 2, TOP + FH + 12, hint, skin.accent());
        else
            ui.text(0, TOP + FH + 12, Component.translatable("gui.feedback.computer.crates_hint"), skin.dim());
    }
}

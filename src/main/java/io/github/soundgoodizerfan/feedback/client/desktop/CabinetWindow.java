// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.computer.ArcadeGame;
import java.util.List;
import java.util.Random;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerDataPayload;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Cabinet app, the second Arcade variant: Pong against a wall-eyed machine and Breakout. Played on the client at the desktop's tick;
 * the paddle follows the mouse (drag or click inside the field) or the arrow keys and A/D, W/S. Only a finished game's score goes to the
 * block, which keeps the best (longest Pong rally, most bricks cleared in one Breakout game).
 */
final class CabinetWindow extends DesktopWindow {

    private static final int FW = 180, FH = 100, TOP = 20;
    private static final int PAD_H = 22, PAD_W = 4, BALL = 4;
    private static final int COLS = 10, ROWS = 4, BRICK_W = FW / COLS, BRICK_H = 7;
    private static final int BREAK_PAD_W = 30;

    private final ComputerContext ctx;
    private final Random random = new Random();
    private int game;

    // motion: where the machine's paddle and the balls were a tick ago, and the last hit of each paddle, brick and wall
    private float pay, pbx, pby, pkx, pky;
    private float hitL = -99, hitR = -99, hitP = -99, wallAt = -99;
    private float wallY, plusAt = -99, plusX, plusY, brickAt = -99;
    private int brickIdx = -1;
    private final float[] fall = new float[COLS * ROWS];

    // pong: the player's paddle is on the left, the machine's on the right
    private float py, ay, bx, by, bvx, bvy;
    private int rally;
    private boolean pongStarted, pongOver;

    // breakout
    private final boolean[] brick = new boolean[COLS * ROWS];
    private float px, kx, ky, kvx, kvy;
    private int cleared;
    private boolean breakStarted, breakOver, breakWon;

    CabinetWindow(ComputerContext ctx) {
        super(50, 8, 200, 154, 200, 154, false);
        this.ctx = ctx;
        newPong();
        newBreakout();
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.cabinet");
    }

    @Override
    public Glyph glyph() {
        return Glyph.GAME;
    }

    @Override
    protected void build(GuiSkin skin) {
        add(GuiStyle.tabs(skin, 0, 0, 110, 14, List.of(Component.translatable("gui.feedback.computer.pong"), Component.translatable("gui.feedback.computer.breakout")),
                () -> game, i -> game = i), 0, 0);
        add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.new_game"), b -> {
            if (game == 0)
                newPong();
            else
                newBreakout();
        }, 0, 0, 44, 14), 116, 0);
    }

    // --- pong -------------------------------------------------------------------------------

    private void newPong() {
        py = ay = (FH - PAD_H) / 2f;
        serve();
        pay = ay;
        pbx = bx;
        pby = by;
        rally = 0;
        pongStarted = pongOver = false;
    }

    private void serve() {
        bx = FW / 2f;
        by = FH / 2f;
        bvx = random.nextBoolean() ? 3f : -3f;
        bvy = (random.nextFloat() - 0.5f) * 3f;
    }

    private void pongStep() {
        pay = ay;
        pbx = bx;
        pby = by;
        float aim = by - PAD_H / 2f;
        ay += Math.max(-2.2f, Math.min(2.2f, aim - ay));
        ay = Math.max(0, Math.min(FH - PAD_H, ay));
        bx += bvx;
        by += bvy;
        if (by < 0 || by > FH - BALL) {
            by = Math.max(0, Math.min(FH - BALL, by));
            bvy = -bvy;
            wallAt = age;
            wallY = by;
        }
        if (bvx < 0 && bx <= 4 + PAD_W && bx >= 0 && by + BALL >= py && by <= py + PAD_H) {
            bx = 4 + PAD_W;
            bvx = Math.min(7f, -bvx * 1.05f);
            bvy = ((by + BALL / 2f) - (py + PAD_H / 2f)) / (PAD_H / 2f) * 3.5f;
            rally++;
            hitL = age;
            plusAt = age;
            plusX = 14;
            plusY = by;
        } else if (bvx > 0 && bx >= FW - 4 - PAD_W - BALL && bx <= FW && by + BALL >= ay && by <= ay + PAD_H) {
            bx = FW - 4 - PAD_W - BALL;
            bvx = -bvx;
            bvy = ((by + BALL / 2f) - (ay + PAD_H / 2f)) / (PAD_H / 2f) * 3.5f;
            hitR = age;
        } else if (bx < -BALL) {
            pongOver = true;
            send(ComputerDataPayload.PONG, rally, ctx.computer() == null ? 0 : ctx.computer().best(ArcadeGame.PONG));
        } else if (bx > FW) {
            serve();
            pbx = bx;
            pby = by;
        }
    }

    // --- breakout ---------------------------------------------------------------------------

    private void newBreakout() {
        java.util.Arrays.fill(brick, true);
        java.util.Arrays.fill(fall, -99f);
        px = (FW - BREAK_PAD_W) / 2f;
        cleared = 0;
        breakStarted = breakOver = breakWon = false;
        rest();
    }

    private void rest() {
        kx = px + BREAK_PAD_W / 2f - BALL / 2f;
        ky = FH - 8 - BALL;
        kvx = (random.nextFloat() - 0.5f) * 3f;
        kvy = -3f;
        pkx = kx;
        pky = ky;
    }

    private void breakStep() {
        pkx = kx;
        pky = ky;
        kx += kvx;
        ky += kvy;
        if (kx < 0 || kx > FW - BALL) {
            kx = Math.max(0, Math.min(FW - BALL, kx));
            kvx = -kvx;
        }
        if (ky < 0) {
            ky = 0;
            kvy = -kvy;
        }
        if (kvy > 0 && ky + BALL >= FH - 6 && ky + BALL <= FH - 2 && kx + BALL >= px && kx <= px + BREAK_PAD_W) {
            ky = FH - 6 - BALL;
            kvy = -Math.abs(kvy);
            hitP = age;
            kvx = ((kx + BALL / 2f) - (px + BREAK_PAD_W / 2f)) / (BREAK_PAD_W / 2f) * 3.5f;
        }
        int col = (int) ((kx + BALL / 2f) / BRICK_W), row = (int) ((ky + BALL / 2f) / BRICK_H) - 1;
        if (col >= 0 && col < COLS && row >= 0 && row < ROWS && brick[row * COLS + col]) {
            brick[row * COLS + col] = false;
            fall[row * COLS + col] = age;
            kvy = -kvy;
            plusAt = age;
            plusX = (col + 0.5f) * BRICK_W;
            plusY = (row + 1) * BRICK_H;
            cleared++;
            if (cleared == brick.length) {
                breakWon = true;
                send(ComputerDataPayload.BREAKOUT, cleared, ctx.computer() == null ? 0 : ctx.computer().best(ArcadeGame.BREAKOUT));
            }
        }
        if (ky > FH) {
            breakOver = true;
            send(ComputerDataPayload.BREAKOUT, cleared, ctx.computer() == null ? 0 : ctx.computer().best(ArcadeGame.BREAKOUT));
        }
    }

    // --- shared -----------------------------------------------------------------------------

    private void send(int kind, int score, int best) {
        if (score > 0 && ctx.computer() != null && score > best)
            PacketDistributor.sendToServer(new ComputerDataPayload(ctx.menu().getPos(), kind, score, ""));
    }

    @Override
    protected void tick() {
        if (game == 0 && pongStarted && !pongOver)
            pongStep();
        if (game == 1 && breakStarted && !breakOver && !breakWon)
            breakStep();
    }

    private void aimAt(double lx, double ly) {
        int ox = (contentW() - FW) / 2;
        if (game == 0)
            py = (float) Math.max(0, Math.min(FH - PAD_H, ly - TOP - PAD_H / 2.0));
        else {
            px = (float) Math.max(0, Math.min(FW - BREAK_PAD_W, lx - ox - BREAK_PAD_W / 2.0));
            if (!breakStarted)
                rest();
        }
    }

    @Override
    protected boolean mouseClicked(double lx, double ly, int button) {
        if (ly < TOP)
            return false;
        aimAt(lx, ly);
        launch();
        return true;
    }

    @Override
    protected boolean mouseDragged(double lx, double ly, int button, double dx, double dy) {
        if (ly < TOP - 6)
            return false;
        aimAt(lx, ly);
        return true;
    }

    private void launch() {
        if (game == 0)
            pongStarted = true;
        else
            breakStarted = true;
    }

    @Override
    protected boolean keyPressed(int key, int scan, int modifiers) {
        int dir = switch (key) {
            case 262, 68, 264, 83 -> 1;
            case 263, 65, 265, 87 -> -1;
            default -> 0;
        };
        if (key == 32) {
            if (game == 0 ? pongOver : breakOver || breakWon) {
                if (game == 0)
                    newPong();
                else
                    newBreakout();
            }
            launch();
            return true;
        }
        if (dir == 0)
            return false;
        if (game == 0)
            py = Math.max(0, Math.min(FH - PAD_H, py + dir * 7));
        else {
            px = Math.max(0, Math.min(FW - BREAK_PAD_W, px + dir * 8));
            if (!breakStarted)
                rest();
        }
        return true;
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        ComputerBlockEntity computer = ctx.computer();
        int w = ui.w(), ox = (w - FW) / 2;
        ui.inset(ox - 1, TOP - 1, FW + 2, FH + 2);
        if (game == 0) {
            for (int y = 2; y < FH; y += 8)
                ui.fill(ox + FW / 2, TOP + y, 1, 4, skin.dim());
            float now = ui.now(), t = Motion.clamp01(now - age);
            boolean live = pongStarted && !pongOver;
            float f = live ? t : 1f, bxd = Motion.lerp(pbx, bx, f), byd = Motion.lerp(pby, by, f), ayd = Motion.lerp(pay, ay, f);
            // a paddle that returns the ball swells for a few ticks and settles
            float swL = 3f * Motion.bump(Motion.prog(now, hitL, 6)), swR = 3f * Motion.bump(Motion.prog(now, hitR, 6));
            Motion.fill(ui, ox + 4 - swL / 2, TOP + py - swL, PAD_W + swL, PAD_H + 2 * swL, skin.ink());
            Motion.fill(ui, ox + FW - 4 - PAD_W - swR / 2, TOP + ayd - swR, PAD_W + swR, PAD_H + 2 * swR, skin.dim());
            // a trail of the last positions fades behind the ball
            for (int g = 3; g >= 1 && live; g--)
                Motion.fill(ui, ox + bxd - bvx * g * 0.45f, TOP + byd - bvy * g * 0.45f, BALL, BALL, Motion.fade(skin.accent(), 0.22f / g * 2f));
            // hitting a wall flashes a bar along it
            float wall = Motion.prog(now, wallAt, 6);
            if (wall < 1f)
                Motion.fill(ui, ox + Math.round(bxd) - 5, TOP + (wallY < FH / 2f ? 0 : FH - 1), 14, 1, Motion.fade(skin.accent(), 1f - wall));
            Motion.fill(ui, ox + bxd, TOP + byd, BALL, BALL, pongOver ? skin.warn() : skin.accent());
            float plus = Motion.prog(now, plusAt, 14);
            if (plus < 1f)
                ui.text(Math.round(ox + plusX), Math.round(TOP + plusY - 10 * Motion.out(plus)), "+1", Motion.fade(skin.accent(), 1f - plus));
            ui.text(0, TOP + FH + 6, Component.translatable("gui.feedback.computer.rally", rally), skin.ink());
            ui.right(w, TOP + FH + 6, Component.translatable("gui.feedback.computer.best", computer == null ? 0 : computer.best(ArcadeGame.PONG)).getString(), skin.dim());
            Component hint = pongOver ? Component.translatable("gui.feedback.computer.game_over") : !pongStarted ? Component.translatable("gui.feedback.computer.pong_hint") : null;
            if (hint != null)
                ui.text(ox + (FW - ui.font().width(hint)) / 2, TOP + FH / 2 - 14, hint, pongOver ? skin.warn() : skin.dim());
            return;
        }
        float now = ui.now(), t = Motion.clamp01(now - age), f = breakStarted && !breakOver && !breakWon ? t : 1f;
        for (int i = 0; i < brick.length; i++) {
            int colour = i / COLS % 2 == 0 ? skin.ink() : skin.accent();
            float bxp = ox + i % COLS * BRICK_W + 1, byp = TOP + BRICK_H + i / COLS * BRICK_H + 1;
            if (brick[i])
                Motion.fill(ui, bxp, byp, BRICK_W - 2, BRICK_H - 2, colour);
            else {
                // a broken brick drops as two fading halves
                float d = Motion.prog(now, fall[i], 16);
                if (d < 1f) {
                    float drop = d * d * 22f;
                    Motion.fill(ui, bxp - d * 3, byp + drop, (BRICK_W - 2) / 2f, BRICK_H - 2, Motion.fade(colour, 1f - d));
                    Motion.fill(ui, bxp + (BRICK_W - 2) / 2f + d * 3, byp + drop * 1.3f, (BRICK_W - 2) / 2f, BRICK_H - 2, Motion.fade(colour, 1f - d));
                }
            }
        }
        float pop = 2f * Motion.bump(Motion.prog(now, hitP, 6));
        Motion.fill(ui, ox + px - pop, TOP + FH - 6 + pop / 2, BREAK_PAD_W + 2 * pop, 3 - pop / 2, skin.ink());
        float kxd = Motion.lerp(pkx, kx, f), kyd = Motion.lerp(pky, ky, f);
        for (int g = 3; g >= 1 && f == t; g--)
            Motion.fill(ui, ox + kxd - kvx * g * 0.45f, TOP + kyd - kvy * g * 0.45f, BALL, BALL, Motion.fade(skin.accent(), 0.22f / g * 2f));
        Motion.fill(ui, ox + kxd, TOP + kyd, BALL, BALL, breakOver ? skin.warn() : skin.accent());
        float plus = Motion.prog(now, plusAt, 14);
        if (plus < 1f)
            ui.text(Math.round(ox + plusX) - 4, Math.round(TOP + plusY - 10 * Motion.out(plus)), "+1", Motion.fade(skin.accent(), 1f - plus));
        ui.text(0, TOP + FH + 6, Component.translatable("gui.feedback.computer.bricks", cleared), skin.ink());
        ui.right(w, TOP + FH + 6, Component.translatable("gui.feedback.computer.best", computer == null ? 0 : computer.best(ArcadeGame.BREAKOUT)).getString(), skin.dim());
        Component hint = breakOver ? Component.translatable("gui.feedback.computer.game_over") : breakWon ? Component.translatable("gui.feedback.computer.cleared")
                : !breakStarted ? Component.translatable("gui.feedback.computer.breakout_hint") : null;
        if (hint != null)
            ui.text(ox + (FW - ui.font().width(hint)) / 2, TOP + FH / 2, hint, breakOver ? skin.warn() : skin.dim());
    }
}

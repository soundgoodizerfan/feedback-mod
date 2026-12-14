// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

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
        float aim = by - PAD_H / 2f;
        ay += Math.max(-2.2f, Math.min(2.2f, aim - ay));
        ay = Math.max(0, Math.min(FH - PAD_H, ay));
        bx += bvx;
        by += bvy;
        if (by < 0 || by > FH - BALL) {
            by = Math.max(0, Math.min(FH - BALL, by));
            bvy = -bvy;
        }
        if (bvx < 0 && bx <= 4 + PAD_W && bx >= 0 && by + BALL >= py && by <= py + PAD_H) {
            bx = 4 + PAD_W;
            bvx = Math.min(7f, -bvx * 1.05f);
            bvy = ((by + BALL / 2f) - (py + PAD_H / 2f)) / (PAD_H / 2f) * 3.5f;
            rally++;
        } else if (bvx > 0 && bx >= FW - 4 - PAD_W - BALL && bx <= FW && by + BALL >= ay && by <= ay + PAD_H) {
            bx = FW - 4 - PAD_W - BALL;
            bvx = -bvx;
            bvy = ((by + BALL / 2f) - (ay + PAD_H / 2f)) / (PAD_H / 2f) * 3.5f;
        } else if (bx < -BALL) {
            pongOver = true;
            send(ComputerDataPayload.PONG, rally, ctx.computer() == null ? 0 : ctx.computer().pongBest());
        } else if (bx > FW) {
            serve();
        }
    }

    // --- breakout ---------------------------------------------------------------------------

    private void newBreakout() {
        java.util.Arrays.fill(brick, true);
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
    }

    private void breakStep() {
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
            kvx = ((kx + BALL / 2f) - (px + BREAK_PAD_W / 2f)) / (BREAK_PAD_W / 2f) * 3.5f;
        }
        int col = (int) ((kx + BALL / 2f) / BRICK_W), row = (int) ((ky + BALL / 2f) / BRICK_H) - 1;
        if (col >= 0 && col < COLS && row >= 0 && row < ROWS && brick[row * COLS + col]) {
            brick[row * COLS + col] = false;
            kvy = -kvy;
            cleared++;
            if (cleared == brick.length) {
                breakWon = true;
                send(ComputerDataPayload.BREAKOUT, cleared, ctx.computer() == null ? 0 : ctx.computer().breakoutBest());
            }
        }
        if (ky > FH) {
            breakOver = true;
            send(ComputerDataPayload.BREAKOUT, cleared, ctx.computer() == null ? 0 : ctx.computer().breakoutBest());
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
            ui.fill(ox + 4, TOP + Math.round(py), PAD_W, PAD_H, skin.ink());
            ui.fill(ox + FW - 4 - PAD_W, TOP + Math.round(ay), PAD_W, PAD_H, skin.dim());
            ui.fill(ox + Math.round(bx), TOP + Math.round(by), BALL, BALL, pongOver ? skin.warn() : skin.accent());
            ui.text(0, TOP + FH + 6, Component.translatable("gui.feedback.computer.rally", rally), skin.ink());
            ui.right(w, TOP + FH + 6, Component.translatable("gui.feedback.computer.best", computer == null ? 0 : computer.pongBest()).getString(), skin.dim());
            Component hint = pongOver ? Component.translatable("gui.feedback.computer.game_over") : !pongStarted ? Component.translatable("gui.feedback.computer.pong_hint") : null;
            if (hint != null)
                ui.text(ox + (FW - ui.font().width(hint)) / 2, TOP + FH / 2 - 14, hint, pongOver ? skin.warn() : skin.dim());
            return;
        }
        for (int i = 0; i < brick.length; i++)
            if (brick[i])
                ui.fill(ox + i % COLS * BRICK_W + 1, TOP + BRICK_H + i / COLS * BRICK_H + 1, BRICK_W - 2, BRICK_H - 2, i / COLS % 2 == 0 ? skin.ink() : skin.accent());
        ui.fill(ox + Math.round(px), TOP + FH - 6, BREAK_PAD_W, 3, skin.ink());
        ui.fill(ox + Math.round(kx), TOP + Math.round(ky), BALL, BALL, breakOver ? skin.warn() : skin.accent());
        ui.text(0, TOP + FH + 6, Component.translatable("gui.feedback.computer.bricks", cleared), skin.ink());
        ui.right(w, TOP + FH + 6, Component.translatable("gui.feedback.computer.best", computer == null ? 0 : computer.breakoutBest()).getString(), skin.dim());
        Component hint = breakOver ? Component.translatable("gui.feedback.computer.game_over") : breakWon ? Component.translatable("gui.feedback.computer.cleared")
                : !breakStarted ? Component.translatable("gui.feedback.computer.breakout_hint") : null;
        if (hint != null)
            ui.text(ox + (FW - ui.font().width(hint)) / 2, TOP + FH / 2, hint, breakOver ? skin.warn() : skin.dim());
    }
}

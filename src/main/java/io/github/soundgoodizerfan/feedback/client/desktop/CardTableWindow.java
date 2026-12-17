// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.desktop;

import io.github.soundgoodizerfan.feedback.control.computer.ArcadeGame;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.client.gui.GuiStyle;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerBlockEntity;
import io.github.soundgoodizerfan.feedback.control.computer.ComputerDataPayload;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Card Table app, the fourth Arcade variant: Klondike solitaire (draw one, one pass through the stock at a time) and blackjack against a
 * dealer who stands on 17. Played on the client with the mouse: click a card then where it goes, right-click a top card to send it up to its
 * foundation. Only a result goes to the block, which keeps the best (most cards sent to the foundations in one deal, most chips held). A game
 * left open is sent when the window closes.
 *
 * <p>A card is 0 to 51: rank is {@code c % 13} (0 ace to 12 king), suit {@code c / 13} (spades, hearts, diamonds, clubs; hearts and diamonds red).
 */
final class CardTableWindow extends DesktopWindow {

    private static final int CW = 24, CH = 20, GAP = 2, COLW = CW + GAP, TOP = 18, TABLEAU = 42, DOWN = 3, UP = 9;
    private static final int START_CHIPS = 100, BET = 10;
    private static final String RANKS = "A23456789TJQK", SUITS = "SHDC";

    private final ComputerContext ctx;
    private final Random random = new Random();
    private int game;

    // motion: a card that changes place flies from where it was drawn to its new place (flights: from x, from y, start tick), and a card
    // that turns face up narrows to a line and widens again (flips: start tick). Cards in flight are drawn last so they cross over the rest.
    private static final float FLY = 8f, TURN = 6f;
    private final java.util.Map<Integer, float[]> flights = new java.util.HashMap<>();
    private final java.util.Map<Integer, Float> flips = new java.util.HashMap<>();
    private final List<Pending> pending = new ArrayList<>();
    private boolean fresh = true;
    private float dealDelay;

    private record Pending(int card, float x, float y, int h, boolean up, boolean picked, float scaleX) {
    }

    // solitaire
    @SuppressWarnings("unchecked")
    private final List<Integer>[] tab = new List[7];
    private final int[] up = new int[7];
    private final int[] found = new int[4];
    private final List<Integer> stock = new ArrayList<>(), waste = new ArrayList<>();
    /** The picked card: 0 none, 1 the waste top, 2 a tableau card at ({@link #selCol}, {@link #selIdx}). */
    private int sel, selCol, selIdx;

    // blackjack
    private final List<Integer> shoe = new ArrayList<>(), player = new ArrayList<>(), dealer = new ArrayList<>();
    private int chips = START_CHIPS;
    /** 0 waiting for a deal, 1 the player's turn, 2 round over. */
    private int phase;
    private String result = "";

    CardTableWindow(ComputerContext ctx) {
        super(40, 4, 200, 176, 200, 176, false);
        this.ctx = ctx;
        for (int i = 0; i < 7; i++)
            tab[i] = new ArrayList<>();
        deal();
    }

    @Override
    public Component title() {
        return Component.translatable("gui.feedback.computer.cardtable");
    }

    @Override
    public Glyph glyph() {
        return Glyph.GAME;
    }

    @Override
    protected void build(GuiSkin skin) {
        add(GuiStyle.tabs(skin, 0, 0, 120, 14, List.of(Component.translatable("gui.feedback.computer.solitaire"), Component.translatable("gui.feedback.computer.blackjack")),
                () -> game, i -> game = i), 0, 0);
        add(GuiStyle.button(skin, Component.translatable("gui.feedback.computer.new_game"), b -> {
            if (game == 0) {
                sendSolitaire();
                deal();
            } else {
                sendChips();
                chips = START_CHIPS;
                phase = 0;
                player.clear();
                dealer.clear();
            }
        }, 0, 0, 44, 14), 126, 0);
    }

    @Override
    protected void closed() {
        sendSolitaire();
        sendChips();
    }

    private static String name(int c) {
        String r = c % 13 == 9 ? "10" : String.valueOf(RANKS.charAt(c % 13));
        return r + SUITS.charAt(c / 13);
    }

    private static boolean red(int c) {
        return c / 13 == 1 || c / 13 == 2;
    }

    // --- solitaire --------------------------------------------------------------------------

    private void deal() {
        List<Integer> deck = new ArrayList<>();
        for (int i = 0; i < 52; i++)
            deck.add(i);
        Collections.shuffle(deck, random);
        int at = 0;
        for (int i = 0; i < 7; i++) {
            tab[i].clear();
            for (int k = 0; k <= i; k++)
                tab[i].add(deck.get(at++));
            up[i] = 1;
        }
        stock.clear();
        waste.clear();
        while (at < 52)
            stock.add(deck.get(at++));
        java.util.Arrays.fill(found, 0);
        sel = 0;
        fresh = true;
    }

    /** Where every card is drawn right now, flights included: x, y and a state (-1 not drawn, 0 face down, 1 face up, 2 in the stock). */
    private float[][] capture(boolean withFlights) {
        float[][] out = new float[52][3];
        for (float[] o : out)
            o[2] = -1;
        int width = contentW();
        for (int c : stock) {
            out[c][0] = xOf(0, width);
            out[c][1] = TOP;
            out[c][2] = 2;
        }
        if (!waste.isEmpty()) {
            int c = waste.get(waste.size() - 1);
            out[c][0] = xOf(1, width);
            out[c][1] = TOP;
            out[c][2] = 1;
        }
        for (int s = 0; s < 4; s++)
            if (found[s] > 0) {
                int c = s * 13 + found[s] - 1;
                out[c][0] = xOf(3 + s, width);
                out[c][1] = TOP;
                out[c][2] = 1;
            }
        for (int col = 0; col < 7; col++)
            for (int k = 0; k < tab[col].size(); k++) {
                int c = tab[col].get(k);
                out[c][0] = xOf(col, width);
                out[c][1] = cardY(col, k, limit());
                out[c][2] = k < tab[col].size() - up[col] ? 0 : 1;
            }
        if (withFlights)
            for (int c = 0; c < 52; c++) {
                float[] fl = flights.get(c);
                if (fl == null || out[c][2] < 0)
                    continue;
                float e = Motion.out(Motion.prog(age, fl[2], FLY));
                out[c][0] = Motion.lerp(fl[0], out[c][0], e);
                out[c][1] = Motion.lerp(fl[1], out[c][1], e);
            }
        return out;
    }

    /** Starts a flight for each card that now sits somewhere other than {@code before} says, and a turn for each that came face up. */
    private void settle(float[][] before, float step) {
        float[][] after = capture(false);
        for (int c = 0; c < 52; c++) {
            if (after[c][2] < 0 || after[c][2] > 1 || before[c][2] < 0)
                continue;
            float delay = step * (after[c][0] / COLW * 0.8f + Math.max(0, after[c][1] - TABLEAU) / DOWN * 0.15f);
            if (Math.abs(after[c][0] - before[c][0]) > 0.5f || Math.abs(after[c][1] - before[c][1]) > 0.5f)
                flights.put(c, new float[] { before[c][0], before[c][1], age + delay });
            if (after[c][2] == 1 && before[c][2] != 1)
                flips.put(c, age + delay);
        }
    }

    /** Draws a card now, or queues it to be drawn on top when it is flying or turning. */
    private void place(Ui ui, GuiSkin skin, int card, int x, int y, int h, boolean up, boolean picked) {
        float now = ui.now(), fx = x, fy = y, fp = 1f, tp = 1f;
        float[] fl = flights.get(card);
        if (fl != null && now < fl[2] + FLY) {
            fp = Motion.prog(now, fl[2], FLY);
            fx = Motion.lerp(fl[0], x, Motion.out(fp));
            fy = Motion.lerp(fl[1], y, Motion.out(fp)) - 8f * Motion.bump(fp);
        }
        Float flip = flips.get(card);
        if (flip != null && now < flip + TURN)
            tp = Motion.prog(now, flip, TURN);
        if (fp >= 1f && tp >= 1f) {
            if (up)
                drawCard(ui, skin, x, y, card, picked);
            else
                drawBack(ui, skin, x, y, h);
            return;
        }
        boolean face = up && (tp >= 1f || tp >= 0.5f);
        pending.add(new Pending(card, fx, fy, h, face, picked, tp >= 1f ? 1f : Math.max(0.06f, Math.abs(1f - 2f * tp))));
    }

    private void flush(Ui ui, GuiSkin skin) {
        for (Pending p : pending) {
            Motion.begin(ui, p.x(), p.y(), CW / 2f, p.h() / 2f, p.scaleX(), 1f);
            if (p.up())
                drawCard(ui, skin, 0, 0, p.card(), p.picked());
            else
                drawBack(ui, skin, 0, 0, p.h());
            Motion.end(ui);
        }
        pending.clear();
        flights.values().removeIf(f -> ui.now() > f[2] + FLY + 2);
        flips.values().removeIf(t -> ui.now() > t + TURN + 2);
    }

    private int placed() {
        return found[0] + found[1] + found[2] + found[3];
    }

    private void sendSolitaire() {
        send(ComputerDataPayload.SOLITAIRE, placed(), ctx.computer() == null ? 0 : ctx.computer().best(ArcadeGame.SOLITAIRE));
    }

    /** The y of card {@code k} of column {@code col}, squeezed so the whole column fits above {@code limit}. */
    private int cardY(int col, int k, int limit) {
        int n = tab[col].size(), ups = up[col];
        int full = 0;
        for (int j = 0; j < n - 1; j++)
            full += j < n - ups ? DOWN : UP;
        int room = limit - TABLEAU - CH;
        float scale = full > room && full > 0 ? (float) room / full : 1f;
        int y = 0;
        for (int j = 0; j < k; j++)
            y += Math.round((j < n - ups ? DOWN : UP) * scale);
        return TABLEAU + y;
    }

    private int limit() {
        return contentH() - 12;
    }

    private int xOf(int col, int width) {
        return (width - (7 * COLW - GAP)) / 2 + col * COLW;
    }

    private boolean fits(int card, int col) {
        List<Integer> t = tab[col];
        if (t.isEmpty())
            return card % 13 == 12;
        int top = t.get(t.size() - 1);
        return red(card) != red(top) && card % 13 == top % 13 - 1;
    }

    private boolean canFound(int card) {
        return found[card / 13] == card % 13;
    }

    private int picked() {
        return sel == 1 ? waste.get(waste.size() - 1) : tab[selCol].get(selIdx);
    }

    private void takePicked(int count) {
        if (sel == 1)
            waste.remove(waste.size() - 1);
        else {
            List<Integer> t = tab[selCol];
            for (int i = 0; i < count; i++)
                t.remove(t.size() - 1);
            up[selCol] -= count;
            if (up[selCol] <= 0 && !t.isEmpty())
                up[selCol] = 1;
        }
        sel = 0;
    }

    private void moveToColumn(int col) {
        int card = picked(), count = sel == 1 ? 1 : tab[selCol].size() - selIdx;
        if (sel == 2 && selCol == col || !fits(card, col))
            return;
        List<Integer> moved = sel == 1 ? List.of(card) : new ArrayList<>(tab[selCol].subList(selIdx, tab[selCol].size()));
        takePicked(count);
        tab[col].addAll(moved);
        up[col] += moved.size();
    }

    private void toFoundation() {
        int count = sel == 1 ? 1 : tab[selCol].size() - selIdx;
        int card = picked();
        if (count != 1 || !canFound(card))
            return;
        takePicked(1);
        found[card / 13]++;
        if (placed() == 52)
            sendSolitaire();
    }

    private void clickSolitaire(double lx, double ly, int button) {
        int width = contentW();
        int col = (int) Math.floor((lx - xOf(0, width)) / COLW);
        boolean inCol = col >= 0 && col < 7 && lx - xOf(col, width) < CW;
        if (ly >= TOP && ly < TOP + CH) {
            if (!inCol)
                return;
            if (col == 0) {
                sel = 0;
                if (!stock.isEmpty())
                    waste.add(stock.remove(stock.size() - 1));
                else {
                    for (int i = waste.size() - 1; i >= 0; i--)
                        stock.add(waste.get(i));
                    waste.clear();
                }
            } else if (col == 1 && !waste.isEmpty()) {
                if (button == 1) {
                    sel = 1;
                    toFoundation();
                } else
                    sel = sel == 1 ? 0 : 1;
            } else if (col >= 3 && sel != 0)
                toFoundation();
            else
                sel = 0;
            return;
        }
        if (ly < TABLEAU || !inCol) {
            sel = 0;
            return;
        }
        List<Integer> t = tab[col];
        int idx = -1;
        for (int k = t.size() - 1; k >= 0; k--)
            if (ly >= cardY(col, k, limit())) {
                idx = k;
                break;
            }
        if (idx >= 0 && ly >= cardY(col, t.size() - 1, limit()) + CH)
            idx = -1;
        if (button == 1) {
            if (idx == t.size() - 1) {
                sel = 2;
                selCol = col;
                selIdx = idx;
                toFoundation();
            }
            return;
        }
        if (sel != 0) {
            moveToColumn(col);
            if (sel == 0)
                return;
        }
        if (idx >= t.size() - up[col] && idx >= 0) {
            sel = 2;
            selCol = col;
            selIdx = idx;
        } else
            sel = 0;
    }

    private void drawCard(Ui ui, GuiSkin skin, int x, int y, int card, boolean picked) {
        ui.inset(x, y, CW, CH);
        if (picked) {
            ui.fill(x, y, CW, 1, skin.accent());
            ui.fill(x, y + CH - 1, CW, 1, skin.accent());
            ui.fill(x, y, 1, CH, skin.accent());
            ui.fill(x + CW - 1, y, 1, CH, skin.accent());
        }
        ui.text(x + 2, y + 2, name(card), red(card) ? skin.warn() : skin.ink());
    }

    private void drawBack(Ui ui, GuiSkin skin, int x, int y, int h) {
        ui.fill(x, y, CW, h, skin.dim());
        ui.fill(x + 1, y + 1, CW - 2, Math.max(1, h - 2), skin.well());
    }

    private void renderSolitaire(Ui ui, GuiSkin skin, ComputerBlockEntity computer) {
        int width = ui.w();
        if (fresh) {
            // a new deal fans out of the stock
            fresh = false;
            float[][] from = new float[52][3];
            for (float[] f : from) {
                f[0] = xOf(0, width);
                f[1] = TOP;
                f[2] = 2;
            }
            flights.clear();
            flips.clear();
            settle(from, 1f);
        }
        // stock, waste, foundations
        int sx = xOf(0, width);
        if (stock.isEmpty())
            ui.inset(sx, TOP, CW, CH);
        else
            drawBack(ui, skin, sx, TOP, CH);
        if (!waste.isEmpty())
            place(ui, skin, waste.get(waste.size() - 1), xOf(1, width), TOP, CH, true, sel == 1);
        for (int s = 0; s < 4; s++) {
            int x = xOf(3 + s, width);
            if (found[s] == 0) {
                ui.inset(x, TOP, CW, CH);
                String l = String.valueOf(SUITS.charAt(s));
                ui.text(x + (CW - ui.font().width(l)) / 2, TOP + 6, l, skin.dim());
            } else
                place(ui, skin, s * 13 + found[s] - 1, x, TOP, CH, true, false);
        }
        for (int c = 0; c < 7; c++) {
            int x = xOf(c, width), n = tab[c].size();
            if (n == 0) {
                ui.inset(x, TABLEAU, CW, CH);
                continue;
            }
            for (int k = 0; k < n; k++) {
                int y = cardY(c, k, limit());
                int h = k == n - 1 ? CH : cardY(c, k + 1, limit()) - y;
                place(ui, skin, tab[c].get(k), x, y, h, k >= n - up[c], sel == 2 && selCol == c && k >= selIdx);
            }
        }
        flush(ui, skin);
        int y = contentH() - 10;
        ui.text(0, y, Component.translatable("gui.feedback.computer.placed", placed()), skin.ink());
        if (placed() == 52)
            ui.text(70, y, Component.translatable("gui.feedback.computer.cleared"), skin.accent());
        ui.right(width, y, Component.translatable("gui.feedback.computer.best", computer == null ? 0 : computer.best(ArcadeGame.SOLITAIRE)).getString(), skin.dim());
    }

    // --- blackjack --------------------------------------------------------------------------

    private int draw() {
        if (shoe.size() < 12) {
            shoe.clear();
            for (int i = 0; i < 52; i++)
                shoe.add(i);
            Collections.shuffle(shoe, random);
            // the cards on the table are out of the deck
            shoe.removeAll(player);
            shoe.removeAll(dealer);
        }
        int c = shoe.remove(shoe.size() - 1);
        // the card leaves the deck at the top right and flies to its place in the hand, a few ticks after the last
        flights.put(c, new float[] { contentW() - CW, TOP, age + dealDelay });
        flips.remove(c);
        dealDelay += 3f;
        return c;
    }

    private static int total(List<Integer> hand) {
        int sum = 0, aces = 0;
        for (int c : hand) {
            int r = c % 13;
            if (r == 0) {
                aces++;
                sum += 11;
            } else
                sum += Math.min(10, r + 1);
        }
        while (sum > 21 && aces-- > 0)
            sum -= 10;
        return sum;
    }

    private void sendChips() {
        send(ComputerDataPayload.BLACKJACK, chips, ctx.computer() == null ? 0 : ctx.computer().best(ArcadeGame.BLACKJACK));
    }

    private void dealHand() {
        if (chips < BET)
            chips = START_CHIPS;
        dealDelay = 0;
        player.clear();
        dealer.clear();
        player.add(draw());
        dealer.add(draw());
        player.add(draw());
        dealer.add(draw());
        phase = 1;
        result = "";
        if (total(player) == 21)
            finish(true);
    }

    private void hit() {
        if (phase != 1)
            return;
        dealDelay = 0;
        player.add(draw());
        if (total(player) >= 21)
            stand();
    }

    private void stand() {
        if (phase != 1)
            return;
        dealDelay = 9;
        while (total(dealer) < 17)
            dealer.add(draw());
        finish(false);
    }

    private void finish(boolean natural) {
        int p = total(player), d = total(dealer);
        if (p > 21) {
            chips -= BET;
            result = "lose";
        } else if (natural && d != 21) {
            chips += BET * 3 / 2;
            result = "blackjack";
        } else if (d > 21 || p > d) {
            chips += BET;
            result = "win";
        } else if (p < d) {
            chips -= BET;
            result = "lose";
        } else
            result = "push";
        phase = 2;
        // the hole card turns over
        if (dealer.size() > 1)
            flips.put(dealer.get(1), age + (natural ? 12f : 0f));
        sendChips();
    }

    private void drawHand(Ui ui, GuiSkin skin, List<Integer> hand, int y, boolean hideSecond) {
        for (int i = 0; i < hand.size(); i++) {
            place(ui, skin, hand.get(i), i * (CW + 2), y, CH, !(i == 1 && hideSecond), false);
        }
    }

    private void button(Ui ui, GuiSkin skin, int x, int y, int w, String key) {
        ui.plaque(x, y, w, 14);
        Component c = Component.translatable(key);
        ui.text(x + (w - ui.font().width(c)) / 2, y + 3, c, skin.ink());
    }

    private void renderBlackjack(Ui ui, GuiSkin skin, ComputerBlockEntity computer) {
        int width = ui.w();
        boolean hide = phase == 1;
        // the deck, where dealt cards leave from
        drawBack(ui, skin, width - CW, TOP, CH);
        ui.text(0, TOP, Component.translatable("gui.feedback.computer.dealer"), skin.dim());
        drawHand(ui, skin, dealer, TOP + 10, hide);
        if (!dealer.isEmpty() && !hide)
            ui.text(0, TOP + 32, Component.translatable("gui.feedback.computer.hand_total", total(dealer)), skin.dim());
        ui.text(0, TOP + 48, Component.translatable("gui.feedback.computer.you"), skin.dim());
        drawHand(ui, skin, player, TOP + 58, false);
        if (!player.isEmpty())
            ui.text(0, TOP + 80, Component.translatable("gui.feedback.computer.hand_total", total(player)), skin.ink());
        if (phase == 2)
            ui.text(70, TOP + 80, Component.translatable("gui.feedback.computer.bj_" + result), "lose".equals(result) ? skin.warn() : skin.accent());
        int by = TOP + 94;
        if (phase == 1) {
            button(ui, skin, 0, by, 40, "gui.feedback.computer.hit");
            button(ui, skin, 46, by, 40, "gui.feedback.computer.stand");
        } else
            button(ui, skin, 0, by, 40, "gui.feedback.computer.deal");
        int y = contentH() - 10;
        flush(ui, skin);
        ui.text(0, y, Component.translatable("gui.feedback.computer.chips", chips), skin.ink());
        ui.right(width, y, Component.translatable("gui.feedback.computer.best", computer == null ? 0 : computer.best(ArcadeGame.BLACKJACK)).getString(), skin.dim());
    }

    // --- shared -----------------------------------------------------------------------------

    private void send(int kind, int value, int best) {
        if (value > 0 && ctx.computer() != null && value > best)
            PacketDistributor.sendToServer(new ComputerDataPayload(ctx.menu().getPos(), kind, value, ""));
    }

    @Override
    protected boolean mouseClicked(double lx, double ly, int button) {
        if (ly < TOP - 2)
            return false;
        if (game == 0) {
            float[][] before = capture(true);
            clickSolitaire(lx, ly, button);
            settle(before, 0f);
        } else {
            int by = TOP + 94;
            if (ly >= by && ly < by + 14) {
                if (phase == 1 && lx < 40)
                    hit();
                else if (phase == 1 && lx >= 46 && lx < 86)
                    stand();
                else if (phase != 1 && lx < 40)
                    dealHand();
            }
        }
        return true;
    }

    @Override
    protected boolean keyPressed(int key, int scan, int modifiers) {
        if (game != 1)
            return false;
        if (key == 72 && phase == 1)
            hit();
        else if (key == 83 && phase == 1)
            stand();
        else if ((key == 32 || key == 68) && phase != 1)
            dealHand();
        else
            return false;
        return true;
    }

    @Override
    protected void render(Ui ui, int mx, int my) {
        GuiSkin skin = ui.skin();
        ComputerBlockEntity computer = ctx.computer();
        if (game == 0)
            renderSolitaire(ui, skin, computer);
        else
            renderBlackjack(ui, skin, computer);
    }
}

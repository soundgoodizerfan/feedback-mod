// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;

import io.github.soundgoodizerfan.feedback.client.gui.Gauge;
import io.github.soundgoodizerfan.feedback.client.gui.GuiSkin;
import io.github.soundgoodizerfan.feedback.modular.bench.CutGames;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchMenu;
import io.github.soundgoodizerfan.feedback.modular.bench.PartBenchShaping;
import io.github.soundgoodizerfan.feedback.modular.bench.WorkSession;
import io.github.soundgoodizerfan.feedback.net.WorkBeginPayload;
import io.github.soundgoodizerfan.feedback.net.WorkFinishPayload;
import io.github.soundgoodizerfan.feedback.process.Material;
import io.github.soundgoodizerfan.feedback.registry.FormItems;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The woodworking table's and the stonecutter's work sessions, in place around the stock ({@link StrikePanel}'s sibling). <b>Swing</b> (an axe):
 * ghost cut lines lie across the wood; move along it, hold to charge, let go to swing. The higher the charge, the more the marker where the swing
 * will land shakes, and a swing too light does not cut through (the gauge's tick is what the wood wants). <b>Drag</b> (a saw): hold on the piece and
 * draw it through the blade along the guide, steady and straight. Both only move quality; <b>Auto</b> is a sloppy fixed grade with a short animation
 * scaled to the stack. The panel only plays: the server replays what it sends ({@code PartBenchMenu#finishWork}) from the same pure model
 * ({@link CutGames}).
 */
final class CutPanel implements WorkPanel {

    private enum Phase { NONE, SETUP, PLAY, AUTO, DONE }

    private static final int BTN_W = 78, BTN_H = 14, BOARD_W = 180;

    private final BenchScreen host;
    private Phase phase = Phase.NONE;
    private boolean drag;
    private int index, swings, orient, orients, items;
    private Material material;
    private long seed;
    private int ticks;
    private boolean holding;
    private int held, swing;
    private final List<Integer> aims = new ArrayList<>(), charges = new ArrayList<>(), tickList = new ArrayList<>();
    private final List<Integer> landed = new ArrayList<>();
    private final List<Float> marks = new ArrayList<>();
    private float grade;
    private int flash;
    private String flashKey = "";
    private final net.minecraft.util.RandomSource shake = net.minecraft.util.RandomSource.create();

    private final Gauge chargeGauge;

    CutPanel(BenchScreen host) {
        this.host = host;
        chargeGauge = Gauge.of(() -> charge() / (float) CutGames.FULL).mark(() -> material == null ? -1 : CutGames.need(material) / (double) CutGames.FULL);
    }

    @Override
    public boolean busy() {
        return phase != Phase.NONE;
    }

    /** Open the set-up for part shape {@code index}; false if the stock, tool or shape cannot be worked. */
    boolean start(int index, PartBenchShaping.Option option) {
        var level = host.level();
        var kind = host.menu().workKind();
        if (phase != Phase.NONE || kind == PartBenchMenu.WorkKind.NONE || kind == PartBenchMenu.WorkKind.HEAT || host.menu().workBlows(level, false, index) <= 0)
            return false;
        var stuff = host.menu().stuff(level);
        if (stuff.isEmpty())
            return false;
        this.drag = kind == PartBenchMenu.WorkKind.DRAG;
        this.index = index;
        this.material = stuff.get().material();
        this.swings = host.menu().workBlows(level, false, index);
        this.orients = PartBenchShaping.aimable(option).size();
        this.orient = 0;
        int have = host.menu().centreStack().getCount() * FormItems.volume(stuff.get().form());
        this.items = Math.max(1, Math.min(64, have / Math.max(1, option.stockMb(1f))));
        this.phase = Phase.SETUP;
        return true;
    }

    private int charge() {
        return Math.min(CutGames.FULL, held * CutGames.FULL / WorkSession.CHARGE_TICKS);
    }

    private void begin() {
        seed = Minecraft.getInstance().level == null ? 1L : (System.nanoTime() & 0x7FFFFFFFL);
        PacketDistributor.sendToServer(new WorkBeginPayload(host.menu().containerId, false, index, orient, 0, (int) seed));
        ticks = 0;
        holding = false;
        held = 0;
        swing = 0;
        aims.clear();
        charges.clear();
        tickList.clear();
        landed.clear();
        marks.clear();
        flash = 0;
    }

    private int boardX() {
        return host.slotCx() - BOARD_W / 2;
    }

    private int boardY() {
        return host.slotCy() + 4;
    }

    private static double mouseX() {
        var w = Minecraft.getInstance().getWindow();
        return Minecraft.getInstance().mouseHandler.xpos() * w.getGuiScaledWidth() / w.getScreenWidth();
    }

    private static double mouseY() {
        var w = Minecraft.getInstance().getWindow();
        return Minecraft.getInstance().mouseHandler.ypos() * w.getGuiScaledHeight() / w.getScreenHeight();
    }

    private int aimNow() {
        return Mth.clamp((int) ((mouseX() - boardX()) / BOARD_W * CutGames.BOARD), 0, CutGames.BOARD);
    }

    private int railY() {
        return host.slotCy() + 12;
    }

    @Override
    public void tick() {
        if (phase == Phase.NONE || phase == Phase.SETUP || phase == Phase.DONE)
            return;
        if (flash > 0)
            flash--;
        ticks++;
        if (phase == Phase.AUTO) {
            if (ticks % 4 == 0)
                GuiSkin.play(drag ? SoundEvents.GRINDSTONE_USE : SoundEvents.WOOD_HIT, 0.9f + (ticks % 8) * 0.02f);
            if (ticks >= WorkSession.autoTicks(items)) {
                PacketDistributor.sendToServer(new WorkFinishPayload(host.menu().containerId, -1, List.of(), List.of(), List.of(), items));
                say("work.feedback.auto_done");
                phase = Phase.DONE;
            }
            return;
        }
        if (!drag && holding)
            held = Math.min(WorkSession.CHARGE_TICKS, held + 1);
        if (drag && holding && ticks % CutGames.DRAG_SAMPLE_TICKS == 0) {
            int lateral = Mth.clamp((int) (mouseY() - railY()), -100, 100);
            int progress = Mth.clamp((int) ((mouseX() - boardX()) / BOARD_W * CutGames.BOARD), 0, CutGames.BOARD);
            aims.add(lateral);
            charges.add(progress);
            tickList.add(ticks);
            if (aims.size() % 3 == 0)
                GuiSkin.play(SoundEvents.GRINDSTONE_USE, 0.8f + Math.abs(lateral) * 0.004f);
            if (progress >= CutGames.BOARD || aims.size() >= CutGames.DRAG_MAX_SAMPLES)
                finishDrag();
        }
    }

    private void say(String key) {
        flashKey = key;
        flash = 50;
    }

    private boolean hit(double mx, double my, int x, int y) {
        return mx >= x && mx < x + BTN_W && my >= y && my < y + BTN_H;
    }

    @Override
    public boolean click(double mx, double my, int button) {
        if (phase == Phase.NONE)
            return false;
        int cx = host.slotCx(), cy = host.slotCy();
        if (phase == Phase.SETUP) {
            if (button != 0)
                return true;
            if (hit(mx, my, cx - BTN_W - 2, cy + 30) && orients > 0) {
                orient = (orient + 1) % (orients + 1);
                GuiSkin.play(host.skin.click(), 1f);
            } else if (hit(mx, my, cx - BTN_W - 2, cy + 48)) {
                begin();
                phase = Phase.PLAY;
            } else if (hit(mx, my, cx + 2, cy + 48)) {
                begin();
                phase = Phase.AUTO;
            } else
                phase = Phase.NONE;
            return true;
        }
        if (phase == Phase.PLAY && button == 0) {
            holding = true;
            held = 0;
            return true;
        }
        if (phase == Phase.DONE) {
            phase = Phase.NONE;
            return true;
        }
        return true;
    }

    @Override
    public boolean release(double mx, double my, int button) {
        if (phase != Phase.PLAY || !holding || button != 0)
            return false;
        holding = false;
        if (drag) {
            finishDrag();
            return true;
        }
        int c = charge();
        int aim = aimNow();
        aims.add(aim);
        charges.add(c);
        tickList.add(ticks);
        int off = CutGames.offset(seed, swing, c);
        landed.add(Mth.clamp(aim + off, 0, CutGames.BOARD));
        float g = CutGames.swingGrade(seed, swing, swings, aim, c, material);
        marks.add(g);
        GuiSkin.play(g > 0.5f ? SoundEvents.WOOD_BREAK : SoundEvents.WOOD_HIT, 0.7f + 0.6f * c / CutGames.FULL);
        host.impact(0.8f + 1.6f * c / CutGames.FULL);
        say(g > 0.7f ? "work.feedback.cut.true" : g > 0.3f ? "work.feedback.cut.fair" : "work.feedback.cut.wide");
        swing++;
        held = 0;
        if (swing >= swings) {
            float sum = 0;
            for (float m : marks)
                sum += m;
            grade = sum / swings;
            PacketDistributor.sendToServer(new WorkFinishPayload(host.menu().containerId, -1, tickList, charges, aims, 0));
            phase = Phase.DONE;
        }
        return true;
    }

    private void finishDrag() {
        holding = false;
        grade = CutGames.drag(material, aims, charges);
        PacketDistributor.sendToServer(new WorkFinishPayload(host.menu().containerId, -1, tickList, charges, aims, 0));
        phase = Phase.DONE;
    }

    @Override
    public boolean key(int key, int scan, int modifiers) {
        if (phase == Phase.NONE || key == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE)
            return false;
        if (phase == Phase.DONE) {
            phase = Phase.NONE;
            return true;
        }
        return true;
    }

    private int px(int position) {
        return boardX() + Math.round(position / (float) CutGames.BOARD * BOARD_W);
    }

    @Override
    public void overlay(GuiGraphics g) {
        if (phase == Phase.NONE || material == null)
            return;
        int cx = host.slotCx(), cy = host.slotCy();
        var font = host.font();
        if (phase == Phase.SETUP) {
            button(g, cx - BTN_W - 2, cy + 30, orients > 0 ? Component.translatable("work.feedback.orient." + (orient == 0 ? "none" : "axis"), orient) : Component.translatable("work.feedback.orient.na"), orients > 0);
            button(g, cx - BTN_W - 2, cy + 48, Component.translatable("work.feedback.start"), true);
            button(g, cx + 2, cy + 48, Component.translatable("work.feedback.auto_button", items), true);
            return;
        }
        int bx = boardX(), by = boardY();
        if (!drag) {
            host.skin.inset(g, bx - 1, by - 1, BOARD_W + 2, 20);
            for (int i = 0; i < swings; i++) {
                int x = px(CutGames.line(seed, i, swings));
                g.fill(x, by, x + 1, by + 18, i == swing && phase == Phase.PLAY ? host.skin.accent() : host.skin.dim());
            }
            for (int i = 0; i < landed.size(); i++) {
                int x = px(landed.get(i));
                g.fill(x - 1, by + 4, x + 2, by + 14, marks.get(i) > 0.5f ? host.skin.accent() : host.skin.warn());
            }
            if (phase == Phase.PLAY) {
                int amp = Math.round(CutGames.WOBBLE_MAX * (float) Math.pow(charge() / (float) CutGames.FULL, 2) / CutGames.BOARD * BOARD_W);
                int x = px(aimNow()) + (amp == 0 ? 0 : shake.nextInt(2 * amp + 1) - amp);
                g.fill(x - 1, by - 6, x + 2, by + 24, host.skin.ink());
                chargeGauge.render(g, host.skin, cx - 30, by + 28, 60, 6);
            }
        } else {
            int ry = railY();
            g.fill(bx, ry, bx + BOARD_W, ry + 1, host.skin.dim());
            g.fill(bx + BOARD_W, ry - 14, bx + BOARD_W + 2, ry + 14, host.skin.warn());
            int p = aims.isEmpty() ? 0 : charges.get(charges.size() - 1);
            int lateral = aims.isEmpty() ? 0 : aims.get(aims.size() - 1);
            int x = px(phase == Phase.PLAY ? Mth.clamp((int) ((mouseX() - bx) / BOARD_W * CutGames.BOARD), 0, CutGames.BOARD) : p);
            int y = phase == Phase.PLAY ? Mth.clamp((int) mouseY(), ry - 40, ry + 40) : ry + lateral;
            g.fill(x - 6, y - 5, x + 6, y + 5, host.skin.accent());
            int band = Math.round(CutGames.lateralMax(material));
            g.fill(bx, ry - band, bx + BOARD_W, ry - band + 1, 0x30FFFFFF);
            g.fill(bx, ry + band, bx + BOARD_W, ry + band + 1, 0x30FFFFFF);
        }
        Component hint = Component.translatable(phase == Phase.AUTO ? "work.feedback.hint.auto" : phase == Phase.DONE ? "work.feedback.hint.done"
                : drag ? "work.feedback.hint.drag" : "work.feedback.hint.swing");
        g.drawString(font, hint, cx - font.width(hint) / 2, by + 38, host.skin.dim(), false);
        if (flash > 0 && !flashKey.isEmpty()) {
            Component text = Component.translatable(flashKey);
            g.drawString(font, text, cx - font.width(text) / 2, cy - 30, host.skin.accent(), true);
        }
        if (phase == Phase.DONE) {
            Component line = Component.translatable("work.feedback.grade." + Math.min(3, (int) ((1f - grade) * 4f)), 1);
            g.drawString(font, line, cx - font.width(line) / 2, by + 50, grade > 0.6f ? host.skin.accent() : host.skin.warn(), true);
        }
    }

    private void button(GuiGraphics g, int x, int y, Component label, boolean active) {
        host.skin.plaque(g, x, y, BTN_W, BTN_H);
        var font = host.font();
        g.drawString(font, label, x + (BTN_W - font.width(label)) / 2, y + 3, active ? host.skin.ink() : host.skin.dim(), false);
    }
}

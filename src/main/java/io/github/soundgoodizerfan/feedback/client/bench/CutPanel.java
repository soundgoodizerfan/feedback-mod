// Copyright (C) 2026 soundgoodizerfan
// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.soundgoodizerfan.feedback.client.bench;

import java.util.ArrayList;
import java.util.List;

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
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The woodworking table's and the stonecutter's work sessions, as scenes that fill the work area. <b>Swing</b> (an axe): a board with ghost cut
 * lines; move along it, hold to charge (the real axe lifts), let go to swing; the marker shakes a little at full charge, a swing too light does not
 * cut through (the bar's band is what the wood wants), chips fly from every cut. <b>Drag</b> (a band saw, from a saw in the slot): the blade stands
 * still at the table; hold on the piece and steer it so the line drawn on it runs through the blade, at the stock's own pace (the feed gauge's
 * band), under a spinning wheel and a spray of dust or sparks. Both only move quality; <b>Auto</b> is a sloppy fixed grade with a short
 * animation scaled to the stack. The panel only plays: the server replays what it sends from the same pure model ({@link CutGames}).
 */
final class CutPanel implements WorkPanel {

    private enum Phase { NONE, SETUP, PLAY, AUTO, DONE }

    private static final int BTN_W = 80, BTN_H = 14, SLAM_TICKS = 4, RAISED = 38, REST = -32, PIECE_LEN = 200, BLADE_DX = 66;

    private final BenchScreen host;
    private final SceneFx fx = new SceneFx();
    private Phase phase = Phase.NONE;
    private boolean drag;
    private boolean stone;
    private int index, swings, orient, orients, items, cells;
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
    // The swing in flight.
    private int slam, slamAim;
    private float slamFrom = REST;
    // The drag in flight.
    private int pressX, pressY, progress;
    private float feed;
    private final net.minecraft.util.RandomSource shake = net.minecraft.util.RandomSource.create();

    CutPanel(BenchScreen host) {
        this.host = host;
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
        this.stone = host.menu().station() == io.github.soundgoodizerfan.feedback.modular.bench.Station.STONECUTTING;
        this.index = index;
        this.material = stuff.get().material();
        this.swings = host.menu().workBlows(level, false, index);
        this.cells = option.cells();
        this.orients = PartBenchShaping.aimable(option).size();
        this.orient = 0;
        int have = host.menu().centreStack().getCount() * FormItems.volume(stuff.get().form());
        this.items = Math.max(1, Math.min(64, have / Math.max(1, option.stockMb(1f))));
        this.slam = 0;
        this.result();
        fx.clear();
        this.phase = Phase.SETUP;
        return true;
    }

    private void result() {
        grade = 0;
        flash = 0;
        landed.clear();
        marks.clear();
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
        progress = 0;
        aims.clear();
        charges.clear();
        tickList.clear();
        result();
    }

    // --- geometry ----------------------------------------------------------------------------------

    private int sx() { return host.sceneX(); }
    private int sy() { return host.sceneY(); }
    private int sw() { return host.sceneW(); }
    private int sh() { return host.sceneH(); }

    private int boardX() { return sx() + 34; }
    private int boardW() { return sw() - 78; }
    private int boardY() { return sy() + 92; }
    private int px(int position) { return boardX() + Math.round(position / (float) CutGames.BOARD * boardW()); }
    private int bladeX() { return sx() + sw() / 2 + BLADE_DX; }
    private int tableY() { return sy() + 78; }

    private static double mouseX() {
        var w = Minecraft.getInstance().getWindow();
        return Minecraft.getInstance().mouseHandler.xpos() * w.getGuiScaledWidth() / w.getScreenWidth();
    }

    private static double mouseY() {
        var w = Minecraft.getInstance().getWindow();
        return Minecraft.getInstance().mouseHandler.ypos() * w.getGuiScaledHeight() / w.getScreenHeight();
    }

    private int aimNow() {
        return Mth.clamp((int) ((mouseX() - boardX()) / boardW() * CutGames.BOARD), 0, CutGames.BOARD);
    }

    /** How far the piece sits off the blade, pixels (what the server grades): the mouse's travel since it was pressed, starting level with the line. */
    private int lateralNow() {
        return Mth.clamp((int) (mouseY() - pressY - CutGames.curve(seed, cells, 0)), -60, 60);
    }

    // --- play --------------------------------------------------------------------------------------

    @Override
    public void tick() {
        if (phase == Phase.NONE)
            return;
        fx.tick();
        if (flash > 0)
            flash--;
        if (slam > 0 && --slam == 0)
            chop();
        if (phase == Phase.SETUP || phase == Phase.DONE)
            return;
        ticks++;
        if (phase == Phase.AUTO) {
            progress = Math.min(CutGames.BOARD, ticks * CutGames.BOARD / WorkSession.autoTicks(items));
            if (ticks % 4 == 0)
                GuiSkin.play(drag ? SoundEvents.GRINDSTONE_USE : SoundEvents.WOOD_HIT, 0.9f + (ticks % 8) * 0.02f);
            if (drag)
                spray(shake.nextInt(9) - 4);
            else if (ticks % 6 == 0 && slam == 0) {
                slamFrom = RAISED - 8;
                slamAim = shake.nextInt(CutGames.BOARD);
                slam = SLAM_TICKS;
            }
            if (ticks >= WorkSession.autoTicks(items)) {
                PacketDistributor.sendToServer(new WorkFinishPayload(host.menu().containerId, -1, List.of(), List.of(), List.of(), items));
                say("work.feedback.auto_done");
                phase = Phase.DONE;
            }
            return;
        }
        if (!drag && holding) {
            held = Math.min(WorkSession.CHARGE_TICKS, held + 1);
            if (held % 3 == 0)
                GuiSkin.play(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f + 1.2f * charge() / CutGames.FULL);
        }
        if (drag && holding)
            dragTick();
    }

    private void dragTick() {
        int target = Mth.clamp((int) ((mouseX() - pressX) / PIECE_LEN * CutGames.BOARD), 0, CutGames.BOARD);
        int before = progress;
        progress = Math.max(progress, target);
        int lateral = lateralNow();
        float err = lateral + CutGames.curve(seed, cells, progress);
        // 1 is the stock's own pace (its ideal progress per sample, over the ticks one takes); the gauge's middle band.
        feed = Mth.lerp(0.3f, feed, (progress - before) / (CutGames.idealStep(material) / CutGames.DRAG_SAMPLE_TICKS));
        if (progress > before)
            spray(err);
        if (ticks % CutGames.DRAG_SAMPLE_TICKS == 0) {
            aims.add(lateral);
            charges.add(progress);
            tickList.add(ticks);
            // The blade's note: low and labouring when pushed too hard, thin when barely feeding, even when it is right.
            float pitch = feed > 1.5f ? 0.6f : feed < 0.5f ? 1.7f : 1.0f - Mth.clamp(Math.abs(err) / 60f, 0f, 0.3f);
            GuiSkin.play(stone ? SoundEvents.GRINDSTONE_USE : SoundEvents.WOOD_HIT, pitch);
            if (progress >= CutGames.BOARD || aims.size() >= CutGames.DRAG_MAX_SAMPLES)
                finishDrag();
        }
    }

    /** Dust (and, off the line, smoke; in stone, sparks) thrown from where the line meets the blade. */
    private void spray(float error) {
        float x = bladeX(), y = tableY();
        float off = Math.min(1f, Math.abs(error) / 30f);
        if (stone) {
            fx.burst(x, y, 2 + Math.round(3 * off), 2.4f, -2.4f, 0.8f, 0.2f, 14, 2, 0xC8C8C8, 0x909090, 0xFFE070);
            fx.burst(x, y, 1, 1.2f, -2.2f, 0.6f, 0.05f, 24, 3, 0x777777);
        } else {
            fx.burst(x, y, 3 + Math.round(4 * off), 2f, -2.5f, 0.9f, 0.16f, 18, 2, 0xD9B779, 0xB0894F, 0xE6C890);
            if (off > 0.6f)
                fx.burst(x, y, 2, 0.8f, -Mth.HALF_PI, 0.4f, -0.02f, 30, 3, 0x403028, 0x706050);
        }
    }

    /** The axe has come down: where the real swing lands (the aim plus its wobble), the grade of it, chips and the bench's shudder. */
    private void chop() {
        int c = charges.isEmpty() ? 50 : charges.get(Math.min(charges.size(), Math.max(1, swing)) - 1);
        float cf = c / (float) CutGames.FULL;
        int at = Mth.clamp(slamAim, 0, CutGames.BOARD);
        int x = px(at);
        GuiSkin.play(SoundEvents.WOOD_BREAK, 0.8f + 0.5f * cf);
        host.impact(0.6f + 1.4f * cf);
        fx.burst(x, boardY(), 8 + Math.round(18 * cf), 2.2f + 2f * cf, -Mth.HALF_PI, 1.1f, 0.2f, 22, 2, 0xD9B779, 0xB0894F, 0x8A5A30, 0xE6C890);
        fx.burst(x, boardY(), 3, 1.4f, -Mth.HALF_PI, 1.4f, 0.12f, 28, 3, 0xB0894F);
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
        if (phase == Phase.SETUP) {
            if (button != 0)
                return true;
            int by = sy() + sh() - BTN_H - 6, x0 = sx() + (sw() - 3 * BTN_W - 2 * 6) / 2;
            if (hit(mx, my, x0, by) && orients > 0) {
                orient = (orient + 1) % (orients + 1);
                GuiSkin.play(host.skin.click(), 1f);
            } else if (hit(mx, my, x0 + BTN_W + 6, by)) {
                begin();
                phase = Phase.PLAY;
            } else if (hit(mx, my, x0 + 2 * (BTN_W + 6), by)) {
                begin();
                phase = Phase.AUTO;
            } else
                phase = Phase.NONE;
            return true;
        }
        if (phase == Phase.PLAY && button == 0) {
            holding = true;
            held = 0;
            pressX = (int) mx;
            pressY = (int) my;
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
        slamFrom = angle(0f);
        slamAim = landed.get(landed.size() - 1);
        slam = SLAM_TICKS;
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
        grade = CutGames.drag(material, seed, cells, aims, charges);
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

    // --- drawing -----------------------------------------------------------------------------------

    /** The tool's angle now, clockwise degrees: lifting as it charges, falling after a release. */
    private float angle(float partial) {
        if (holding && phase == Phase.PLAY) {
            float c = Mth.clamp((held + partial) / WorkSession.CHARGE_TICKS, 0f, 1f);
            return Mth.lerp(c * c * (3f - 2f * c), REST, RAISED);
        }
        if (slam > 0) {
            float t = Mth.clamp((SLAM_TICKS - slam + partial) / SLAM_TICKS, 0f, 1f);
            return Mth.lerp(t * t, slamFrom, REST);
        }
        return REST;
    }

    @Override
    public void overlay(GuiGraphics g) {
        if (phase == Phase.NONE || material == null)
            return;
        float partial = host.partial();
        int sx = sx(), sy = sy(), sw = sw(), sh = sh();
        var font = host.font();
        host.skin.inset(g, sx, sy, sw, sh);
        if (drag)
            drawBandSaw(g, partial);
        else
            drawAxe(g, partial);
        fx.draw(g, partial);
        if (phase == Phase.SETUP) {
            int by = sy + sh - BTN_H - 6, x0 = sx + (sw - 3 * BTN_W - 2 * 6) / 2;
            button(g, x0, by, orients > 0 ? Component.translatable("work.feedback.orient." + (orient == 0 ? "none" : "axis"), orient) : Component.translatable("work.feedback.orient.na"), orients > 0);
            button(g, x0 + BTN_W + 6, by, Component.translatable("work.feedback.start"), true);
            button(g, x0 + 2 * (BTN_W + 6), by, Component.translatable("work.feedback.auto_button", items), true);
        } else {
            Component hint = Component.translatable(phase == Phase.AUTO ? "work.feedback.hint.auto" : phase == Phase.DONE ? "work.feedback.hint.done"
                    : drag ? "work.feedback.hint.drag" : "work.feedback.hint.swing");
            g.drawString(font, hint, sx + sw / 2 - font.width(hint) / 2, sy + sh - 14, host.skin.dim(), false);
        }
        if (flash > 0 && !flashKey.isEmpty()) {
            Component text = Component.translatable(flashKey);
            g.drawString(font, text, sx + sw / 2 - font.width(text) / 2, sy + 18, host.skin.accent(), true);
        }
        if (phase == Phase.DONE) {
            Component line = Component.translatable("work.feedback.grade." + Math.min(3, (int) ((1f - grade) * 4f)), 1);
            g.drawString(font, line, sx + sw / 2 - font.width(line) / 2, sy + 30, grade > 0.6f ? host.skin.accent() : host.skin.warn(), true);
        }
    }

    /** The axe scene: a board with ghost cut lines, the real axe lifting as it charges, kerfs where the cuts went. */
    private void drawAxe(GuiGraphics g, float partial) {
        int sx = sx(), sy = sy(), sw = sw(), sh = sh();
        var font = host.font();
        int bx = boardX(), bw = boardW(), by = boardY();
        g.fillGradient(sx + 1, sy + 1, sx + sw - 1, sy + sh - 1, 0x40201008, 0x80100804);
        // The board: planks, seams and grain.
        g.fill(bx, by, bx + bw, by + 28, 0xFF7A5230);
        for (int y = by + 6; y < by + 28; y += 7)
            g.fill(bx, y, bx + bw, y + 1, 0xFF5C3C22);
        for (int x = bx + 9; x < bx + bw; x += 23)
            g.fill(x, by + 1, x + 1, by + 27, 0x30FFFFFF & 0xFFD0A070 | 0x20000000);
        g.fill(bx, by, bx + bw, by + 1, 0xFFA87848);
        g.fill(bx, by + 27, bx + bw, by + 28, 0xFF3C2412);
        // Ghost lines, the next one lit.
        for (int i = 0; i < swings; i++) {
            int x = px(CutGames.line(seed, i, swings));
            boolean next = i == swing && phase == Phase.PLAY;
            int c = next ? host.skin.accent() : i < swing ? 0x30FFFFFF : host.skin.dim();
            for (int y = by - 14; y < by + 28; y += 4)
                g.fill(x, y, x + 1, y + 2, c);
            if (next)
                g.fill(x - 2, by - 18, x + 3, by - 15, host.skin.accent());
        }
        // Kerfs where swings landed.
        for (int i = 0; i < landed.size(); i++) {
            int x = px(landed.get(i));
            int w = marks.get(i) > 0.7f ? 1 : marks.get(i) > 0.3f ? 2 : 3;
            g.fill(x - w, by, x + w + 1, by + 12, 0xFF1C0E06);
            g.fill(x - w - 1, by, x - w, by + 3, marks.get(i) > 0.5f ? host.skin.accent() : host.skin.warn());
            g.fill(x + w + 1, by, x + w + 2, by + 3, marks.get(i) > 0.5f ? host.skin.accent() : host.skin.warn());
        }
        // The aim, with the bracket the swing may land in (small, and a flutter inside it).
        int aim = phase == Phase.PLAY ? aimNow() : slam > 0 ? slamAim : -1;
        if (aim >= 0 && phase == Phase.PLAY) {
            float c = charge() / (float) CutGames.FULL;
            int amp = Math.round(CutGames.WOBBLE_MAX * c * c / CutGames.BOARD * bw);
            int x = px(aim) + (amp == 0 ? 0 : shake.nextInt(2 * amp + 1) - amp);
            g.fill(px(aim) - amp, by - 4, px(aim) - amp + 1, by + 2, host.skin.ink());
            g.fill(px(aim) + amp, by - 4, px(aim) + amp + 1, by + 2, host.skin.ink());
            g.fill(x, by - 8, x + 1, by + 4, host.skin.ink());
        }
        // The axe: head over the aim, handle toward the bottom right; it lifts with the charge and falls on the line.
        ItemStack axe = host.menu().hammer();
        float headX = aim >= 0 ? (slam > 0 ? Mth.lerp(Mth.clamp((SLAM_TICKS - slam + partial) / SLAM_TICKS, 0f, 1f), px(aimLast()), px(slamAim)) : px(aim)) : bx + bw / 2f;
        float pivotX = headX + 79, pivotY = by - 4 + 21;
        SceneFx.item(g, axe, pivotX - 40f, pivotY - 40f, 5f, angle(partial), pivotX, pivotY, true);
        // The charge bar (right): the band starts at what this wood wants.
        int barY = sy + 14, barH = sh - 36, need = CutGames.need(material);
        SceneFx.vbar(g, host.skin, sx + sw - 28, barY, 14, barH, holding ? charge() / (float) CutGames.FULL : 0f, need / (float) CutGames.FULL,
                Math.min(1f, need / (float) CutGames.FULL + 0.2f), 0xE0A030, ticks);
        Component chargeLabel = Component.translatable("work.feedback.bar.charge");
        g.drawString(font, chargeLabel, sx + sw - 21 - font.width(chargeLabel) / 2, barY - 11, host.skin.dim(), false);
        if (phase == Phase.PLAY || phase == Phase.DONE) {
            Component count = Component.literal(Math.min(swing, swings) + " / " + swings);
            g.drawString(font, count, sx + sw / 2 - font.width(count) / 2, sy + 6, host.skin.ink(), true);
        }
    }

    private int aimLast() {
        return aims.isEmpty() ? CutGames.BOARD / 2 : aims.get(aims.size() - 1);
    }

    /** The band saw scene: the wheel and blade standing still at the table, the piece steered through with its drawn line, the feed gauge below. */
    private void drawBandSaw(GuiGraphics g, float partial) {
        int sx = sx(), sy = sy(), sw = sw(), sh = sh();
        var font = host.font();
        int bladeX = bladeX(), table = tableY();
        g.fillGradient(sx + 1, sy + 1, sx + sw - 1, sy + sh - 1, 0x30000000, stone ? 0x70101418 : 0x70181008);
        // The table and the blade standing through it, the wheel above it turning.
        g.fill(sx + 8, table + 14, sx + sw - 8, table + 22, 0xFF4A4C52);
        g.fill(sx + 8, table + 14, sx + sw - 8, table + 15, 0xFF8A8C92);
        g.fill(bladeX - 1, sy + 24, bladeX + 1, table + 14, 0xFFB8BCC4);
        for (int y = sy + 24; y < table + 14; y += 3)
            g.fill(bladeX + 1, y, bladeX + 2, y + 1, 0xFF8A8E96);
        float spin = (ticks + partial) * (phase == Phase.PLAY && holding || phase == Phase.AUTO ? 40f : 8f);
        SceneFx.item(g, host.menu().hammer(), bladeX, sy + 22, 3.6f, spin, bladeX, sy + 22);
        // The piece: its length slides through the blade as it is fed; its drawn line is what the blade must follow.
        int lateral = phase == Phase.PLAY && holding ? lateralNow() : phase == Phase.AUTO ? Math.round(-CutGames.curve(seed, cells, progress)) : 0;
        float pieceY = table + 2 + lateral + CutGames.curve(seed, cells, 0);
        float lead = bladeX + progress / (float) CutGames.BOARD * PIECE_LEN, trail = lead - PIECE_LEN;
        int top = Math.round(pieceY) - 11, bottom = Math.round(pieceY) + 11;
        g.enableScissor(sx + 1, sy + 1, sx + sw - 1, sy + sh - 1);
        g.fill(Math.round(trail), top, Math.round(lead), bottom, stone ? 0xFF8A8C90 : 0xFF9C6A3C);
        g.fill(Math.round(trail), top, Math.round(lead), top + 1, stone ? 0xFFB4B6BA : 0xFFC89060);
        for (int y = top + 5; y < bottom; y += 6)
            g.fill(Math.round(trail), y, Math.round(lead), y + 1, stone ? 0x30000000 : 0x40402010);
        // The line to follow, drawn along the piece (the part already cut shows how true it ran).
        for (int u = 0; u < CutGames.BOARD; u += 20) {
            float x = bladeX + (progress - u) / (float) CutGames.BOARD * PIECE_LEN;
            int y = Math.round(pieceY + CutGames.curve(seed, cells, u));
            boolean cut = u < progress;
            g.fill(Math.round(x), y, Math.round(x) + 2, y + 2, cut ? host.skin.dim() : host.skin.accent());
        }
        g.disableScissor();
        // Where the line meets the blade, and how far off it is.
        float err = lateral + CutGames.curve(seed, cells, progress);
        int ec = Math.abs(err) < CutGames.lateralMax(material) / 3f ? host.skin.accent() : host.skin.warn();
        g.fill(bladeX - 3, table - 1, bladeX + 4, table + 2, ec);
        // The feed gauge: the stock's own pace is the middle band.
        int gx = sx + sw / 2 - 70, gy = sy + sh - 38;
        host.skin.inset(g, gx - 1, gy - 1, 142, 9);
        g.fill(gx + 52, gy, gx + 88, gy + 7, 0x60000000 | host.skin.accent() & 0xFFFFFF);
        int mk = gx + Mth.clamp(Math.round(feed * 70f), 2, 138);
        g.fill(mk, gy - 2, mk + 2, gy + 9, host.skin.ink());
        Component feedLabel = Component.translatable("work.feedback.bar.feed");
        g.drawString(font, feedLabel, gx + 71 - font.width(feedLabel) / 2, gy - 11, host.skin.dim(), false);
    }

    private void button(GuiGraphics g, int x, int y, Component label, boolean active) {
        host.skin.plaque(g, x, y, BTN_W, BTN_H);
        var font = host.font();
        g.drawString(font, label, x + (BTN_W - font.width(label)) / 2, y + 3, active ? host.skin.ink() : host.skin.dim(), false);
    }
}
